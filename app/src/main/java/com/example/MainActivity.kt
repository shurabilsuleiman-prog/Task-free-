package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.TaskFreeViewModel
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.screens.AdminVerificationScreen
import com.example.ui.screens.AdvertiserPortalScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HowTaskFreeWorksScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.NotificationScreen
import com.example.ui.screens.PolicyScreens
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferralScreen
import com.example.ui.screens.RegisterScreen
import com.example.ui.screens.SupportScreen
import com.example.ui.screens.TaskMarketplaceScreen
import com.example.ui.screens.UserTaskStatusScreen
import com.example.ui.screens.TransactionLedgerScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.WithdrawalScreen
import com.example.ui.components.TaskFreeErrorBoundary
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.GreenAccent
import com.example.ui.theme.NavyCard
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.TaskFreeTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.AppErrorLogger
import com.example.util.AppLanguage
import com.example.util.LocalizationHelper

open class MainActivity : ComponentActivity() {

    private val viewModel: TaskFreeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppErrorLogger.init(applicationContext)
        AppErrorLogger.installGlobalExceptionHandler(applicationContext)
        enableEdgeToEdge()
        setContent {
            TaskFreeTheme {
                MainAppNavHost(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainAppNavHost(viewModel: TaskFreeViewModel) {
    val currentRoute by viewModel.currentRoute.collectAsState()
    val currentUser by viewModel.currentUser.collectAsState()
    val currentLanguage by viewModel.currentLanguage.collectAsState()

    val showBottomNav = currentRoute in listOf("home", "tasks", "my_tasks", "wallet", "profile")

    Scaffold(
        containerColor = DarkBackground,
        bottomBar = {
            if (showBottomNav) {
                TaskFreeBottomNavigation(
                    currentRoute = currentRoute,
                    currentLanguage = currentLanguage,
                    onNavigate = { viewModel.navigateTo(it) }
                )
            }
        }
    ) { paddingValues ->
        TaskFreeErrorBoundary(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            currentRoute = currentRoute,
            userId = currentUser?.id,
            onNavigateToHome = { viewModel.navigateTo("home") }
        ) {
            when (currentRoute) {
                "home" -> HomeScreen(
                    viewModel = viewModel,
                    onNavigateToTasks = { viewModel.navigateTo("tasks") },
                    onNavigateToWallet = { viewModel.navigateTo("wallet") },
                    onNavigateToWithdrawal = { viewModel.navigateTo("withdrawal") },
                    onNavigateToReferrals = { viewModel.navigateTo("referrals") },
                    onNavigateToNotifications = { viewModel.navigateTo("notifications") },
                    onNavigateToAdmin = { viewModel.navigateTo("admin_dashboard") },
                    onNavigateToTaskDetails = { task ->
                        viewModel.selectTask(task)
                        viewModel.navigateTo("tasks")
                    },
                    onNavigateToEducationCenter = { viewModel.navigateTo("education_center") },
                    onNavigateToEasyTasks = {
                        viewModel.setTaskModeFilter("EASY")
                        viewModel.navigateTo("tasks")
                    },
                    onNavigateToAdvertiserPortal = { viewModel.navigateTo("advertiser_portal") }
                )

                "advertiser_portal" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    AdvertiserPortalScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("home") }
                    )
                }

                "education_center" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    HowTaskFreeWorksScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("home") },
                        onTryEasyTasks = {
                            viewModel.setTaskModeFilter("EASY")
                            viewModel.navigateTo("tasks")
                        },
                        onNavigateToSupport = { viewModel.navigateTo("support") }
                    )
                }

                "tasks" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    TaskMarketplaceScreen(
                        viewModel = viewModel,
                        onNavigateToTaskStatus = { viewModel.navigateTo("my_tasks") }
                    )
                }

                "my_tasks" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    UserTaskStatusScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("home") }
                    )
                }

                "wallet" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    WalletScreen(
                        viewModel = viewModel,
                        onNavigateToWithdrawal = { viewModel.navigateTo("withdrawal") },
                        onBack = { viewModel.navigateTo("home") },
                        onNavigateToLedger = { viewModel.navigateTo("ledger") }
                    )
                }

                "ledger" -> {
                    BackHandler { viewModel.navigateTo("wallet") }
                    TransactionLedgerScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("wallet") }
                    )
                }

                "withdrawal" -> {
                    BackHandler { viewModel.navigateTo("wallet") }
                    WithdrawalScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("wallet") },
                        onWithdrawalSubmitted = { viewModel.navigateTo("wallet") }
                    )
                }

                "referrals" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    ReferralScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("home") }
                    )
                }

                "notifications" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    NotificationScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("home") }
                    )
                }

                "support" -> {
                    BackHandler { viewModel.navigateTo("profile") }
                    SupportScreen(
                        viewModel = viewModel,
                        onBack = { viewModel.navigateTo("profile") }
                    )
                }

                "profile" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    ProfileScreen(
                        viewModel = viewModel,
                        onNavigateToTaskStatus = { viewModel.navigateTo("my_tasks") },
                        onNavigateToWallet = { viewModel.navigateTo("wallet") },
                        onNavigateToReferrals = { viewModel.navigateTo("referrals") },
                        onNavigateToNotifications = { viewModel.navigateTo("notifications") },
                        onNavigateToSupport = { viewModel.navigateTo("support") },
                        onNavigateToPolicies = { viewModel.navigateTo("policies") },
                        onNavigateToAdmin = { viewModel.navigateTo("admin_dashboard") },
                        onLogout = { viewModel.navigateTo("login") },
                        onNavigateToLedger = { viewModel.navigateTo("ledger") },
                        onNavigateToEducationCenter = { viewModel.navigateTo("education_center") },
                        onNavigateToAdvertiserPortal = { viewModel.navigateTo("advertiser_portal") }
                    )
                }

                "policies" -> {
                    BackHandler { viewModel.navigateTo("profile") }
                    PolicyScreens(
                        onBack = { viewModel.navigateTo("profile") }
                    )
                }

                "admin_login" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    AdminLoginScreen(
                        viewModel = viewModel,
                        onLoginSuccess = { viewModel.navigateTo("admin_dashboard") },
                        onBack = { viewModel.navigateTo("home") }
                    )
                }

                "admin_dashboard" -> {
                    BackHandler { viewModel.navigateTo("home") }
                    val currentAdmin by viewModel.currentAdmin.collectAsState()
                    val user by viewModel.currentUser.collectAsState()
                    val isAuthorized = (currentAdmin != null && (currentAdmin?.role == "admin" || currentAdmin?.role == "superadmin")) ||
                        (user != null && (user?.role == "admin" || user?.role == "superadmin"))

                    if (!isAuthorized) {
                        AdminLoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = { viewModel.navigateTo("admin_dashboard") },
                            onBack = { viewModel.navigateTo("home") }
                        )
                    } else {
                        AdminDashboardScreen(
                            viewModel = viewModel,
                            onNavigateToVerification = { viewModel.navigateTo("admin_verification") },
                            onLogout = {
                                viewModel.adminLogout()
                                viewModel.navigateTo("home")
                            },
                            onReturnToApp = { viewModel.navigateTo("home") }
                        )
                    }
                }

                "admin_verification" -> {
                    BackHandler { viewModel.navigateTo("admin_dashboard") }
                    val currentAdmin by viewModel.currentAdmin.collectAsState()
                    val user by viewModel.currentUser.collectAsState()
                    val isAuthorized = (currentAdmin != null && (currentAdmin?.role == "admin" || currentAdmin?.role == "superadmin")) ||
                        (user != null && (user?.role == "admin" || user?.role == "superadmin"))

                    if (!isAuthorized) {
                        AdminLoginScreen(
                            viewModel = viewModel,
                            onLoginSuccess = { viewModel.navigateTo("admin_verification") },
                            onBack = { viewModel.navigateTo("home") }
                        )
                    } else {
                        AdminVerificationScreen(
                            viewModel = viewModel,
                            onBack = { viewModel.navigateTo("admin_dashboard") }
                        )
                    }
                }

                "login" -> LoginScreen(
                    viewModel = viewModel,
                    onNavigateToRegister = { viewModel.navigateTo("register") },
                    onNavigateToHome = { viewModel.navigateTo("home") }
                )

                "register" -> RegisterScreen(
                    viewModel = viewModel,
                    onNavigateToLogin = { viewModel.navigateTo("login") },
                    onNavigateToHome = { viewModel.navigateTo("home") }
                )

                else -> HomeScreen(
                    viewModel = viewModel,
                    onNavigateToTasks = { viewModel.navigateTo("tasks") },
                    onNavigateToWallet = { viewModel.navigateTo("wallet") },
                    onNavigateToWithdrawal = { viewModel.navigateTo("withdrawal") },
                    onNavigateToReferrals = { viewModel.navigateTo("referrals") },
                    onNavigateToNotifications = { viewModel.navigateTo("notifications") },
                    onNavigateToAdmin = { viewModel.navigateTo("admin_dashboard") },
                    onNavigateToTaskDetails = { task ->
                        viewModel.selectTask(task)
                        viewModel.navigateTo("tasks")
                    },
                    onNavigateToEducationCenter = { viewModel.navigateTo("education_center") },
                    onNavigateToEasyTasks = {
                        viewModel.setTaskModeFilter("EASY")
                        viewModel.navigateTo("tasks")
                    },
                    onNavigateToAdvertiserPortal = { viewModel.navigateTo("advertiser_portal") }
                )
            }
        }
    }
}

@Composable
fun TaskFreeBottomNavigation(
    currentRoute: String,
    currentLanguage: AppLanguage = AppLanguage.ENGLISH,
    onNavigate: (String) -> Unit
) {
    NavigationBar(
        containerColor = NavyCard,
        tonalElevation = 8.dp
    ) {
        val navItems = listOf(
            Triple("home", LocalizationHelper.get("home", currentLanguage), Icons.Default.Home),
            Triple("tasks", LocalizationHelper.get("tasks", currentLanguage), Icons.Default.Assignment),
            Triple("my_tasks", LocalizationHelper.get("my_tasks", currentLanguage), Icons.Default.AssignmentTurnedIn),
            Triple("wallet", LocalizationHelper.get("wallet", currentLanguage), Icons.Default.AccountBalanceWallet),
            Triple("profile", LocalizationHelper.get("profile", currentLanguage), Icons.Default.Person)
        )

        navItems.forEach { (route, label, icon) ->
            val isSelected = currentRoute == route
            NavigationBarItem(
                selected = isSelected,
                onClick = { onNavigate(route) },
                icon = {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        modifier = Modifier.size(20.dp)
                    )
                },
                label = {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NavyPrimary,
                    selectedTextColor = GreenAccent,
                    indicatorColor = GreenAccent,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                )
            )
        }
    }
}
