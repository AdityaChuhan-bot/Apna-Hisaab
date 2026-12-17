package com.example

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.example.data.local.entity.PartyType
import com.example.data.local.entity.TransactionType
import com.example.data.update.UpdateNotificationHelper
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.screens.AdvancedSettingsScreen
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.AppUpdateScreen
import com.example.ui.screens.BillingScreen
import com.example.ui.screens.BusinessCardScreen
import com.example.ui.screens.CashbookScreen
import com.example.ui.screens.CustomersScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ImportWizardScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.PartyDetailScreen
import com.example.ui.screens.PartyEditorDialog
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TransactionEditorDialog
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.UpiQrScreen
import com.example.data.local.AnimationStyle
import com.example.ui.components.LiquidGlassBackdrop
import com.example.ui.components.LocalBottomBarScrollConnection
import com.example.ui.components.showErrorWithRetry
import com.example.ui.theme.KhataMotion
import com.example.ui.theme.KhataProTheme
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import com.example.ui.viewmodel.KhataProViewModel

const val ROUTE_HOME = "home"
const val ROUTE_CUSTOMERS = "customers"
const val ROUTE_SUPPLIERS = "suppliers"
const val ROUTE_TRANSACTIONS = "transactions"
const val ROUTE_REPORTS = "reports"
const val ROUTE_SETTINGS = "settings"
const val ROUTE_ADVANCED_SETTINGS = "advanced_settings"
const val ROUTE_PARTY_DETAIL = "party_detail/{partyId}"
const val ROUTE_IMPORT_WIZARD = "import_wizard"
const val ROUTE_REMINDERS = "reminders"
const val ROUTE_BILLING = "billing"
const val ROUTE_INVENTORY = "inventory"
const val ROUTE_CASHBOOK = "cashbook"
const val ROUTE_BUSINESS_CARD = "business_card"
const val ROUTE_UPI_QR = "upi_qr?partyId={partyId}&amountPaise={amountPaise}"
const val ROUTE_APP_UPDATE = "app_update"

private data class TopLevelDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private data class TransactionModalRequest(
    val editingTransactionId: Long? = null,
    val preselectedPartyId: Long? = null,
    val preselectedType: TransactionType = TransactionType.YOU_GAVE
)

private val TopLevelRoutes = listOf(
    ROUTE_HOME,
    ROUTE_CUSTOMERS,
    ROUTE_SUPPLIERS,
    ROUTE_TRANSACTIONS,
    ROUTE_SETTINGS
)

private fun topLevelIndex(route: String?): Int = TopLevelRoutes.indexOf(route)

class MainActivity : FragmentActivity() {

    private val viewModel: KhataProViewModel by viewModels()
    private val openUpdatesSignal = kotlinx.coroutines.flow.MutableStateFlow(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)
        enableEdgeToEdge()
        enableHighestRefreshRate()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
            val shouldOpenUpdates by openUpdatesSignal.collectAsStateWithLifecycle()
            var showLaunchReveal by rememberSaveable { mutableStateOf(true) }

            KhataProTheme(
                themeMode = settings.themeMode,
                language = settings.language,
                animationPreferences = settings.animationPreferences
            ) {
                LiquidGlassBackdrop(modifier = Modifier.fillMaxSize()) {
                    if (settings.isPinEnabled && !isUnlocked) {
                        AppLockScreen(
                            businessName = settings.businessName,
                            biometricEnabled = settings.biometricEnabled,
                            onVerifyPin = { viewModel.verifyPin(it) },
                            onUnlocked = { viewModel.markUnlocked() }
                        )
                    } else {
                        KhataProShell(
                            viewModel = viewModel,
                            settings = settings,
                            shouldOpenUpdates = shouldOpenUpdates,
                            onConsumedOpenUpdates = { openUpdatesSignal.value = false }
                        )
                    }

                    if (showLaunchReveal) {
                        KhataLaunchSplash(
                            businessName = settings.businessName,
                            onFinished = { showLaunchReveal = false }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATES, false) == true) {
            openUpdatesSignal.value = true
            intent.removeExtra(UpdateNotificationHelper.EXTRA_OPEN_UPDATES)
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enableHighestRefreshRate()
        }
    }

    /**
     * Unlocks the display's maximum supported refresh rate (90Hz / 120Hz / 144Hz) on high-refresh
     * Android devices that otherwise default third-party apps to 60Hz.
     */
    private fun enableHighestRefreshRate() {
        runCatching {
            val activeDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return

            val currentMode = activeDisplay.mode
            val bestMode = activeDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: activeDisplay.supportedModes.maxByOrNull { it.refreshRate }
                ?: return

            val params = window.attributes
            if (params.preferredDisplayModeId != bestMode.modeId ||
                params.preferredRefreshRate != bestMode.refreshRate
            ) {
                params.preferredDisplayModeId = bestMode.modeId
                params.preferredRefreshRate = bestMode.refreshRate
                window.attributes = params
            }
        }
    }
}

@Composable
private fun KhataLaunchSplash(
    businessName: String,
    onFinished: () -> Unit
) {
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    if (!animPrefs.allowEssentialMotion) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }

    val contentAlpha = remember { Animatable(0f) }
    val contentOffsetY = remember { Animatable(if (animPrefs.allowDecorativeMotion) 18f else 0f) }
    val exitAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            contentAlpha.animateTo(
                1f,
                KhataMotion.tweenSpec(animPrefs, 170, KhataMotion.EmphasizedDecelerate, essential = true)
            )
        }
        if (animPrefs.allowDecorativeMotion) {
            launch {
                contentOffsetY.animateTo(
                    0f,
                    KhataMotion.tweenSpec(animPrefs, 190, KhataMotion.EmphasizedDecelerate, essential = false)
                )
            }
        }
        val holdMs = animPrefs.duration(280, essential = true).coerceAtLeast(80)
        delay(holdMs.toLong())
        exitAlpha.animateTo(
            0f,
            KhataMotion.tweenSpec(animPrefs, 170, KhataMotion.EmphasizedAccelerate, essential = true)
        )
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = exitAlpha.value }
            .background(
                Brush.verticalGradient(
                    colors = listOf(khataColors.heroStart, khataColors.heroEnd)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.graphicsLayer {
                alpha = contentAlpha.value
                translationY = contentOffsetY.value
            }
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(KhataTokens.HeroRadius))
                    .background(khataColors.heroSurfaceOverlay),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = "Apna Hisaab",
                    tint = khataColors.onHero,
                    modifier = Modifier.size(KhataTokens.AvatarSm)
                )
            }
            Spacer(Modifier.height(KhataTokens.SpacingLg))
            Text(
                text = "Apna Hisaab",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                color = khataColors.onHero
            )
            Spacer(Modifier.height(KhataTokens.SpacingXs))
            Text(
                text = businessName.takeIf { it.isNotBlank() && it != "My Business" }
                    ?: "Commercial Business Ledger",
                style = MaterialTheme.typography.bodySmall,
                color = khataColors.onHeroMuted
            )
        }
    }
}

@Composable
private fun KhataProShell(
    viewModel: KhataProViewModel,
    settings: com.example.data.local.AppSettings,
    shouldOpenUpdates: Boolean = false,
    onConsumedOpenUpdates: () -> Unit = {}
) {
    val strings = LocalKhataStrings.current
    val khataColors = LocalKhataColors.current
    val animPrefs = LocalAnimationPreferences.current
    val haptic = LocalHapticFeedback.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    var txnModalRequest by remember { mutableStateOf<TransactionModalRequest?>(null) }
    var quickAddPartyType by remember { mutableStateOf<PartyType?>(null) }
    var quickAddPartyForTxn by remember { mutableStateOf(false) }
    var isBottomBarVisible by rememberSaveable { mutableStateOf(true) }

    val bottomBarScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -16f && isBottomBarVisible) {
                    isBottomBarVisible = false
                } else if (dy > 14f && !isBottomBarVisible) {
                    isBottomBarVisible = true
                }
                return Offset.Zero
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.uiMessage.collect { msg ->
            val isError = msg.contains("failed", ignoreCase = true) ||
                msg.contains("error", ignoreCase = true) ||
                msg.contains("could not", ignoreCase = true) ||
                msg.contains("unable", ignoreCase = true)
            if (isError) {
                snackbarHostState.showErrorWithRetry(
                    message = msg,
                    onRetry = { viewModel.refreshLocalBackups() }
                )
            } else {
                snackbarHostState.showSnackbar(
                    message = msg,
                    duration = SnackbarDuration.Short
                )
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.undoDeleteEvent.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = strings.undo,
                duration = SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDeleteTransaction(event.transactionId)
            }
        }
    }

    // 5-tab Main Navigation: Home, Customers, Suppliers, Transactions, More
    val topDestinations = remember(strings) {
        listOf(
            TopLevelDestination(ROUTE_HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            TopLevelDestination(ROUTE_CUSTOMERS, strings.customers, Icons.Filled.Group, Icons.Outlined.Group, "nav_customers"),
            TopLevelDestination(ROUTE_SUPPLIERS, strings.suppliers, Icons.Filled.Storefront, Icons.Outlined.Storefront, "nav_suppliers"),
            TopLevelDestination(ROUTE_TRANSACTIONS, strings.navTransactions, Icons.AutoMirrored.Filled.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_transactions"),
            TopLevelDestination(ROUTE_SETTINGS, strings.navMore, Icons.Filled.GridView, Icons.Outlined.GridView, "nav_more")
        )
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val isTopLevel = currentRoute in TopLevelRoutes

    LaunchedEffect(currentRoute) {
        isBottomBarVisible = true
    }

    LaunchedEffect(shouldOpenUpdates) {
        if (shouldOpenUpdates) {
            onConsumedOpenUpdates()
            if (currentRoute != ROUTE_APP_UPDATE) {
                navController.navigate(ROUTE_APP_UPDATE) {
                    launchSingleTop = true
                }
            }
        }
    }

    fun navigateTopLevel(route: String) {
        isBottomBarVisible = true
        if (currentRoute == route) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun openUpiQr(partyId: Long = -1L, amountPaise: Long = 0L) {
        navController.navigate("upi_qr?partyId=$partyId&amountPaise=$amountPaise")
    }

    CompositionLocalProvider(LocalBottomBarScrollConnection provides bottomBarScrollConnection) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            AnimatedVisibility(
                visible = useRail && isTopLevel,
                enter = if (!animPrefs.allowEssentialMotion) {
                    EnterTransition.None
                } else if (animPrefs.reduceMotion) {
                    fadeIn(KhataMotion.tweenSpec(animPrefs, 150, KhataMotion.EmphasizedDecelerate))
                } else {
                    slideInHorizontally(
                        animationSpec = KhataMotion.navSlideSpring(animPrefs),
                        initialOffsetX = { -it }
                    ) + fadeIn(KhataMotion.tweenSpec(animPrefs, 180))
                },
                exit = if (!animPrefs.allowEssentialMotion) {
                    ExitTransition.None
                } else if (animPrefs.reduceMotion) {
                    fadeOut(KhataMotion.tweenSpec(animPrefs, 120, KhataMotion.StandardEasing))
                } else {
                    slideOutHorizontally(
                        animationSpec = KhataMotion.navSlideSpring(animPrefs),
                        targetOffsetX = { -it }
                    ) + fadeOut(KhataMotion.tweenSpec(animPrefs, 140))
                }
            ) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = khataColors.effectiveGlassBarSurface
                ) {
                    topDestinations.forEach { dest ->
                        val selected = currentRoute == dest.route
                        val railInteraction = remember { MutableInteractionSource() }
                        val railIconScaleState = animateFloatAsState(
                            targetValue = if (selected && animPrefs.allowDecorativeMotion) 1.12f else 1f,
                            animationSpec = KhataMotion.tabBounceSpring(animPrefs),
                            label = "railIconScale_${dest.route}"
                        )
                        NavigationRailItem(
                            selected = selected,
                            onClick = { navigateTopLevel(dest.route) },
                            interactionSource = railInteraction,
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label,
                                    modifier = Modifier.graphicsLayer {
                                        val s = railIconScaleState.value
                                        scaleX = s
                                        scaleY = s
                                    }
                                )
                            },
                            label = { Text(dest.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .pressScale(railInteraction, pressedScale = 0.90f)
                                .testTag(dest.testTag)
                        )
                    }
                }
            }

            // Pure GPU-driven bottom-bar hide/show progress (zero Scaffold innerPadding relayout on scroll)
            val bottomBarHideProgress = animateFloatAsState(
                targetValue = if (isBottomBarVisible) 0f else 1f,
                animationSpec = KhataMotion.tweenSpec(
                    prefs = animPrefs,
                    baseMs = 200,
                    easing = KhataMotion.EmphasizedDecelerate,
                    essential = true
                ),
                label = "bottomBarHideProgress"
            )
            val density = LocalDensity.current
            val fabBottomOffsetPx = remember(density) { with(density) { 80.dp.toPx() } }

            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(
                            bottom = if (!useRail && isTopLevel) 84.dp else 0.dp
                        )
                    )
                },
                floatingActionButton = {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isTopLevel && currentRoute != ROUTE_SETTINGS,
                        enter = KhataMotion.fabEnter(animPrefs),
                        exit = KhataMotion.fabExit(animPrefs)
                    ) {
                        val fabInteraction = remember { MutableInteractionSource() }
                        ExtendedFloatingActionButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                txnModalRequest = TransactionModalRequest()
                            },
                            interactionSource = fabInteraction,
                            icon = { Icon(Icons.Filled.Add, contentDescription = strings.addEntry) },
                            text = { Text(strings.addEntry, style = MaterialTheme.typography.labelLarge) },
                            shape = RoundedCornerShape(KhataTokens.CardRadius),
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(bottom = if (!useRail && isTopLevel) 80.dp else 0.dp)
                                .graphicsLayer {
                                    if (!useRail && isTopLevel) {
                                        translationY = bottomBarHideProgress.value * fabBottomOffsetPx
                                    }
                                }
                                .pressScale(fabInteraction, pressedScale = 0.92f)
                                .testTag("fab_add_transaction")
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        enterTransition = {
                            val fromIdx = topLevelIndex(initialState.destination.route)
                            val toIdx = topLevelIndex(targetState.destination.route)
                            val isTopSwitch = fromIdx >= 0 && toIdx >= 0
                            if (!animPrefs.allowEssentialMotion) {
                                EnterTransition.None
                            } else if (isTopSwitch && !animPrefs.reduceMotion && animPrefs.style == AnimationStyle.SLIDE) {
                                val dir = if (toIdx >= fromIdx) 1 else -1
                                slideInHorizontally(
                                    animationSpec = KhataMotion.navSlideSpring(animPrefs),
                                    initialOffsetX = { (it * 0.24f * dir).toInt() }
                                ) + fadeIn(KhataMotion.tweenSpec(animPrefs, 220))
                            } else {
                                KhataMotion.navEnterTransition(animPrefs, isDetail = !isTopSwitch)
                            }
                        },
                        exitTransition = {
                            val fromIdx = topLevelIndex(initialState.destination.route)
                            val toIdx = topLevelIndex(targetState.destination.route)
                            val isTopSwitch = fromIdx >= 0 && toIdx >= 0
                            if (!animPrefs.allowEssentialMotion) {
                                ExitTransition.None
                            } else if (isTopSwitch && !animPrefs.reduceMotion && animPrefs.style == AnimationStyle.SLIDE) {
                                val dir = if (toIdx >= fromIdx) -1 else 1
                                slideOutHorizontally(
                                    animationSpec = KhataMotion.navSlideSpring(animPrefs),
                                    targetOffsetX = { (it * 0.16f * dir).toInt() }
                                ) + fadeOut(KhataMotion.tweenSpec(animPrefs, 190, KhataMotion.StandardEasing))
                            } else {
                                KhataMotion.navExitTransition(animPrefs, isDetail = !isTopSwitch)
                            }
                        },
                        popEnterTransition = {
                            val fromIdx = topLevelIndex(initialState.destination.route)
                            val toIdx = topLevelIndex(targetState.destination.route)
                            val isTopSwitch = fromIdx >= 0 && toIdx >= 0
                            if (!animPrefs.allowEssentialMotion) {
                                EnterTransition.None
                            } else if (isTopSwitch && !animPrefs.reduceMotion && animPrefs.style == AnimationStyle.SLIDE) {
                                val dir = if (toIdx >= fromIdx) 1 else -1
                                slideInHorizontally(
                                    animationSpec = KhataMotion.navSlideSpring(animPrefs),
                                    initialOffsetX = { (it * 0.24f * dir).toInt() }
                                ) + fadeIn(KhataMotion.tweenSpec(animPrefs, 220))
                            } else {
                                KhataMotion.navPopEnterTransition(animPrefs, isDetail = !isTopSwitch)
                            }
                        },
                        popExitTransition = {
                            val fromIdx = topLevelIndex(initialState.destination.route)
                            val toIdx = topLevelIndex(targetState.destination.route)
                            val isTopSwitch = fromIdx >= 0 && toIdx >= 0
                            if (!animPrefs.allowEssentialMotion) {
                                ExitTransition.None
                            } else if (isTopSwitch && !animPrefs.reduceMotion && animPrefs.style == AnimationStyle.SLIDE) {
                                val dir = if (toIdx >= fromIdx) -1 else 1
                                slideOutHorizontally(
                                    animationSpec = KhataMotion.navSlideSpring(animPrefs),
                                    targetOffsetX = { (it * 0.16f * dir).toInt() }
                                ) + fadeOut(KhataMotion.tweenSpec(animPrefs, 190, KhataMotion.StandardEasing))
                            } else {
                                KhataMotion.navPopExitTransition(animPrefs, isDetail = !isTopSwitch)
                            }
                        }
                    ) {
                        composable(ROUTE_HOME) {
                            val dashboard by viewModel.dashboard.collectAsStateWithLifecycle()
                            val lowStockProducts by viewModel.lowStockProducts.collectAsStateWithLifecycle()
                            val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
                            DashboardScreen(
                                settings = settings,
                                summary = dashboard,
                                lowStockCount = lowStockProducts.size,
                                allTransactions = allTransactions,
                                onRefresh = { viewModel.refreshLocalBackups() },
                                onOpenParty = { partyId -> navController.navigate("party_detail/$partyId") },
                                onOpenTransaction = { txnId ->
                                    txnModalRequest = TransactionModalRequest(editingTransactionId = txnId)
                                },
                                onQuickAddCustomer = {
                                    quickAddPartyForTxn = false
                                    quickAddPartyType = PartyType.CUSTOMER
                                },
                                onQuickAddSupplier = {
                                    quickAddPartyForTxn = false
                                    quickAddPartyType = PartyType.SUPPLIER
                                },
                                onQuickGiveCredit = {
                                    txnModalRequest = TransactionModalRequest(preselectedType = TransactionType.YOU_GAVE)
                                },
                                onQuickReceivePayment = {
                                    txnModalRequest = TransactionModalRequest(preselectedType = TransactionType.YOU_GOT)
                                },
                                onOpenCashbook = { navController.navigate(ROUTE_CASHBOOK) },
                                onOpenBusinessCard = { navController.navigate(ROUTE_BUSINESS_CARD) },
                                onOpenReminders = { navController.navigate(ROUTE_REMINDERS) },
                                onOpenBilling = { navController.navigate(ROUTE_BILLING) },
                                onOpenInventory = { navController.navigate(ROUTE_INVENTORY) },
                                onOpenUpiQr = { openUpiQr() },
                                onOpenCustomersTab = { navigateTopLevel(ROUTE_CUSTOMERS) },
                                onOpenSuppliersTab = { navigateTopLevel(ROUTE_SUPPLIERS) },
                                onOpenTransactions = { navigateTopLevel(ROUTE_TRANSACTIONS) },
                                onOpenReports = { navController.navigate(ROUTE_REPORTS) }
                            )
                        }

                        composable(ROUTE_CUSTOMERS) {
                            val activeParties by viewModel.activeParties.collectAsStateWithLifecycle()
                            val archivedParties by viewModel.archivedParties.collectAsStateWithLifecycle()
                            CustomersScreen(
                                activeParties = activeParties,
                                archivedParties = archivedParties,
                                onOpenParty = { partyId -> navController.navigate("party_detail/$partyId") },
                                onSaveParty = { party, onSuccess, onError ->
                                    viewModel.saveParty(party, onSaved = { onSuccess() }, onError = onError)
                                },
                                fixedPartyType = PartyType.CUSTOMER,
                                onRefresh = { viewModel.refreshLocalBackups() }
                            )
                        }

                        composable(ROUTE_SUPPLIERS) {
                            val activeParties by viewModel.activeParties.collectAsStateWithLifecycle()
                            val archivedParties by viewModel.archivedParties.collectAsStateWithLifecycle()
                            CustomersScreen(
                                activeParties = activeParties,
                                archivedParties = archivedParties,
                                onOpenParty = { partyId -> navController.navigate("party_detail/$partyId") },
                                onSaveParty = { party, onSuccess, onError ->
                                    viewModel.saveParty(party, onSaved = { onSuccess() }, onError = onError)
                                },
                                fixedPartyType = PartyType.SUPPLIER,
                                onRefresh = { viewModel.refreshLocalBackups() }
                            )
                        }

                        composable(ROUTE_TRANSACTIONS) {
                            val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
                            val recentAuditLogs by viewModel.recentAuditLogs.collectAsStateWithLifecycle()
                            TransactionsScreen(
                                transactions = allTransactions,
                                auditLogs = recentAuditLogs,
                                onOpenTransaction = { txnId ->
                                    txnModalRequest = TransactionModalRequest(editingTransactionId = txnId)
                                },
                                onAddTransaction = {
                                    txnModalRequest = TransactionModalRequest()
                                },
                                onRefresh = { viewModel.refreshLocalBackups() },
                                onBack = null
                            )
                        }

                        composable(ROUTE_REPORTS) {
                            val allTransactions by viewModel.allTransactions.collectAsStateWithLifecycle()
                            val activeParties by viewModel.activeParties.collectAsStateWithLifecycle()
                            ReportsScreen(
                                viewModel = viewModel,
                                allTransactions = allTransactions,
                                activeParties = activeParties,
                                onOpenParty = { partyId -> navController.navigate("party_detail/$partyId") },
                                onOpenBilling = { navController.navigate(ROUTE_BILLING) },
                                onOpenInventory = { navController.navigate(ROUTE_INVENTORY) },
                                onOpenUpiQr = { openUpiQr() },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_SETTINGS) {
                            val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
                            SettingsScreen(
                                settings = settings,
                                onUpdateBusinessProfile = viewModel::updateBusinessProfile,
                                onUpdateLanguage = viewModel::updateLanguage,
                                onUpdateThemeMode = viewModel::updateThemeMode,
                                onSetAnimationsEnabled = viewModel::setAnimationsEnabled,
                                onUpdateAnimationStyle = viewModel::updateAnimationStyle,
                                onUpdateAnimationSpeed = viewModel::updateAnimationSpeed,
                                onSetReduceMotionEnabled = viewModel::setReduceMotionEnabled,
                                onSetPin = viewModel::setPin,
                                onDisablePin = viewModel::disablePin,
                                onSetBiometricEnabled = viewModel::setBiometricEnabled,
                                onSetAutoSmsOnPaymentEnabled = viewModel::setAutoSmsOnPaymentEnabled,
                                onSetAutoWhatsAppOnPaymentEnabled = viewModel::setAutoWhatsAppOnPaymentEnabled,
                                onOpenReports = { navController.navigate(ROUTE_REPORTS) },
                                onOpenCashbook = { navController.navigate(ROUTE_CASHBOOK) },
                                onOpenAdvancedSettings = { navController.navigate(ROUTE_ADVANCED_SETTINGS) },
                                isUpdateAvailable = updateState.isUpdateAvailable,
                                installedVersionName = updateState.installedVersionName.ifBlank { BuildConfig.VERSION_NAME },
                                onOpenAppUpdates = { navController.navigate(ROUTE_APP_UPDATE) },
                                onEmitMessage = viewModel::emitMessage,
                                onRefresh = { viewModel.refreshLocalBackups() }
                            )
                        }

                        composable(ROUTE_APP_UPDATE) {
                            val updateState by viewModel.updateUiState.collectAsStateWithLifecycle()
                            AppUpdateScreen(
                                state = updateState,
                                onCheckForUpdates = viewModel::checkForUpdatesManual,
                                onStartDownload = viewModel::startUpdateDownload,
                                onCancelDownload = viewModel::cancelUpdateDownload,
                                onCreateInstallIntent = viewModel::createUpdateInstallIntent,
                                canRequestPackageInstalls = viewModel::canRequestPackageInstalls,
                                onCreateUnknownSourcesIntent = viewModel::createUnknownSourcesSettingsIntent,
                                onEmitMessage = viewModel::emitMessage,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_ADVANCED_SETTINGS) {
                            val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
                            AdvancedSettingsScreen(
                                settings = settings,
                                localBackups = localBackups,
                                onSetAutoBackupEnabled = viewModel::setAutoBackupEnabled,
                                onUpdateTemplates = viewModel::updateMessageTemplates,
                                onCreateLocalBackup = viewModel::createLocalBackup,
                                onExportBackupToUri = viewModel::exportBackupToUri,
                                onVerifyBackupText = viewModel::verifyBackupText,
                                onRestoreBackupPayload = viewModel::restoreBackupPayload,
                                onExportCsv = { onReady -> viewModel.exportCsv(onFileReady = onReady) },
                                onOpenImportWizard = { navController.navigate(ROUTE_IMPORT_WIZARD) },
                                onOpenBilling = { navController.navigate(ROUTE_BILLING) },
                                onOpenInventory = { navController.navigate(ROUTE_INVENTORY) },
                                onOpenReminders = { navController.navigate(ROUTE_REMINDERS) },
                                onOpenBusinessCard = { navController.navigate(ROUTE_BUSINESS_CARD) },
                                onOpenUpiQr = { openUpiQr() },
                                onEmitMessage = viewModel::emitMessage,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_PARTY_DETAIL,
                            arguments = listOf(navArgument("partyId") { type = NavType.LongType })
                        ) { entry ->
                            val partyId = entry.arguments?.getLong("partyId") ?: return@composable
                            PartyDetailScreen(
                                partyId = partyId,
                                viewModel = viewModel,
                                settings = settings,
                                onBack = { navController.popBackStack() },
                                onAddTransaction = { pId, type ->
                                    txnModalRequest = TransactionModalRequest(
                                        preselectedPartyId = pId,
                                        preselectedType = type
                                    )
                                },
                                onOpenTransaction = { txnId ->
                                    txnModalRequest = TransactionModalRequest(editingTransactionId = txnId)
                                },
                                onOpenUpiCollect = { pId, amount ->
                                    openUpiQr(partyId = pId, amountPaise = amount)
                                }
                            )
                        }

                        composable(ROUTE_IMPORT_WIZARD) {
                            val importState by viewModel.importState.collectAsStateWithLifecycle()
                            ImportWizardScreen(
                                state = importState,
                                onInspectUris = viewModel::inspectBackupUris,
                                onRemoveFile = viewModel::removeSelectedImportFile,
                                onUpdateDuplicatePolicy = viewModel::updateImportDuplicatePolicy,
                                onConfirmImport = viewModel::confirmAndExecuteImport,
                                onReset = viewModel::resetImportWizard,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_REMINDERS) {
                            val activeParties by viewModel.activeParties.collectAsStateWithLifecycle()
                            val commLogs by viewModel.communicationLogs.collectAsStateWithLifecycle()
                            RemindersScreen(
                                parties = activeParties,
                                logs = commLogs,
                                settings = settings,
                                onRecordCommunication = viewModel::recordCommunication,
                                onEmitMessage = viewModel::emitMessage,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_BILLING) {
                            val allInvoices by viewModel.allInvoices.collectAsStateWithLifecycle()
                            val activeParties by viewModel.activeParties.collectAsStateWithLifecycle()
                            val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
                            BillingScreen(
                                viewModel = viewModel,
                                invoices = allInvoices,
                                activeParties = activeParties,
                                products = allProducts,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_INVENTORY) {
                            val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
                            val stockMovements by viewModel.recentStockMovements.collectAsStateWithLifecycle()
                            InventoryScreen(
                                viewModel = viewModel,
                                products = allProducts,
                                movements = stockMovements,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_CASHBOOK) {
                            CashbookScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_BUSINESS_CARD) {
                            BusinessCardScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = ROUTE_UPI_QR,
                            arguments = listOf(
                                navArgument("partyId") {
                                    type = NavType.LongType
                                    defaultValue = -1L
                                },
                                navArgument("amountPaise") {
                                    type = NavType.LongType
                                    defaultValue = 0L
                                }
                            )
                        ) { entry ->
                            val activeParties by viewModel.activeParties.collectAsStateWithLifecycle()
                            val pId = entry.arguments?.getLong("partyId")?.takeIf { it > 0L }
                            val amount = entry.arguments?.getLong("amountPaise") ?: 0L
                            UpiQrScreen(
                                viewModel = viewModel,
                                settings = settings,
                                activeParties = activeParties,
                                initialPartyId = pId,
                                initialAmountPaise = amount,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }

            if (!useRail && isTopLevel) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .graphicsLayer {
                            val p = bottomBarHideProgress.value
                            translationY = size.height * p
                            alpha = (1f - p * 0.4f).coerceIn(0f, 1f)
                        }
                        .background(khataColors.effectiveGlassBarSurface)
                        .drawWithCache {
                            val rimBrush = Brush.horizontalGradient(
                                colors = listOf(
                                    khataColors.glassBorderBottom.copy(alpha = 0.3f),
                                    khataColors.glassHighlightTop.copy(alpha = if (khataColors.isDark) 0.40f else 0.90f),
                                    khataColors.glassBorderBottom.copy(alpha = 0.3f)
                                )
                            )
                            val strokePx = 1.dp.toPx()
                            val end = Offset(size.width, 0.5f)
                            onDrawBehind {
                                drawLine(
                                    brush = rimBrush,
                                    start = Offset(0f, 0.5f),
                                    end = end,
                                    strokeWidth = strokePx
                                )
                            }
                        }
                ) {
                    NavigationBar(
                        containerColor = Color.Transparent,
                        tonalElevation = 0.dp
                    ) {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            val tabInteraction = remember { MutableInteractionSource() }
                            val iconScaleState = animateFloatAsState(
                                targetValue = if (selected && animPrefs.allowDecorativeMotion) 1.13f else 1f,
                                animationSpec = KhataMotion.tabBounceSpring(animPrefs),
                                label = "navIconScale_${dest.route}"
                            )
                            val iconOffsetYState = animateFloatAsState(
                                targetValue = if (selected && animPrefs.allowDecorativeMotion) -3f else 0f,
                                animationSpec = KhataMotion.tabBounceSpring(animPrefs),
                                label = "navIconOffset_${dest.route}"
                            )
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(dest.route) },
                                interactionSource = tabInteraction,
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                        modifier = Modifier.graphicsLayer {
                                            val s = iconScaleState.value
                                            scaleX = s
                                            scaleY = s
                                            translationY = iconOffsetYState.value
                                        }
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .pressScale(tabInteraction, pressedScale = 0.90f)
                                    .testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
            }
        }
    }
    }

    // Global Add / Edit Transaction Modal (collects activeParties only while open)
    txnModalRequest?.let { req ->
        val modalParties by viewModel.activeParties.collectAsStateWithLifecycle()
        TransactionEditorDialog(
            viewModel = viewModel,
            activeParties = modalParties,
            editingTransactionId = req.editingTransactionId,
            preselectedPartyId = req.preselectedPartyId,
            preselectedType = req.preselectedType,
            onDismiss = { txnModalRequest = null },
            onRequestCreateParty = {
                quickAddPartyForTxn = true
                quickAddPartyType = if (currentRoute == ROUTE_SUPPLIERS) PartyType.SUPPLIER else PartyType.CUSTOMER
            }
        )
    }

    // Quick-create Party Dialog triggered from Home Quick Actions or Transaction Editor
    quickAddPartyType?.let { targetType ->
        PartyEditorDialog(
            initialParty = null,
            defaultType = targetType,
            onDismiss = {
                quickAddPartyType = null
                quickAddPartyForTxn = false
            },
            onSave = { party, onResult ->
                viewModel.saveParty(
                    party = party,
                    onSaved = { newPartyId ->
                        onResult(null)
                        val shouldAttachToTxn = quickAddPartyForTxn
                        quickAddPartyType = null
                        quickAddPartyForTxn = false
                        if (shouldAttachToTxn) {
                            txnModalRequest = (txnModalRequest ?: TransactionModalRequest()).copy(preselectedPartyId = newPartyId)
                        }
                    },
                    onError = { err -> onResult(err) }
                )
            }
        )
    }
}
