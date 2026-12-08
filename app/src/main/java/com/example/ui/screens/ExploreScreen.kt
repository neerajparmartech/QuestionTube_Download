package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.QuestionItem
import com.example.ui.components.AdsterraBannerCard
import com.example.ui.components.QuestionCard
import com.example.ui.viewmodel.QuestionTubeUiState

@Composable
fun ExploreScreen(
    state: QuestionTubeUiState,
    onSearchQueryChange: (String) -> Unit,
    onAnswerQuestion: (QuestionItem, Int) -> Unit,
    onToggleLike: (QuestionItem) -> Unit,
    onToggleComments: (String) -> Unit,
    onCommentDraftChange: (String, String) -> Unit,
    onSubmitComment: (String) -> Unit,
    onToggleFollowCreator: (QuestionItem) -> Unit,
    onOpenCreatorChat: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val results = state.filteredExploreQuestions

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "explore_header") {
            Column {
                Text(
                    text = stringResource(R.string.explore_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.explore_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = { Text("Search questions, categories, or creators...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = "Search",
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { onSearchQueryChange("") },
                                modifier = Modifier.minimumInteractiveComponentSize(),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Clear,
                                    contentDescription = "Clear search",
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("explore_search_input"),
                )
            }
        }

        if (results.isEmpty()) {
            item(key = "explore_empty") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = "No matching questions found",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Try searching another keyword or category.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        itemsIndexed(
            items = results,
            key = { _, item -> item.id },
        ) { index, question ->
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                QuestionCard(
                    question = question,
                    isCommentsExpanded = state.expandedCommentQuestionId == question.id,
                    commentDraft = state.commentDrafts[question.id].orEmpty(),
                    isLikePending = state.pendingLikeIds.contains(question.id),
                    isCommentPending = state.pendingCommentIds.contains(question.id),
                    isFollowPending = state.pendingFollowUserIds.contains(question.userId),
                    onSelectOption = { idx -> onAnswerQuestion(question, idx) },
                    onToggleLike = { onToggleLike(question) },
                    onToggleComments = { onToggleComments(question.id) },
                    onCommentDraftChange = { text -> onCommentDraftChange(question.id, text) },
                    onSubmitComment = { onSubmitComment(question.id) },
                    onToggleFollowCreator = if (!question.isOwner && question.userId.isNotBlank()) {
                        { onToggleFollowCreator(question) }
                    } else {
                        null
                    },
                    onMessageCreator = if (!question.isOwner && question.userId.isNotBlank()) {
                        { onOpenCreatorChat(question.userId) }
                    } else {
                        null
                    },
                    onDeleteQuestion = if (question.isOwner) {
                        { onDeleteQuestion(question.id) }
                    } else {
                        null
                    },
                )
                if (index < results.lastIndex) {
                    AdsterraBannerCard()
                }
            }
        }

        if (state.hasMoreQuestions) {
            item(key = "explore_load_more") {
                androidx.compose.material3.OutlinedButton(
                    onClick = onLoadMore,
                    enabled = !state.isLoadingMore,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("explore_load_more_button"),
                ) {
                    Text(
                        if (state.isLoadingMore) {
                            "Loading more questions..."
                        } else {
                            "Load More Questions (${state.allQuestions.size} loaded)"
                        },
                    )
                }
            }
        }
    }
}
