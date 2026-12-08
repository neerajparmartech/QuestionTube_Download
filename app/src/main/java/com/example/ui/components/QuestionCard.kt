package com.example.ui.components

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.QuestionItem
import com.example.ui.theme.LocalQuizFeedbackColors
import java.text.NumberFormat
import java.util.Locale

@Composable
fun QuestionCard(
    question: QuestionItem,
    isCommentsExpanded: Boolean,
    commentDraft: String,
    isLikePending: Boolean,
    isCommentPending: Boolean,
    isFollowPending: Boolean = false,
    onSelectOption: (Int) -> Unit,
    onToggleLike: () -> Unit,
    onToggleComments: () -> Unit,
    onCommentDraftChange: (String) -> Unit,
    onSubmitComment: () -> Unit,
    onToggleFollowCreator: (() -> Unit)? = null,
    onMessageCreator: (() -> Unit)? = null,
    onDeleteQuestion: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val feedbackColors = LocalQuizFeedbackColors.current
    val hasAnswered = question.selectedOptionByMe != null
    val selectedOption = question.selectedOptionByMe
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val numberFormatter = remember { NumberFormat.getIntegerInstance(Locale.getDefault()) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("question_card_${question.id}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Creator Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = question.creatorName.firstOrNull()?.uppercase() ?: "Q",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = question.creatorName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${question.creatorUsername} · ${question.timeAgo}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = question.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }

                if (!question.isOwner && onToggleFollowCreator != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = CircleShape,
                        color = if (question.isFollowingCreator) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        border = if (question.isFollowingCreator) {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(enabled = !isFollowPending, onClick = onToggleFollowCreator)
                            .testTag("follow_creator_${question.id}"),
                    ) {
                        Text(
                            text = if (question.isFollowingCreator) "Following" else "Follow",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (question.isFollowingCreator) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }

                if (!question.isOwner && onMessageCreator != null) {
                    IconButton(
                        onClick = onMessageCreator,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("message_creator_${question.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Message ${question.creatorName}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }

                if (question.isOwner && onDeleteQuestion != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("delete_question_${question.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete question",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Question Headline
            Text(
                text = question.question,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = if (hasAnswered) "YOUR ANSWER" else "CHOOSE YOUR ANSWER",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Options A-D
            question.options.forEachIndexed { index, optionText ->
                val isSelected = selectedOption == index
                val isCorrectOption = question.correctIndex == index

                val targetBorder = when {
                    hasAnswered && isCorrectOption -> feedbackColors.correctAccent
                    hasAnswered && isSelected && !isCorrectOption -> feedbackColors.wrongAccent
                    else -> MaterialTheme.colorScheme.outline
                }
                val targetBg = when {
                    hasAnswered && isCorrectOption -> feedbackColors.correctContainer
                    hasAnswered && isSelected && !isCorrectOption -> feedbackColors.wrongContainer
                    else -> MaterialTheme.colorScheme.surface
                }
                val targetTextColor = when {
                    hasAnswered && isCorrectOption -> feedbackColors.correctAccent
                    hasAnswered && isSelected && !isCorrectOption -> feedbackColors.wrongAccent
                    else -> MaterialTheme.colorScheme.onSurface
                }

                val borderColor by animateColorAsState(
                    targetValue = targetBorder,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "optionBorder",
                )
                val bgColor by animateColorAsState(
                    targetValue = targetBg,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "optionBg",
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bgColor)
                        .border(
                            width = if (hasAnswered && (isCorrectOption || isSelected)) 1.5.dp else 1.dp,
                            color = borderColor,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable(enabled = !hasAnswered) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSelectOption(index)
                        }
                        .padding(horizontal = 12.dp, vertical = 12.dp)
                        .testTag("option_${question.id}_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                when {
                                    hasAnswered && isCorrectOption -> feedbackColors.correctAccent
                                    hasAnswered && isSelected && !isCorrectOption -> feedbackColors.wrongAccent
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = ('A' + index).toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (hasAnswered && (isCorrectOption || isSelected)) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = optionText,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = targetTextColor,
                        modifier = Modifier.weight(1f),
                    )

                    if (hasAnswered && isCorrectOption) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Correct option",
                            tint = feedbackColors.correctAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    } else if (hasAnswered && isSelected) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Incorrect option",
                            tint = feedbackColors.wrongAccent,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Explanation Reveal
            AnimatedVisibility(
                visible = hasAnswered,
                enter = expandVertically(spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                val answeredCorrectly = selectedOption == question.correctIndex
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (answeredCorrectly) {
                        feedbackColors.correctContainer
                    } else {
                        feedbackColors.wrongContainer
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (answeredCorrectly) "Correct answer!" else "Not quite right",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (answeredCorrectly) {
                                feedbackColors.correctAccent
                            } else {
                                feedbackColors.wrongAccent
                            },
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = question.explanation,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Stats Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${numberFormatter.format(question.answersCount)} answers",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${numberFormatter.format(question.likesCount)} likes · ${question.comments.size} comments",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            Spacer(modifier = Modifier.height(6.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ActionButton(
                    icon = if (question.isLikedByMe) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    label = if (question.isLikedByMe) "Liked" else "Like",
                    tint = if (question.isLikedByMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    enabled = !isLikePending,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLike()
                    },
                    modifier = Modifier.testTag("like_button_${question.id}"),
                )

                ActionButton(
                    icon = Icons.Outlined.ChatBubbleOutline,
                    label = "Comment (${question.comments.size})",
                    tint = if (isCommentsExpanded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    enabled = true,
                    onClick = onToggleComments,
                    modifier = Modifier.testTag("comment_button_${question.id}"),
                )

                ActionButton(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    tint = MaterialTheme.colorScheme.onSurface,
                    enabled = true,
                    onClick = {
                        val shareText = buildString {
                            appendLine("QuestionTube (${question.category}):")
                            appendLine(question.question)
                            question.options.forEachIndexed { idx, opt ->
                                appendLine("${'A' + idx}. $opt")
                            }
                            append("Can you answer it?")
                        }
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share question"))
                    },
                    modifier = Modifier.testTag("share_button_${question.id}"),
                )
            }

            // Comments Section
            AnimatedVisibility(
                visible = isCommentsExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Spacer(modifier = Modifier.height(10.dp))

                    if (question.comments.isEmpty()) {
                        Text(
                            text = "No comments yet. Start the discussion!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp),
                        )
                    } else {
                        question.comments.forEach { comment ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = comment.authorName,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(
                                            text = comment.timeAgo,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = comment.body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = commentDraft,
                            onValueChange = onCommentDraftChange,
                            placeholder = { Text("Write a comment...", style = MaterialTheme.typography.bodyMedium) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("comment_input_${question.id}"),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        IconButton(
                            onClick = onSubmitComment,
                            enabled = commentDraft.isNotBlank() && !isCommentPending,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (commentDraft.isNotBlank() && !isCommentPending) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                )
                                .testTag("comment_send_${question.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send comment",
                                tint = if (commentDraft.isNotBlank() && !isCommentPending) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && onDeleteQuestion != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete question?") },
            text = { Text("This will permanently remove your question and its answers from QuestionTube.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteQuestion()
                    },
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun ActionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: androidx.compose.ui.graphics.Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = tint,
        )
    }
}
