package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bmsoft.tajerlite.MainViewModel
import com.bmsoft.tajerlite.ui.components.ProIcon
import com.bmsoft.tajerlite.ui.screens.AccessDeniedScreen
import com.bmsoft.tajerlite.ui.screens.ActivationScreen
import com.bmsoft.tajerlite.ui.screens.BackupScreen
import com.bmsoft.tajerlite.ui.screens.BulkMessagingScreen
import com.bmsoft.tajerlite.ui.screens.CardsInventoryScreen
import com.bmsoft.tajerlite.ui.screens.CustomersScreen
import com.bmsoft.tajerlite.ui.screens.DailyCashReportScreen
import com.bmsoft.tajerlite.ui.screens.DashboardScreen
import com.bmsoft.tajerlite.ui.screens.DisclaimerScreen
import com.bmsoft.tajerlite.ui.screens.GuideScreen
import com.bmsoft.tajerlite.ui.screens.InvoiceScreen
import com.bmsoft.tajerlite.ui.screens.LockScreen
import com.bmsoft.tajerlite.ui.screens.ProductsScreen
import com.bmsoft.tajerlite.ui.screens.ReportsScreen
import com.bmsoft.tajerlite.ui.screens.SettingsScreen
import com.bmsoft.tajerlite.ui.screens.SplashScreen
import com.bmsoft.tajerlite.ui.screens.StatementSectionScreen
import com.bmsoft.tajerlite.ui.screens.StocktakingScreen
import com.bmsoft.tajerlite.ui.screens.VouchersScreen
import com.bmsoft.tajerlite.ui.screens.WelcomeScreen
import com.bmsoft.tajerlite.ui.theme.BrandBlueDark
import com.bmsoft.tajerlite.ui.theme.BrandGold
import com.bmsoft.tajerlite.ui.theme.LocalAppStrings
import com.bmsoft.tajerlite.ui.theme.TajerLiteTheme
import com.bmsoft.tajerlite.ui.theme.stringsForLanguage
import com.bmsoft.tajerlite.utils.AppPermissionKey
import com.bmsoft.tajerlite.utils.LicenseManager

private data class NavTabItem(
    val route: String,
    val label: String,
    val iconRes: Int,
    val tag: String
)

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        LicenseManager.ensureTrialInitialized(this)
        enableEdgeToEdge()
        setContent {
            val vm: MainViewModel = viewModel()
            val language by vm.language.collectAsStateWithLifecycle()
            val fontFamily by vm.fontFamily.collectAsStateWithLifecycle()
            val themeMode by vm.themeMode.collectAsStateWithLifecycle()
            val accentPalette by vm.accentPalette.collectAsStateWithLifecycle()
            val isAppLocked by vm.isAppLocked.collectAsStateWithLifecycle()
            val activeUser by vm.activeUser.collectAsStateWithLifecycle()
            val hasAcceptedDisclaimer by vm.hasAcceptedDisclaimer.collectAsStateWithLifecycle()
            val allTransactions by vm.transactions.collectAsStateWithLifecycle()

            val isEn = language == "en"
            val layoutDir = if (isEn) LayoutDirection.Ltr else LayoutDirection.Rtl
            val strings = stringsForLanguage(language)

            val initialStartDestination = remember {
                when {
                    !vm.hasSeenSplash.value -> "splash"
                    !vm.hasSeenWelcome.value -> "welcome"
                    !vm.hasAcceptedDisclaimer.value -> "disclaimer"
                    else -> "dashboard"
                }
            }

            LaunchedEffect(hasAcceptedDisclaimer) {
                if (hasAcceptedDisclaimer) {
                    vm.triggerDailyAlertsIfNeeded()
                }
            }

            CompositionLocalProvider(
                LocalLayoutDirection provides layoutDir,
                LocalAppStrings provides strings
            ) {
                TajerLiteTheme(
                    fontChoice = fontFamily,
                    themeMode = themeMode,
                    accentPalette = accentPalette
                ) {
                    if (hasAcceptedDisclaimer && isAppLocked) {
                        LockScreen(vm = vm)
                    } else {
                        val navController = rememberNavController()
                        val backStackEntry by navController.currentBackStackEntryAsState()
                        val currentRoute = backStackEntry?.destination?.route

                        val navigateTab: (String) -> Unit = { route ->
                            if (currentRoute != route) {
                                navController.navigate(route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }

                        val tabAllowed: (String) -> Boolean = { route ->
                            when (route) {
                                "dashboard" -> true
                                "products" -> activeUser.grants(AppPermissionKey.INVENTORY)
                                "invoices" -> activeUser.grants(AppPermissionKey.SALES)
                                "customers" -> activeUser.grants(AppPermissionKey.CUSTOMERS)
                                "reports" -> activeUser.grants(AppPermissionKey.REPORTS)
                                "settings" -> activeUser.grants(AppPermissionKey.ADMIN_SETTINGS)
                                else -> false
                            }
                        }

                        val primaryTabs = listOf(
                            NavTabItem(
                                route = "dashboard",
                                label = if (isEn) "Home" else "الرئيسية",
                                iconRes = R.drawable.ic_pro_dashboard,
                                tag = "nav_dashboard"
                            ),
                            NavTabItem(
                                route = "invoices",
                                label = if (isEn) "Invoice" else "فاتورة",
                                iconRes = R.drawable.ic_pro_invoice,
                                tag = "nav_invoices"
                            ),
                            NavTabItem(
                                route = "customers",
                                label = if (isEn) "Clients" else "العملاء",
                                iconRes = R.drawable.ic_pro_customers,
                                tag = "nav_customers"
                            ),
                            NavTabItem(
                                route = "settings",
                                label = if (isEn) "Settings" else "الإعدادات",
                                iconRes = R.drawable.ic_pro_settings,
                                tag = "nav_settings"
                            )
                        )

                        val visibleTabs = primaryTabs.filter { tabAllowed(it.route) }.take(4)
                        val primaryRoutes = visibleTabs.map { it.route }.toSet()
                        val showBottomBar = currentRoute != null &&
                            currentRoute in primaryRoutes &&
                            visibleTabs.size >= 2

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            bottomBar = {
                                if (showBottomBar) {
                                    Column {
                                        HorizontalDivider(
                                            thickness = 1.dp,
                                            color = BrandGold.copy(alpha = 0.35f)
                                        )
                                        NavigationBar(
                                            containerColor = BrandBlueDark,
                                            contentColor = Color.White,
                                            tonalElevation = 10.dp,
                                            windowInsets = NavigationBarDefaults.windowInsets
                                        ) {
                                            visibleTabs.forEach { tab ->
                                                val selected = currentRoute == tab.route
                                                NavigationBarItem(
                                                    selected = selected,
                                                    onClick = { navigateTab(tab.route) },
                                                    alwaysShowLabel = true,
                                                    icon = {
                                                        ProIcon(
                                                            resId = tab.iconRes,
                                                            contentDescription = tab.label,
                                                            size = if (selected) 24.dp else 20.dp,
                                                            modifier = Modifier.alpha(if (selected) 1f else 0.78f)
                                                        )
                                                    },
                                                    label = {
                                                        Text(
                                                            text = tab.label,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            color = if (selected) BrandGold else Color.White.copy(alpha = 0.78f),
                                                            maxLines = 1,
                                                            softWrap = false,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    },
                                                    colors = NavigationBarItemDefaults.colors(
                                                        indicatorColor = BrandGold.copy(alpha = 0.22f),
                                                        selectedIconColor = BrandGold,
                                                        selectedTextColor = BrandGold,
                                                        unselectedIconColor = Color.White.copy(alpha = 0.78f),
                                                        unselectedTextColor = Color.White.copy(alpha = 0.78f)
                                                    ),
                                                    modifier = Modifier.testTag(tab.tag)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        ) { paddingValues ->
                            NavHost(
                                navController = navController,
                                startDestination = initialStartDestination,
                                modifier = Modifier.padding(paddingValues)
                            ) {
                                composable("splash") {
                                    SplashScreen(
                                        onContinue = {
                                            vm.markSplashSeen()
                                            val next = when {
                                                !vm.hasSeenWelcome.value -> "welcome"
                                                !vm.hasAcceptedDisclaimer.value -> "disclaimer"
                                                else -> "dashboard"
                                            }
                                            navController.navigate(next) {
                                                popUpTo("splash") { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable("welcome") {
                                    WelcomeScreen(
                                        onStartNow = {
                                            vm.markWelcomeSeen()
                                            val next = if (!vm.hasAcceptedDisclaimer.value) "disclaimer" else "dashboard"
                                            navController.navigate(next) {
                                                popUpTo("welcome") { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable("disclaimer") {
                                    DisclaimerScreen(
                                        isReadOnly = false,
                                        onAccept = {
                                            vm.acceptDisclaimer()
                                            navController.navigate("dashboard") {
                                                popUpTo("disclaimer") { inclusive = true }
                                            }
                                        }
                                    )
                                }
                                composable("disclaimer_view") {
                                    DisclaimerScreen(
                                        isReadOnly = true,
                                        onBack = { navController.popBackStack() }
                                    )
                                }
                                composable("guide") {
                                    GuideScreen(onBack = { navController.popBackStack() })
                                }
                                composable("activation") {
                                    ActivationScreen(onBack = { navController.popBackStack() })
                                }
                                composable("backup") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.BACKUP),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        BackupScreen(vm = vm, onBack = { navController.popBackStack() })
                                    }
                                }
                                composable("dashboard") {
                                    DashboardScreen(
                                        vm = vm,
                                        onOpenInvoiceType = { invType -> navController.navigate("invoices/$invType") },
                                        onOpenSection = { secType -> navController.navigate("section/$secType") },
                                        onOpenProducts = { navController.navigate("products") },
                                        onOpenCustomers = { navigateTab("customers") },
                                        onOpenReports = { navController.navigate("reports") },
                                        onOpenCards = { navController.navigate("cards") },
                                        onOpenDailyReport = { navController.navigate("daily_report") },
                                        onOpenSettings = { navigateTab("settings") },
                                        onOpenVouchers = { navController.navigate("vouchers") },
                                        onOpenMessaging = { navController.navigate("messaging") },
                                        onOpenStocktaking = { navController.navigate("stocktaking") },
                                        onOpenBackup = { navController.navigate("backup") },
                                        onOpenGuide = { navController.navigate("guide") },
                                        onOpenActivation = { navController.navigate("activation") }
                                    )
                                }
                                composable(
                                    route = "section/{sectionType}",
                                    arguments = listOf(navArgument("sectionType") { type = NavType.StringType })
                                ) { entry ->
                                    val sectionType = entry.arguments?.getString("sectionType") ?: "operations"
                                    val allowed = when (sectionType) {
                                        "operations" -> activeUser.grants(AppPermissionKey.SALES) ||
                                            activeUser.grants(AppPermissionKey.PURCHASES) ||
                                            activeUser.grants(AppPermissionKey.VOUCHERS_CASH)
                                        "payments" -> activeUser.grants(AppPermissionKey.VOUCHERS_CASH) ||
                                            activeUser.grants(AppPermissionKey.CUSTOMERS)
                                        "credit_purchases", "suppliers" -> activeUser.grants(AppPermissionKey.PURCHASES)
                                        "batches" -> activeUser.grants(AppPermissionKey.INVENTORY)
                                        else -> activeUser.grants(AppPermissionKey.SALES)
                                    }
                                    GuardedRoute(
                                        allowed = allowed,
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        StatementSectionScreen(
                                            sectionType = sectionType,
                                            vm = vm,
                                            onBack = { navController.popBackStack() },
                                            onEditInvoice = { invRef -> navController.navigate("invoices_edit/$invRef") },
                                            onOpenPurchaseReturn = { navController.navigate("invoices/purchase_return") },
                                            onOpenStocktaking = { navController.navigate("stocktaking") }
                                        )
                                    }
                                }
                                composable("products") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.INVENTORY),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        ProductsScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() },
                                            onOpenStocktaking = { navController.navigate("stocktaking") }
                                        )
                                    }
                                }
                                composable("invoices") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.SALES),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        InvoiceScreen(
                                            vm = vm,
                                            initialType = "sale",
                                            onBack = if ("invoices" in primaryRoutes) null else {
                                                { navController.popBackStack() }
                                            }
                                        )
                                    }
                                }
                                composable(
                                    route = "invoices/{type}",
                                    arguments = listOf(navArgument("type") { type = NavType.StringType })
                                ) { entry ->
                                    val invType = entry.arguments?.getString("type") ?: "sale"
                                    val allowed = if (invType.startsWith("purchase")) {
                                        activeUser.grants(AppPermissionKey.PURCHASES)
                                    } else {
                                        activeUser.grants(AppPermissionKey.SALES)
                                    }
                                    GuardedRoute(
                                        allowed = allowed,
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        InvoiceScreen(
                                            vm = vm,
                                            initialType = invType,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                                composable(
                                    route = "invoices_edit/{editRef}",
                                    arguments = listOf(navArgument("editRef") { type = NavType.StringType })
                                ) { entry ->
                                    val editRef = entry.arguments?.getString("editRef")
                                    val isPurchaseEdit = allTransactions.firstOrNull { it.invoiceRef == editRef }
                                        ?.type?.startsWith("purchase") == true
                                    val allowed = if (isPurchaseEdit) {
                                        activeUser.grants(AppPermissionKey.PURCHASES)
                                    } else {
                                        activeUser.grants(AppPermissionKey.SALES)
                                    }
                                    GuardedRoute(
                                        allowed = allowed,
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        InvoiceScreen(
                                            vm = vm,
                                            editInvoiceRef = editRef,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                                composable("customers") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.CUSTOMERS),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        CustomersScreen(
                                            vm = vm,
                                            onOpenVouchers = { navController.navigate("vouchers") },
                                            onOpenMessaging = { navController.navigate("messaging") }
                                        )
                                    }
                                }
                                composable("stocktaking") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.INVENTORY),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        StocktakingScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                                composable("reports") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.REPORTS),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        ReportsScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() },
                                            onEditInvoice = { invRef -> navController.navigate("invoices_edit/$invRef") }
                                        )
                                    }
                                }
                                composable("settings") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.ADMIN_SETTINGS),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        SettingsScreen(
                                            vm = vm,
                                            onOpenBackup = { navController.navigate("backup") },
                                            onOpenGuide = { navController.navigate("guide") },
                                            onOpenDisclaimer = { navController.navigate("disclaimer_view") },
                                            onOpenActivation = { navController.navigate("activation") }
                                        )
                                    }
                                }
                                composable("cards") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.INVENTORY),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        CardsInventoryScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                                composable("daily_report") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.VOUCHERS_CASH),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        DailyCashReportScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                                composable("vouchers") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.VOUCHERS_CASH),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        VouchersScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                                composable("messaging") {
                                    GuardedRoute(
                                        allowed = activeUser.grants(AppPermissionKey.CUSTOMERS),
                                        userName = activeUser.name,
                                        isEn = isEn,
                                        onBack = { navController.popBackStack() },
                                        onSwitchAccount = { vm.lockApp() }
                                    ) {
                                        BulkMessagingScreen(
                                            vm = vm,
                                            onBack = { navController.popBackStack() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuardedRoute(
    allowed: Boolean,
    userName: String,
    isEn: Boolean,
    onBack: () -> Unit,
    onSwitchAccount: () -> Unit,
    content: @Composable () -> Unit
) {
    if (allowed) {
        content()
    } else {
        AccessDeniedScreen(
            userName = userName,
            isEn = isEn,
            onBack = onBack,
            onSwitchAccount = onSwitchAccount
        )
    }
}
