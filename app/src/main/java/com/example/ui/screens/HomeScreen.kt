package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.QuestionItem
import com.example.ui.components.AdsterraBannerCard
import com.example.ui.components.QuestionCard
import com.example.ui.viewmodel.FeedUiState
import com.example.ui.viewmodel.QuestionTubeUiState

private val FEED_CATEGORIES = listOf("All", "Science", "Technology", "Geography", "History", "General")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    state: QuestionTubeUiState,
    onSelectCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onAnswerQuestion: (QuestionItem, Int) -> Unit,
    onToggleLike: (QuestionItem) -> Unit,
    onToggleComments: (String) -> Unit,
    onCommentDraftChange: (String, String) -> Unit,
    onSubmitComment: (String) -> Unit,
    onToggleFollowCreator: (QuestionItem) -> Unit,
    onOpenCreatorChat: (String) -> Unit,
    onDeleteQuestion: (String) -> Unit,
    onLoadMore: () -> Unit,
    onNavigateCreate: () -> Unit,
    onOpenSqlGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PullToRefreshBox(
        isRefreshing = state.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Welcome Hero Banner
            item(key = "hero_banner") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth(),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(152.dp),
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hero_knowledge_1796374562541),
                            contentDescription = "Daily knowledge banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xDF1B1650),
                                            Color(0xA62F2787),
                                        ),
                                    ),
                                )
                                .padding(18.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.hero_title),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = stringResource(R.string.hero_subtitle),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color(0xFFE6E3FF),
                                    )
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    HeroStatPill(label = "${state.myAnsweredCount} solved")
                                    HeroStatPill(label = "${state.myCorrectCount} correct")
                                    HeroStatPill(label = "${state.myPublishedCount} created")
                                }
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item(key = "category_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(FEED_CATEGORIES) { category ->
                        val selected = state.selectedCategory == category
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectCategory(category) },
                            label = {
                                Text(
                                    text = category,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                containerColor = MaterialTheme.colorScheme.surface,
                                labelColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selected,
                                borderColor = MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier.testTag("category_chip_$category"),
                        )
                    }
                }
            }

            // Feed States
            when (val feed = state.feedState) {
                FeedUiState.Loading -> {
                    item(key = "feed_loading") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Loading QuestionTube feed...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                is FeedUiState.Error -> {
                    item(key = "feed_error") {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudOff,
                                    contentDescription = "QuestionTube connection issue",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(32.dp),
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Could not load QuestionTube feed",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = feed.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Button(onClick = onRefresh) {
                                        Icon(
                                            imageVector = Icons.Filled.Refresh,
                                            contentDescription = "Retry",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Retry")
                                    }
                                    OutlinedButton(onClick = onOpenSqlGuide) {
                                        Icon(
                                            imageVector = Icons.Outlined.Storage,
                                            contentDescription = "SQL Schema",
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("SQL Schema")
                                    }
                                }
                            }
                        }
                    }
                }

                is FeedUiState.Ready -> Unit
            }

            val visibleQuestions = state.filteredHomeQuestions
            if (state.feedState is FeedUiState.Ready && visibleQuestions.isEmpty()) {
                item(key = "empty_feed") {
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
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Quiz,
                                    contentDescription = "No questions yet",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = if (state.selectedCategory == "All") {
                                    "No questions on QuestionTube yet"
                                } else {
                                    "No questions in ${state.selectedCategory}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Be the first to publish a question and start earning creator rewards!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(onClick = onNavigateCreate) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Create question",
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create Question")
                            }
                        }
                    }
                }
            }

            itemsIndexed(
                items = visibleQuestions,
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
                    if (index < visibleQuestions.lastIndex) {
                        AdsterraBannerCard()
                    }
                }
            }

            if (state.feedState is FeedUiState.Ready && state.hasMoreQuestions) {
                item(key = "home_load_more") {
                    OutlinedButton(
                        onClick = onLoadMore,
                        enabled = !state.isLoadingMore,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("home_load_more_button"),
                    ) {
                        if (state.isLoadingMore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Loading more questions...")
                        } else {
                            Text("Load More Questions (${state.allQuestions.size} loaded)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatPill(label: String) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White.copy(alpha = 0.18f),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
