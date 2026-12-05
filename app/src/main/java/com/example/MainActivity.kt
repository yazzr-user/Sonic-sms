package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.diagnostics.PerformanceDiagnostics
import com.example.notification.SonicNotificationManager
import com.example.worker.MaintenanceWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.ui.screens.AutomationScreen
import com.example.ui.screens.ComposeScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.CustomizationEngineScreen
import com.example.ui.screens.InboxScreen
import com.example.ui.screens.LockScreen
import com.example.ui.screens.OtpVaultScreen
import com.example.ui.screens.SettingsSectionScreen
import com.example.ui.screens.SpamShieldScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.screens.ThemeStoreScreen
import com.example.ui.theme.LiquidGlassBottomNav
import com.example.ui.theme.LocalSonicTheme
import com.example.ui.theme.SonicNavTab
import com.example.ui.theme.SonicSmsTheme
import com.example.ui.theme.SonicWallpaperBackground
import com.example.ui.viewmodel.SonicViewModel
import java.net.URLEncoder

object SonicRoutes {
    const val INBOX = "inbox"
    const val OTP = "otp"
    const val SPAM = "spam"
    const val AUTOMATE = "automate"
    const val STUDIO = "studio"
    const val CONVERSATION = "conversation/{threadId}"
    const val COMPOSE = "compose?body={body}"
    const val THEME_STORE = "theme_store"
    const val CUSTOMIZER = "customizer/{tab}"
    const val SETTINGS_SECTION = "settings/{sectionKey}"

    fun conversation(threadId: Long) = "conversation/$threadId"
    fun compose(body: String? = null) =
        if (body.isNullOrBlank()) "compose" else "compose?body=${URLEncoder.encode(body, "UTF-8")}"
    fun customizer(tab: Int = 0) = "customizer/$tab"
    fun settingsSection(sectionKey: String) = "settings/$sectionKey"
}

class MainActivity : FragmentActivity() {

    private var launchThreadId by mutableStateOf<Long?>(null)
    private var launchSendText by mutableStateOf<String?>(null)
    private var warmResumeStartNs: Long = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseIntent(intent)

        val isColdLaunch = savedInstanceState == null
        setContent {
            val viewModel: SonicViewModel = viewModel()
            SonicSmsAppRoot(
                viewModel = viewModel,
                initialThreadId = launchThreadId,
                initialComposeBody = launchSendText,
                onConsumedLaunchParams = {
                    launchThreadId = null
                    launchSendText = null
                }
            )
        }

        window.decorView.post {
            PerformanceDiagnostics.markActivityFirstFrame(isColdLaunch)
        }
        lifecycleScope.launch(Dispatchers.IO) {
            SonicNotificationManager.ensureChannelsCreated(applicationContext)
            runCatching { MaintenanceWorker.schedulePeriodic(applicationContext) }
        }
    }

    override fun onStart() {
        super.onStart()
        warmResumeStartNs = System.nanoTime()
    }

    override fun onResume() {
        super.onResume()
        val startNs = warmResumeStartNs
        if (startNs > 0L) {
            window.decorView.post {
                PerformanceDiagnostics.markWarmResume(startNs)
            }
            warmResumeStartNs = 0L
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        parseIntent(intent)
    }

    private fun parseIntent(intent: Intent?) {
        if (intent == null) return
        val tid = intent.getLongExtra(EXTRA_THREAD_ID, -1L)
        if (tid > 0L) launchThreadId = tid
        val sharedBody = intent.getStringExtra(Intent.EXTRA_TEXT)
        if (!sharedBody.isNullOrBlank()) launchSendText = sharedBody
    }

    companion object {
        const val EXTRA_THREAD_ID = "extra_thread_id"
    }
}

@Composable
fun SonicSmsAppRoot(
    viewModel: SonicViewModel,
    initialThreadId: Long? = null,
    initialComposeBody: String? = null,
    onConsumedLaunchParams: () -> Unit = {}
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val unreadCount by viewModel.totalUnreadCount.collectAsStateWithLifecycle()
    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    SonicSmsTheme(
        themeConfig = themeConfig,
        lowPerformanceMode = settings.lowPerformanceMode
    ) {
        SonicWallpaperBackground {
            if (settings.isAppLockConfigured && !isUnlocked) {
                LockScreen(
                    biometricEnabled = settings.biometricLockEnabled,
                    hasPin = settings.appPinHash.isNotBlank(),
                    onVerifyPin = { pin -> viewModel.verifyPin(pin) },
                    onBiometricSuccess = { viewModel.unlockViaBiometric() }
                )
            } else {
                MainNavigationShell(
                    viewModel = viewModel,
                    unreadCount = unreadCount,
                    snackbarHostState = snackbarHostState,
                    initialThreadId = initialThreadId,
                    initialComposeBody = initialComposeBody,
                    onConsumedLaunchParams = onConsumedLaunchParams
                )
            }
        }
    }
}

@Composable
private fun MainNavigationShell(
    viewModel: SonicViewModel,
    unreadCount: Int,
    snackbarHostState: SnackbarHostState,
    initialThreadId: Long?,
    initialComposeBody: String?,
    onConsumedLaunchParams: () -> Unit
) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: SonicRoutes.INBOX
    val sonic = LocalSonicTheme.current

    LaunchedEffect(initialThreadId, initialComposeBody) {
        if (initialThreadId != null) {
            navController.navigate(SonicRoutes.conversation(initialThreadId))
            onConsumedLaunchParams()
        } else if (!initialComposeBody.isNullOrBlank()) {
            navController.navigate(SonicRoutes.compose(initialComposeBody))
            onConsumedLaunchParams()
        }
    }

    val topTabs = listOf(
        SonicNavTab(SonicRoutes.INBOX, "Inbox", Icons.AutoMirrored.Filled.Chat, badgeCount = unreadCount),
        SonicNavTab(SonicRoutes.OTP, "OTP", Icons.Filled.Key),
        SonicNavTab(SonicRoutes.SPAM, "Shield", Icons.Filled.Shield),
        SonicNavTab(SonicRoutes.AUTOMATE, "Automate", Icons.Filled.AutoAwesome),
        SonicNavTab(SonicRoutes.STUDIO, "Studio", Icons.Filled.Palette)
    )
    val showBottomBar = currentRoute in topTabs.map { it.route }

    val navigateTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(SonicRoutes.INBOX) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp || (sonic.config.navigationStyle == "rail" && maxWidth >= 600.dp)

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { padding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (useRail && showBottomBar) {
                    NavigationRail(
                        containerColor = sonic.glassSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        topTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = SonicRoutes.INBOX,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(SonicRoutes.INBOX) {
                            InboxScreen(
                                viewModel = viewModel,
                                onOpenConversation = { tid -> navController.navigate(SonicRoutes.conversation(tid)) },
                                onOpenCompose = { body -> navController.navigate(SonicRoutes.compose(body)) }
                            )
                        }
                        composable(SonicRoutes.OTP) {
                            OtpVaultScreen(
                                viewModel = viewModel,
                                onOpenConversation = { tid -> navController.navigate(SonicRoutes.conversation(tid)) }
                            )
                        }
                        composable(SonicRoutes.SPAM) {
                            SpamShieldScreen(
                                viewModel = viewModel,
                                onOpenConversation = { tid -> navController.navigate(SonicRoutes.conversation(tid)) }
                            )
                        }
                        composable(SonicRoutes.AUTOMATE) {
                            AutomationScreen(viewModel = viewModel)
                        }
                        composable(SonicRoutes.STUDIO) {
                            StudioHubScreen(
                                viewModel = viewModel,
                                onOpenThemeStore = { navController.navigate(SonicRoutes.THEME_STORE) },
                                onOpenCustomizer = { tab -> navController.navigate(SonicRoutes.customizer(tab)) },
                                onOpenSettingsSection = { key -> navController.navigate(SonicRoutes.settingsSection(key)) }
                            )
                        }
                        composable(
                            route = SonicRoutes.CONVERSATION,
                            arguments = listOf(navArgument("threadId") { type = NavType.LongType })
                        ) { entry ->
                            val tid = entry.arguments?.getLong("threadId") ?: 0L
                            ConversationScreen(
                                threadId = tid,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onForwardToCompose = { text -> navController.navigate(SonicRoutes.compose(text)) }
                            )
                        }
                        composable(
                            route = SonicRoutes.COMPOSE,
                            arguments = listOf(navArgument("body") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            })
                        ) { entry ->
                            val body = entry.arguments?.getString("body")
                            ComposeScreen(
                                initialBody = body,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onConversationCreated = { tid ->
                                    navController.popBackStack()
                                    navController.navigate(SonicRoutes.conversation(tid))
                                }
                            )
                        }
                        composable(SonicRoutes.THEME_STORE) {
                            ThemeStoreScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenCustomizer = { navController.navigate(SonicRoutes.customizer(0)) }
                            )
                        }
                        composable(
                            route = SonicRoutes.CUSTOMIZER,
                            arguments = listOf(navArgument("tab") { type = NavType.IntType })
                        ) { entry ->
                            val tab = entry.arguments?.getInt("tab") ?: 0
                            CustomizationEngineScreen(
                                initialTab = tab,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = SonicRoutes.SETTINGS_SECTION,
                            arguments = listOf(navArgument("sectionKey") { type = NavType.StringType })
                        ) { entry ->
                            val key = entry.arguments?.getString("sectionKey") ?: "general"
                            SettingsSectionScreen(
                                sectionKey = key,
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onOpenCustomizerChat = { navController.navigate(SonicRoutes.customizer(3)) }
                            )
                        }
                    }

                    if (showBottomBar && !useRail) {
                        LiquidGlassBottomNav(
                            tabs = topTabs,
                            currentRoute = currentRoute,
                            onSelect = navigateTab,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
