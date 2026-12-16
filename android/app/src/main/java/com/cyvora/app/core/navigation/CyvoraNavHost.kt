package com.cyvora.app.core.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.NavHostController
import androidx.navigation.navArgument
import com.cyvora.app.BuildConfig
import com.cyvora.app.R
import androidx.compose.ui.res.stringResource
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.feature.alerts.AlertsScreen
import com.cyvora.app.feature.authentication.AuthViewModel
import com.cyvora.app.feature.authentication.ConsentScreen
import com.cyvora.app.feature.authentication.EmailVerificationScreen
import com.cyvora.app.feature.authentication.ForgotPasswordScreen
import com.cyvora.app.feature.authentication.LoginScreen
import com.cyvora.app.feature.authentication.MfaScreen
import com.cyvora.app.feature.authentication.ResetPasswordScreen
import com.cyvora.app.feature.authentication.SignUpScreen
import com.cyvora.app.feature.dashboard.DashboardScreen
import com.cyvora.app.feature.family.FamilyScreen
import com.cyvora.app.feature.profile.ProfileScreen
import com.cyvora.app.feature.scanner.ScanHistoryScreen
import com.cyvora.app.feature.scanner.ScanResultScreen
import com.cyvora.app.feature.scanner.ScannerScreen
import com.cyvora.app.feature.scanner.ScannerViewModel
import com.cyvora.app.feature.scanner.ManualScanScreen
import com.cyvora.app.feature.scanner.ManualToolsScreen
import com.cyvora.app.feature.scanner.AssistantChatScreen
import com.cyvora.app.feature.scanner.ScamReportScreen
import com.cyvora.app.feature.scanner.ScanToolsScreen
import com.cyvora.app.feature.settings.SettingsScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.net.URI

object CyvoraRoutes {
    const val LOGIN = "login"
    const val SIGN_UP = "signup"
    const val FORGOT_PASSWORD = "forgot-password"
    const val MFA = "mfa"
    const val EMAIL_VERIFICATION = "email-verification"
    const val RESET_PASSWORD = "reset-password"
    const val CONSENT = "consent"
    const val DASHBOARD = "dashboard"
    const val SCANNER = "scanner"
    const val QUICK_SCAN = "quick-scan"
    const val FULL_SCAN = "full-scan"
    const val HISTORY = "history"
    const val RESULT = "result"
    const val INTELLIGENCE = "intelligence"
    const val FAMILY = "family"
    const val ALERTS = "alerts"
    const val PROFILE = "profile"
    const val SETTINGS = "settings"
    const val TOOLS = "tools"
    const val REPORT_SCAM = "report-scam"
    const val AI_CHAT = "ai-chat"
    const val MANUAL_MESSAGE_SCAN = "manual-scan/message"
    const val MANUAL_URL_SCAN = "manual-scan/url"
    const val MANUAL_PHOTO_SCAN = "manual-scan/photo"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CyvoraNavHost(
    navController: NavHostController,
    authViewModel: AuthViewModel,
    appLanguage: String,
    onAppLanguageChange: (String) -> Unit,
    isConfigured: Boolean,
    sharedContent: String? = null,
    onSharedContentConsumed: () -> Unit = {},
) {
    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val darkTheme by authViewModel.darkTheme.collectAsStateWithLifecycle()
    val entry by navController.currentBackStackEntryAsState()
    val currentRoute = entry?.destination?.route ?: CyvoraRoutes.LOGIN
    val appRoutes = setOf(
        CyvoraRoutes.DASHBOARD,
        CyvoraRoutes.SCANNER,
        CyvoraRoutes.QUICK_SCAN,
        CyvoraRoutes.FULL_SCAN,
        CyvoraRoutes.HISTORY,
        CyvoraRoutes.RESULT,
        CyvoraRoutes.INTELLIGENCE,
        CyvoraRoutes.FAMILY,
        CyvoraRoutes.ALERTS,
        CyvoraRoutes.PROFILE,
        CyvoraRoutes.SETTINGS,
        CyvoraRoutes.TOOLS,
        CyvoraRoutes.REPORT_SCAM,
        CyvoraRoutes.AI_CHAT,
        CyvoraRoutes.MANUAL_MESSAGE_SCAN,
        CyvoraRoutes.MANUAL_URL_SCAN,
        CyvoraRoutes.MANUAL_PHOTO_SCAN,
    )
    val mainRoutes = setOf(
        CyvoraRoutes.DASHBOARD,
        CyvoraRoutes.SCANNER,
        CyvoraRoutes.FAMILY,
        CyvoraRoutes.HISTORY,
        CyvoraRoutes.PROFILE,
    )
    val bottomItems = listOf(
        BottomItem(CyvoraRoutes.DASHBOARD, "Home", Icons.Filled.Home),
        BottomItem(CyvoraRoutes.SCANNER, "Scan", Icons.Filled.Search),
        BottomItem(CyvoraRoutes.FAMILY, "Protect", Icons.Filled.Security),
        BottomItem(CyvoraRoutes.HISTORY, "Activity", Icons.Filled.History),
        BottomItem(CyvoraRoutes.PROFILE, "Profile", Icons.Filled.Person),
    )

    LaunchedEffect(authState.route) {
        val target = authState.route ?: return@LaunchedEffect
        val currentId = navController.currentDestination?.id
        if (target != currentRoute && currentId != null) {
            navController.navigate(target) {
                popUpTo(currentId) { inclusive = true }
                launchSingleTop = true
            }
        }
        authViewModel.onNavigationHandled()
    }

    LaunchedEffect(sharedContent, authState.userId, currentRoute) {
        if (
            sharedContent.isNullOrBlank() ||
            authState.userId.isNullOrBlank() ||
            currentRoute !in appRoutes ||
            currentRoute == CyvoraRoutes.FULL_SCAN
        ) {
            return@LaunchedEffect
        }
        navController.navigate(CyvoraRoutes.FULL_SCAN)
    }

    Scaffold(
        topBar = {
            if (currentRoute in mainRoutes) {
                TopAppBar(
                    title = {
                        Text(
                            when (currentRoute) {
                                CyvoraRoutes.DASHBOARD -> "Cyvora"
                                CyvoraRoutes.SCANNER -> "Security scan"
                                CyvoraRoutes.FAMILY -> "Protection"
                                CyvoraRoutes.HISTORY -> "Activity"
                                else -> "Profile"
                            },
                            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                        )
                    },
                    actions = {
                        IconButton(onClick = { navController.navigate(CyvoraRoutes.ALERTS) }) {
                            Icon(
                                Icons.Filled.Notifications,
                                contentDescription = stringResource(R.string.accessibility_security_alerts),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    ),
                )
            } else if (currentRoute in appRoutes || currentRoute.startsWith("${CyvoraRoutes.RESULT}/")) {
                TopAppBar(
                    title = {
                        Text(
                            when {
                                currentRoute.startsWith("${CyvoraRoutes.RESULT}/") -> "Scan report"
                                currentRoute == CyvoraRoutes.HISTORY -> "Scan history"
                                currentRoute == CyvoraRoutes.QUICK_SCAN -> "Security scan"
                                currentRoute == CyvoraRoutes.FULL_SCAN -> "Full scan"
                                currentRoute == CyvoraRoutes.FAMILY -> "Family protection"
                                currentRoute == CyvoraRoutes.SETTINGS -> "Settings"
                                currentRoute == CyvoraRoutes.INTELLIGENCE -> "Intelligence"
                                currentRoute == CyvoraRoutes.TOOLS -> "Tools"
                                currentRoute == CyvoraRoutes.REPORT_SCAM -> "Report a scam"
                                currentRoute == CyvoraRoutes.AI_CHAT -> "Chat with Cyvora AI"
                                currentRoute.startsWith("manual-scan/") -> "Manual scan"
                                else -> "Cyvora"
                            },
                            style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = {
                            if (!navController.popBackStack()) {
                                navController.navigate(CyvoraRoutes.DASHBOARD)
                            }
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.accessibility_back),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
                    ),
                )
            }
        },
        bottomBar = {
            if (currentRoute in mainRoutes) {
                NavigationBar(
                    modifier = Modifier
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                        .height(76.dp)
                        .clip(RoundedCornerShape(22.dp)),
                    containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surface,
                    tonalElevation = 12.dp,
                ) {
                    bottomItems.forEach { item ->
                        val selected = entry?.destination?.hierarchy?.any {
                            it.route == item.route
                        } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(CyvoraRoutes.DASHBOARD) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = androidx.compose.material3.MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedTextColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
                                indicatorColor = androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer,
                            ),
                        )
                    }
                }
            }
        },
        containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = CyvoraRoutes.LOGIN,
            modifier = Modifier.padding(padding),
        ) {
            composable(CyvoraRoutes.LOGIN) {
                LoginScreen(
                    state = authState,
                    onLogin = authViewModel::signIn,
                    onForgotPassword = { navController.navigate(CyvoraRoutes.FORGOT_PASSWORD) },
                    onSignUp = { navController.navigate(CyvoraRoutes.SIGN_UP) },
                    configured = isConfigured,
                )
            }
            composable(CyvoraRoutes.SIGN_UP) {
                SignUpScreen(
                    state = authState,
                    onSignUp = authViewModel::signUp,
                    onLogin = { navController.popBackStack() },
                )
            }
            composable(CyvoraRoutes.FORGOT_PASSWORD) {
                ForgotPasswordScreen(
                    state = authState,
                    onSubmit = authViewModel::sendPasswordRecovery,
                    onBack = { navController.popBackStack() },
                )
            }
            composable(CyvoraRoutes.MFA) {
                MfaScreen(
                    state = authState,
                    onVerify = authViewModel::verifyMfa,
                    onCancel = {
                        authViewModel.cancelMfa()
                        navController.navigate(CyvoraRoutes.LOGIN) {
                            popUpTo(CyvoraRoutes.MFA) { inclusive = true }
                        }
                    },
                )
            }
            composable(CyvoraRoutes.EMAIL_VERIFICATION) {
                EmailVerificationScreen(
                    state = authState,
                    onVerify = authViewModel::verifySignupOtp,
                    onResend = authViewModel::resendSignupOtp,
                    onBack = {
                        authViewModel.clearMessage()
                        navController.navigate(CyvoraRoutes.LOGIN) {
                            popUpTo(CyvoraRoutes.EMAIL_VERIFICATION) { inclusive = true }
                        }
                    },
                )
            }
            composable(CyvoraRoutes.RESET_PASSWORD) {
                ResetPasswordScreen(
                    state = authState,
                    onSubmit = authViewModel::updatePassword,
                    onCancel = {
                        navController.navigate(CyvoraRoutes.LOGIN) {
                            popUpTo(CyvoraRoutes.RESET_PASSWORD) { inclusive = true }
                        }
                    },
                )
            }
            composable(CyvoraRoutes.CONSENT) {
                ConsentScreen(
                    state = authState,
                    onSubmit = authViewModel::submitConsent,
                    onSignOut = authViewModel::signOut,
                )
            }
            composable(CyvoraRoutes.DASHBOARD) {
                DashboardScreen(
                    onNavigate = { route ->
                        navController.navigate(route) { launchSingleTop = true }
                    },
                )
            }
            composable(CyvoraRoutes.SCANNER) {
                ScanToolsScreen(
                    onQuickScan = { navController.navigate(CyvoraRoutes.QUICK_SCAN) },
                    onFullScan = { navController.navigate(CyvoraRoutes.FULL_SCAN) },
                    onManualTools = { navController.navigate(CyvoraRoutes.TOOLS) },
                    onReportScam = { navController.navigate(CyvoraRoutes.REPORT_SCAM) },
                    onAssistantChat = { navController.navigate(CyvoraRoutes.AI_CHAT) },
                )
            }
            composable(CyvoraRoutes.TOOLS) {
                ManualToolsScreen { scanType ->
                    val route = when (scanType) {
                        "url" -> CyvoraRoutes.MANUAL_URL_SCAN
                        "photo" -> CyvoraRoutes.MANUAL_PHOTO_SCAN
                        else -> CyvoraRoutes.MANUAL_MESSAGE_SCAN
                    }
                    navController.navigate(route)
                }
            }
            composable(CyvoraRoutes.REPORT_SCAM) {
                ScamReportScreen()
            }
            composable(CyvoraRoutes.AI_CHAT) {
                AssistantChatScreen()
            }
            composable(CyvoraRoutes.MANUAL_MESSAGE_SCAN) {
                ManualScanScreen(
                    scanType = "message",
                    onOpenResult = { scanId ->
                        navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                    },
                )
            }
            composable(CyvoraRoutes.MANUAL_URL_SCAN) {
                ManualScanScreen(
                    scanType = "url",
                    onOpenResult = { scanId ->
                        navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                    },
                )
            }
            composable(CyvoraRoutes.MANUAL_PHOTO_SCAN) {
                ManualScanScreen(
                    scanType = "photo",
                    onOpenResult = { scanId ->
                        navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                    },
                )
            }
            composable(CyvoraRoutes.QUICK_SCAN) {
                ScannerScreen(
                    autoStart = true,
                    showQuickResultsOnly = true,
                    onOpenResult = { scanId ->
                        if (scanId == null) navController.navigate(CyvoraRoutes.HISTORY)
                        else navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                    },
                )
            }
            composable(CyvoraRoutes.FULL_SCAN) {
                ScannerScreen(
                    fullScanInitially = true,
                    autoStart = true,
                    initialInput = sharedContent.orEmpty(),
                    initialScanType = sharedContent?.let(::sharedContentScanType) ?: "message",
                    onInitialInputConsumed = onSharedContentConsumed,
                    onOpenResult = { scanId ->
                        if (scanId == null) navController.navigate(CyvoraRoutes.HISTORY)
                        else navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                    },
                )
            }

            composable(CyvoraRoutes.INTELLIGENCE) {
                ScannerScreen(onOpenResult = { scanId ->
                    if (scanId == null) navController.navigate(CyvoraRoutes.HISTORY)
                    else navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                })
            }
            composable(CyvoraRoutes.HISTORY) {
                ScanHistoryScreen(onOpenResult = { scanId ->
                    navController.navigate("${CyvoraRoutes.RESULT}/$scanId")
                })
            }
            composable(
                route = "${CyvoraRoutes.RESULT}/{scanId}",
                arguments = listOf(navArgument("scanId") { type = NavType.StringType }),
            ) { backStackEntry ->
                ScanResultScreen(scanId = backStackEntry.arguments?.getString("scanId"))
            }
            composable(CyvoraRoutes.FAMILY) { FamilyScreen() }
            composable(CyvoraRoutes.ALERTS) { AlertsScreen() }
            composable(CyvoraRoutes.PROFILE) {
                ProfileScreen(
                    onOpenSettings = { navController.navigate(CyvoraRoutes.SETTINGS) },
                    accountSettingsVersion = authState.accountSettingsVersion,
                )
            }
            composable(CyvoraRoutes.SETTINGS) {
                SettingsScreen(
                    darkTheme = darkTheme,
                    onDarkThemeChange = authViewModel::saveDarkTheme,
                    appLanguage = appLanguage,
                    onAppLanguageChange = onAppLanguageChange,
                    onSignOut = authViewModel::signOut,
                    authState = authState,
                    onUpdateProfile = authViewModel::updateProfile,
                    onUpdatePassword = authViewModel::updatePassword,
                    onAccountSettingsChanged = authViewModel::notifyAccountSettingsChanged,
                )
            }
        }
    }
}

private fun sharedContentScanType(content: String): String =
    runCatching { URI(content.trim()) }
        .getOrNull()
        ?.takeIf {
            it.scheme?.lowercase() in setOf("http", "https") &&
                !it.host.isNullOrBlank() &&
                it.rawUserInfo == null
        }
        ?.let { "url" }
        ?: "message"

private data class BottomItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
