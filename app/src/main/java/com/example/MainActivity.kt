package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.EyraAiEngine
import com.example.ai.configureAppCheck
import com.example.data.local.EyraLocalDatabase
import com.example.data.local.EyraPreferences
import com.example.data.model.IntelligenceMessage
import com.example.data.model.UiState
import com.example.data.remote.EyraRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOut
import com.example.ui.components.IngestMessageDialog
import com.example.ui.onboarding.OnboardingScreen
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.ConnectedAppsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.OpportunitiesScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EyraTheme
import com.example.ui.theme.LocalEyraStrings
import com.example.ui.theme.ProvideEyraStrings
import com.example.ui.viewmodel.EyraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch

object EyraRoutes {
    const val HOME = "home"
    const val MESSAGES = "messages"
    const val REMINDERS = "reminders"
    const val OPPORTUNITIES = "opportunities"
    const val ASSISTANT = "assistant"
    const val CONNECTED_APPS = "connected_apps"
    const val SETTINGS = "settings"
}

private data class BottomNavDestination(
    val route: String,
    val icon: ImageVector,
    val labelProvider: @Composable () -> String
)

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Mandatory: Configure App Check with launch intent before setContent / ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            EyraRoot()
        }
    }
}

@Composable
fun EyraRoot(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val prefs = remember { EyraPreferences(context.applicationContext) }
    val localPrefs by prefs.prefsFlow.collectAsStateWithLifecycle(initialValue = com.example.data.local.LocalPrefsState())
    val scope = rememberCoroutineScope()

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    EyraTheme(themeMode = localPrefs.themeMode) {
        ProvideEyraStrings(language = localPrefs.language) {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                val user = currentUser
                if (user == null) {
                    AuthScreen(
                        language = localPrefs.language,
                        onLanguageChange = { lang -> scope.launch { prefs.setLanguage(lang) } },
                        onAuthSuccess = {}
                    )
                } else {
                    val uid = user.uid
                    key(uid) {
                        AuthenticatedEyraShell(currentUserId = uid)
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedEyraShell(currentUserId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val viewModel: EyraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repo = EyraRepository(db)
                val aiEngine = EyraAiEngine()
                val prefs = EyraPreferences(app)
                val dao = EyraLocalDatabase.getInstance(app).capturedNotificationDao()
                EyraViewModel(
                    appContext = app,
                    repository = repo,
                    aiEngine = aiEngine,
                    preferences = prefs,
                    capturedDao = dao,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val localPrefs by viewModel.localPrefs.collectAsStateWithLifecycle()
    val captured by viewModel.capturedNotifications.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val cloudMessagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val cloudRemindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val cloudOppsState by viewModel.opportunitiesState.collectAsStateWithLifecycle()
    val cloudChatState by viewModel.assistantHistoryState.collectAsStateWithLifecycle()

    val demoMessages by viewModel.demoMessages.collectAsStateWithLifecycle()
    val demoReminders by viewModel.demoReminders.collectAsStateWithLifecycle()
    val demoOpps by viewModel.demoOpportunities.collectAsStateWithLifecycle()
    val demoChat by viewModel.demoChat.collectAsStateWithLifecycle()

    val dailyBriefingState by viewModel.dailyBriefingState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.assistantStreamingText.collectAsStateWithLifecycle()
    val assistantError by viewModel.assistantError.collectAsStateWithLifecycle()
    val isProcessing by viewModel.isProcessingMessage.collectAsStateWithLifecycle()
    val bannerMsg by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val profile = (profileState as? UiState.Success)?.data
    val isDemo = localPrefs.demoModeEnabled

    // Show onboarding once if profile loaded and onboardingComplete == false
    var onboardingDismissedLocally by remember { mutableStateOf(false) }
    val showOnboarding = profile != null && !profile.onboardingComplete && !onboardingDismissedLocally

    if (showOnboarding) {
        OnboardingScreen(
            initialName = profile?.displayName.orEmpty(),
            enabledSources = localPrefs.enabledSources,
            onToggleSource = viewModel::setSourceEnabled,
            onComplete = { name ->
                onboardingDismissedLocally = true
                viewModel.completeOnboarding(name)
            }
        )
        return
    }

    val activeMessages = if (isDemo) demoMessages else (cloudMessagesState as? UiState.Success)?.data.orEmpty()
    val activeReminders = if (isDemo) demoReminders else (cloudRemindersState as? UiState.Success)?.data.orEmpty()
    val activeOpps = if (isDemo) demoOpps else (cloudOppsState as? UiState.Success)?.data.orEmpty()
    val activeChat = if (isDemo) demoChat else (cloudChatState as? UiState.Success)?.data.orEmpty()
    val unsyncedCount = captured.count { !it.syncedToCloud }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: EyraRoutes.HOME

    var showIngestDialog by remember { mutableStateOf(false) }
    var selectedMessage by remember { mutableStateOf<IntelligenceMessage?>(null) }
    var reminderCreateSeedTitle by remember { mutableStateOf<String?>(null) }
    var reminderCreateSeedMsgId by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMsg) {
        if (!bannerMsg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMsg!!)
            viewModel.clearStatusBanner()
        }
    }

    val strings = LocalEyraStrings.current
    val navDestinations = listOf(
        BottomNavDestination(EyraRoutes.HOME, Icons.Default.Dashboard) { strings.navHome },
        BottomNavDestination(EyraRoutes.MESSAGES, Icons.Default.Inbox) { strings.navMessages },
        BottomNavDestination(EyraRoutes.REMINDERS, Icons.Default.NotificationsActive) { strings.navReminders },
        BottomNavDestination(EyraRoutes.OPPORTUNITIES, Icons.Default.RocketLaunch) { strings.navOpportunities },
        BottomNavDestination(EyraRoutes.ASSISTANT, Icons.Default.AutoAwesome) { strings.navAssistant }
    )
    val showPrimaryNav = currentRoute in navDestinations.map { it.route }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showPrimaryNav && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        navDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val labelText = dest.labelProvider()
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = labelText) },
                                label = { Text(labelText, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showPrimaryNav && useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        navDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val labelText = dest.labelProvider()
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = labelText) },
                                label = { Text(labelText, maxLines = 1) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = EyraRoutes.HOME
                    ) {
                        composable(EyraRoutes.HOME) {
                            HomeDashboardScreen(
                                displayName = profile?.displayName ?: "Executive",
                                isDemoMode = isDemo,
                                unsyncedCount = unsyncedCount,
                                messages = activeMessages,
                                reminders = activeReminders,
                                opportunities = activeOpps,
                                dailyBriefingState = dailyBriefingState,
                                isProcessing = isProcessing,
                                onExitDemo = { viewModel.setDemoMode(false) },
                                onOpenIngestDialog = { showIngestDialog = true },
                                onSyncCaptured = { viewModel.syncCapturedNotifications() },
                                onRefreshBriefing = { viewModel.refreshDailyBriefing(isDemo) },
                                onOpenMessage = { msg ->
                                    selectedMessage = msg
                                    navigateTab(EyraRoutes.MESSAGES)
                                },
                                onViewAllMessages = { navigateTab(EyraRoutes.MESSAGES) },
                                onViewAllReminders = { navigateTab(EyraRoutes.REMINDERS) },
                                onViewAllOpportunities = { navigateTab(EyraRoutes.OPPORTUNITIES) },
                                onOpenConnectedApps = { navController.navigate(EyraRoutes.CONNECTED_APPS) },
                                onOpenSettings = { navController.navigate(EyraRoutes.SETTINGS) },
                                onApproveReminder = { rem -> viewModel.approveSuggestedReminder(rem, isDemo) }
                            )
                        }

                        composable(EyraRoutes.MESSAGES) {
                            MessagesScreen(
                                isDemoMode = isDemo,
                                messages = activeMessages,
                                selectedMessage = selectedMessage,
                                onSelectMessage = { selectedMessage = it },
                                onExitDemo = { viewModel.setDemoMode(false) },
                                onOpenIngestDialog = { showIngestDialog = true },
                                onToggleStar = { viewModel.toggleMessageStar(it, isDemo) },
                                onArchive = { viewModel.archiveMessage(it, isDemo) },
                                onUpdateMessageDetails = { id, cat, imp, note ->
                                    viewModel.updateMessageDetails(id, cat, imp, note, isDemo)
                                },
                                onCreateReminderFromMessage = { msg ->
                                    reminderCreateSeedTitle = msg.extractedTasks.firstOrNull()
                                        ?: msg.aiSummary?.take(100)
                                        ?: "Follow up with ${msg.sender}"
                                    reminderCreateSeedMsgId = msg.id
                                    navigateTab(EyraRoutes.REMINDERS)
                                },
                                onDismissSuggestion = { viewModel.dismissMessageSuggestion(it, isDemo) },
                                onDeleteMessage = { id -> viewModel.deleteMessage(id, isDemo) }
                            )
                        }

                        composable(EyraRoutes.REMINDERS) {
                            RemindersScreen(
                                isDemoMode = isDemo,
                                reminders = activeReminders,
                                initialTitleForCreate = reminderCreateSeedTitle,
                                initialMessageIdForCreate = reminderCreateSeedMsgId,
                                onClearCreateSeed = {
                                    reminderCreateSeedTitle = null
                                    reminderCreateSeedMsgId = null
                                },
                                onExitDemo = { viewModel.setDemoMode(false) },
                                onCreateReminder = { title, desc, cat, prio, dueMillis, rec, msgId ->
                                    viewModel.createReminder(title, desc, cat, prio, dueMillis, rec, msgId, isDemo)
                                },
                                onApproveSuggested = { viewModel.approveSuggestedReminder(it, isDemo) },
                                onComplete = { viewModel.updateReminderStatus(it, "completed", isDemo) },
                                onSnooze = { rem, addMillis -> viewModel.snoozeReminder(rem, addMillis, isDemo) },
                                onDismiss = { viewModel.updateReminderStatus(it, "dismissed", isDemo) },
                                onDelete = { id -> viewModel.deleteReminder(id, isDemo) }
                            )
                        }

                        composable(EyraRoutes.OPPORTUNITIES) {
                            OpportunitiesScreen(
                                isDemoMode = isDemo,
                                opportunities = activeOpps,
                                onExitDemo = { viewModel.setDemoMode(false) },
                                onUpdateStatus = { id, status -> viewModel.updateOpportunityStatus(id, status, isDemo) }
                            )
                        }

                        composable(EyraRoutes.ASSISTANT) {
                            AssistantScreen(
                                isDemoMode = isDemo,
                                chatMessages = activeChat,
                                streamingReply = streamingReply,
                                errorMessage = assistantError,
                                allMessages = activeMessages,
                                onExitDemo = { viewModel.setDemoMode(false) },
                                onSendQuery = { q -> viewModel.askAssistant(q, isDemo) },
                                onOpenReferencedMessage = { msg ->
                                    selectedMessage = msg
                                    navigateTab(EyraRoutes.MESSAGES)
                                }
                            )
                        }

                        composable(EyraRoutes.CONNECTED_APPS) {
                            ConnectedAppsScreen(
                                enabledSources = localPrefs.enabledSources,
                                monitoringPaused = localPrefs.monitoringPaused,
                                onToggleSource = viewModel::setSourceEnabled,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(EyraRoutes.SETTINGS) {
                            SettingsScreen(
                                profile = profile,
                                language = localPrefs.language,
                                themeMode = localPrefs.themeMode,
                                monitoringPaused = localPrefs.monitoringPaused,
                                isDemoMode = isDemo,
                                onBack = { navController.popBackStack() },
                                onLanguageChange = viewModel::setLanguage,
                                onThemeChange = viewModel::setThemeMode,
                                onToggleMonitoringPaused = viewModel::setMonitoringPaused,
                                onToggleDemoMode = viewModel::setDemoMode,
                                onOpenConnectedApps = { navController.navigate(EyraRoutes.CONNECTED_APPS) },
                                onExportData = viewModel::exportUserData,
                                onClearMessages = viewModel::deleteAllStoredMessages,
                                onDeleteAccount = {
                                    viewModel.deleteAccountData {
                                        signOut(credentialManager, scope)
                                    }
                                },
                                onLogout = {
                                    signOut(credentialManager, scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showIngestDialog) {
        IngestMessageDialog(
            onDismiss = { showIngestDialog = false },
            onAnalyze = { src, sender, content ->
                viewModel.ingestAndAnalyzeMessage(src, sender, content, isDemo)
            }
        )
    }
}
