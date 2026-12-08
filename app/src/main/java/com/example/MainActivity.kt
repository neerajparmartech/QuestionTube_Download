package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CurrencyRupee
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AddCircleOutline
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.model.MainTab
import com.example.domain.model.ThemePreference
import com.example.ui.components.ConnectionsSheet
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SqlSetupDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.CreateScreen
import com.example.ui.screens.EarningsScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.theme.QuestionTubeTheme
import com.example.ui.viewmodel.QuestionTubeUiState
import com.example.ui.viewmodel.QuestionTubeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: QuestionTubeViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            val isDark = when (state.themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
            }

            QuestionTubeTheme(darkTheme = isDark) {
                QuestionTubeRoot(
                    state = state,
                    viewModel = viewModel,
                )
            }
        }
    }
}

private data class NavDestination(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
)

private val NAV_DESTINATIONS = listOf(
    NavDestination(MainTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    NavDestination(MainTab.EXPLORE, R.string.nav_explore, Icons.Filled.Explore, Icons.Outlined.Explore),
    NavDestination(MainTab.CREATE, R.string.nav_create, Icons.Filled.AddCircle, Icons.Outlined.AddCircleOutline),
    NavDestination(MainTab.EARNINGS, R.string.nav_earnings, Icons.Filled.CurrencyRupee, Icons.Outlined.CurrencyRupee),
    NavDestination(MainTab.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person),
)

@Composable
private fun QuestionTubeRoot(
    state: QuestionTubeUiState,
    viewModel: QuestionTubeViewModel,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.snackbarMessage) {
        val message = state.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    if (state.authInitializing) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.size(14.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
        }
        return
    }

    if (state.session == null) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
        ) { innerPadding ->
            AuthScreen(
                state = state,
                onUsernameChange = viewModel::onAuthUsernameChanged,
                onPasswordChange = viewModel::onAuthPasswordChanged,
                onConfirmPasswordChange = viewModel::onAuthConfirmPasswordChanged,
                onToggleMode = viewModel::onAuthModeToggle,
                onSubmit = viewModel::submitAuth,
                onOpenSqlGuide = { viewModel.setSqlSetupDialogVisible(true) },
                modifier = Modifier.padding(innerPadding),
            )
        }
    } else {
        // Back button returns from secondary tabs to Home
        BackHandler(enabled = state.currentTab != MainTab.HOME) {
            viewModel.selectTab(MainTab.HOME)
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets.navigationBars,
                topBar = {
                    QuestionTubeTopBar(
                        displayName = state.session.displayName,
                        onRefresh = { viewModel.refreshFeed(isPullRefresh = true) },
                        onOpenChat = viewModel::openChatInbox,
                        onOpenNotifications = { viewModel.setNotificationsVisible(true) },
                        onOpenProfile = { viewModel.selectTab(MainTab.PROFILE) },
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = state.currentTab == dest.tab
                                val label = stringResource(dest.labelRes)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                        )
                                    },
                                    modifier = Modifier.testTag("nav_${dest.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            Spacer(modifier = Modifier.size(12.dp))
                            NAV_DESTINATIONS.forEach { dest ->
                                val selected = state.currentTab == dest.tab
                                val label = stringResource(dest.labelRes)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(dest.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("rail_${dest.tab.name.lowercase()}"),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                        ) {
                            when (state.currentTab) {
                                MainTab.HOME -> HomeScreen(
                                    state = state,
                                    onSelectCategory = viewModel::selectCategory,
                                    onRefresh = { viewModel.refreshFeed(isPullRefresh = true) },
                                    onAnswerQuestion = viewModel::answerQuestion,
                                    onToggleLike = viewModel::toggleLike,
                                    onToggleComments = viewModel::toggleCommentSection,
                                    onCommentDraftChange = viewModel::onCommentDraftChanged,
                                    onSubmitComment = viewModel::submitComment,
                                    onToggleFollowCreator = { q ->
                                        viewModel.toggleFollowUser(q.userId, q.isFollowingCreator)
                                    },
                                    onOpenCreatorChat = viewModel::openDirectChat,
                                    onDeleteQuestion = viewModel::deleteQuestion,
                                    onLoadMore = viewModel::loadMoreQuestions,
                                    onNavigateCreate = { viewModel.selectTab(MainTab.CREATE) },
                                    onOpenSqlGuide = { viewModel.setSqlSetupDialogVisible(true) },
                                )

                                MainTab.EXPLORE -> ExploreScreen(
                                    state = state,
                                    onSearchQueryChange = viewModel::onSearchQueryChanged,
                                    onAnswerQuestion = viewModel::answerQuestion,
                                    onToggleLike = viewModel::toggleLike,
                                    onToggleComments = viewModel::toggleCommentSection,
                                    onCommentDraftChange = viewModel::onCommentDraftChanged,
                                    onSubmitComment = viewModel::submitComment,
                                    onToggleFollowCreator = { q ->
                                        viewModel.toggleFollowUser(q.userId, q.isFollowingCreator)
                                    },
                                    onOpenCreatorChat = viewModel::openDirectChat,
                                    onDeleteQuestion = viewModel::deleteQuestion,
                                    onLoadMore = viewModel::loadMoreQuestions,
                                )

                                MainTab.CREATE -> CreateScreen(
                                    state = state,
                                    onQuestionChange = viewModel::onNewQuestionChanged,
                                    onExplanationChange = viewModel::onNewExplanationChanged,
                                    onOptionChange = viewModel::onNewOptionChanged,
                                    onCorrectIndexChange = viewModel::onNewCorrectIndexChanged,
                                    onCategoryChange = viewModel::onNewCategoryChanged,
                                    onPublish = viewModel::publishQuestion,
                                )

                                MainTab.EARNINGS -> EarningsScreen(
                                    state = state,
                                    onUpiInputChange = viewModel::onUpiInputChanged,
                                    onSubmitWithdrawal = viewModel::submitWithdrawalRequest,
                                    onNavigateCreate = { viewModel.selectTab(MainTab.CREATE) },
                                    onNavigateHome = { viewModel.selectTab(MainTab.HOME) },
                                )

                                MainTab.PROFILE -> ProfileScreen(
                                    state = state,
                                    onOpenConnections = viewModel::openConnections,
                                    onOpenChat = viewModel::openChatInbox,
                                    onOpenSettings = { viewModel.setSettingsVisible(true) },
                                    onOpenSqlGuide = { viewModel.setSqlSetupDialogVisible(true) },
                                    onLogout = viewModel::logOut,
                                )
                            }
                        }
                    }
                }
            }

            if (state.showChatScreen) {
                ChatScreen(
                    state = state,
                    onBackToInbox = viewModel::backFromChatThread,
                    onClose = viewModel::closeChatScreen,
                    onOpenCommunityChat = viewModel::openCommunityChat,
                    onOpenDirectChat = viewModel::openDirectChat,
                    onRefresh = viewModel::refreshChat,
                    onDraftChange = viewModel::onChatDraftChange,
                    onSendMessage = viewModel::sendChatMessage,
                    onOpenSqlGuide = { viewModel.setSqlSetupDialogVisible(true) },
                )
            }
        }
    }

    if (state.showNotificationsSheet) {
        NotificationsSheet(
            state = state,
            onDismiss = { viewModel.setNotificationsVisible(false) },
        )
    }

    if (state.showSettingsSheet) {
        SettingsSheet(
            state = state,
            onDismiss = { viewModel.setSettingsVisible(false) },
            onSaveProfile = viewModel::updateProfile,
            onThemePreferenceChange = viewModel::setThemePreference,
        )
    }

    if (state.showConnectionsSheet) {
        ConnectionsSheet(
            state = state,
            onSelectTab = viewModel::selectConnectionsTab,
            onToggleFollow = { user ->
                viewModel.toggleFollowUser(user.userId, user.amIFollowing)
            },
            onStartChat = { user ->
                viewModel.openDirectChat(user.userId)
            },
            onDismiss = viewModel::closeConnections,
        )
    }

    if (state.showSqlSetupDialog) {
        SqlSetupDialog(
            isConfigured = state.isSupabaseConfigured,
            onDismiss = { viewModel.setSqlSetupDialogVisible(false) },
        )
    }
}

@Composable
private fun QuestionTubeTopBar(
    displayName: String,
    onRefresh: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenProfile: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.onSurface)) {
                                append("Question")
                            }
                            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                                append("Tube")
                            }
                        },
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = stringResource(R.string.tagline),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_refresh_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "Refresh QuestionTube feed",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "QuestionTube Chat",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("topbar_notifications_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Activity notifications",
                            tint = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("topbar_avatar_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayName.firstOrNull()?.uppercase() ?: "Q",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}
