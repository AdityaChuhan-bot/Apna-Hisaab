package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.BuildConfig
import com.example.util.AttachmentStorage
import java.io.File
import com.example.data.local.AnimationSpeed
import com.example.data.local.AnimationStyle
import com.example.data.local.AppSettings
import com.example.data.local.ThemeMode
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroGlassCard
import com.example.ui.components.KhataPullToRefreshBox
import com.example.ui.components.LocalBottomBarScrollConnection
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.components.glass.GlassDialog
import com.example.ui.components.glass.GlassSwitch
import com.example.ui.components.glass.GlassTabBar
import com.example.ui.components.glass.GlassTabItem
import com.example.ui.i18n.AppLanguage
import com.example.util.BiometricAuthHelper
import com.example.util.BiometricAuthHelper.findFragmentActivity
import com.example.util.BiometricAuthOutcome
import com.example.util.BiometricAvailability
import com.example.ui.i18n.LocalKhataStrings
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.staggeredReveal
import com.example.util.CommunicationUtils
import com.example.util.ValidationUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onUpdateBusinessProfile: (String, String, String, String, String, String) -> Unit,
    onUpdateLanguage: (AppLanguage) -> Unit,
    onUpdateThemeMode: (ThemeMode) -> Unit,
    onSetAnimationsEnabled: (Boolean) -> Unit = {},
    onUpdateAnimationStyle: (AnimationStyle) -> Unit = {},
    onUpdateAnimationSpeed: (AnimationSpeed) -> Unit = {},
    onSetReduceMotionEnabled: (Boolean) -> Unit = {},
    onSetPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onSetBiometricEnabled: (Boolean) -> Unit,
    onLockApp: () -> Unit = {},
    onSetAutoSmsOnPaymentEnabled: (Boolean) -> Unit,
    onSetAutoWhatsAppOnPaymentEnabled: (Boolean) -> Unit = {},
    onOpenReports: () -> Unit = {},
    onOpenCashbook: () -> Unit = {},
    onOpenDayBook: () -> Unit = {},
    onOpenBusinessBooks: () -> Unit = {},
    onOpenRecurringEntries: () -> Unit = {},
    onOpenRecycleBin: () -> Unit = {},
    onUpdateInvoiceBranding: (bankDetails: String, terms: String, prefix: String, resetByFinancialYear: Boolean) -> Unit = { _, _, _, _ -> },
    onSetBusinessLogoPath: (String) -> Unit = {},
    onSetSignatureImagePath: (String) -> Unit = {},
    recycleBinCount: Int = 0,
    recurringDueCount: Int = 0,
    businessBooksCount: Int = 1,
    onSetAutoLockTimeoutSeconds: (Int) -> Unit = {},
    onSetHideInRecentsEnabled: (Boolean) -> Unit = {},
    onSetThermalPrinterWidthMm: (Int) -> Unit = {},
    onOpenAdvancedSettings: () -> Unit = {},
    isUpdateAvailable: Boolean = false,
    installedVersionName: String = BuildConfig.VERSION_NAME,
    onOpenAppUpdates: () -> Unit = {},
    onEmitMessage: (String) -> Unit,
    onRefresh: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = LocalKhataStrings.current
    val khataColors = LocalKhataColors.current
    val haptic = LocalHapticFeedback.current
    val bottomBarScrollConnection = LocalBottomBarScrollConnection.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showBrandingDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showDisablePinConfirm by remember { mutableStateOf(false) }
    var activeBiometricPrompt by remember { mutableStateOf<BiometricPrompt?>(null) }

    var biometricAvailability by remember(context) {
        mutableStateOf(BiometricAuthHelper.checkAvailability(context))
    }
    val biometricAvailable = biometricAvailability == BiometricAvailability.AVAILABLE

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                biometricAvailability = BiometricAuthHelper.checkAvailability(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activeBiometricPrompt?.cancelAuthentication()
            activeBiometricPrompt = null
        }
    }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetAutoSmsOnPaymentEnabled(true)
            onEmitMessage("Direct SMS permission granted")
        } else {
            onEmitMessage("Allow SMS permission to send receipts directly without opening Messages")
        }
    }

    KhataPullToRefreshBox(
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .nestedScroll(bottomBarScrollConnection)
                .testTag("more_screen"),
                    contentPadding = PaddingValues(
                start = KhataTokens.ScreenHorizontalPadding,
                end = KhataTokens.ScreenHorizontalPadding,
                top = KhataTokens.SpacingLg,
                bottom = 112.dp
            ),
            verticalArrangement = Arrangement.spacedBy(KhataTokens.CompactCardPadding)
        ) {
            // Business Profile Hero Banner
            item {
                HeroGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(0)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Outlined.VerifiedUser,
                            contentDescription = "Verified business profile",
                            tint = khataColors.onHero,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(KhataTokens.SpacingMd))
                        Column {
                            Text(
                                settings.businessName.ifBlank { strings.appName },
                                style = MaterialTheme.typography.titleLarge,
                                color = khataColors.onHero
                            )
                            Text(
                                strings.zeroAdsBanner,
                                style = MaterialTheme.typography.bodySmall,
                                color = khataColors.onHeroMuted
                            )
                        }
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingMd))
                    GlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showProfileDialog = true
                        },
                        variant = GlassButtonVariant.OUTLINE,
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = khataColors.onHero,
                        borderColor = khataColors.heroBorder,
                        leadingIcon = Icons.Outlined.Business,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_edit_business_button")
                    ) {
                        Text("Edit Business Profile & UPI ID")
                    }
                    Spacer(Modifier.height(KhataTokens.SpacingSm))
                    GlassButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showBrandingDialog = true
                        },
                        variant = GlassButtonVariant.OUTLINE,
                        containerColor = Color.White.copy(alpha = 0.10f),
                        contentColor = khataColors.onHero,
                        borderColor = khataColors.heroBorder,
                        leadingIcon = Icons.Outlined.Receipt,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_invoice_branding_button")
                    ) {
                        Text(strings.invoiceBranding)
                    }
                }
            }

            // Essential Everyday Tools (Clean 2-card row)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(1),
                    verticalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
                ) {
                    SectionHeader(title = "Essential Tools")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
                    ) {
                        HubToolCard(
                            icon = Icons.Outlined.Assessment,
                            title = strings.navReports,
                            subtitle = "PDF & summaries",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenReports()
                            },
                            modifier = Modifier.weight(1f).testTag("settings_reports_card")
                        )
                        HubToolCard(
                            icon = Icons.Outlined.AccountBalanceWallet,
                            title = "Cashbook",
                            subtitle = "Daily cash in/out",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenCashbook()
                            },
                            modifier = Modifier.weight(1f).testTag("settings_cashbook_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
                    ) {
                        HubToolCard(
                            icon = Icons.Outlined.Repeat,
                            title = "Recurring",
                            subtitle = if (recurringDueCount > 0) "$recurringDueCount due now" else "Rent & salary",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenRecurringEntries()
                            },
                            modifier = Modifier.weight(1f).testTag("settings_recurring_card")
                        )
                        HubToolCard(
                            icon = Icons.Outlined.DeleteOutline,
                            title = "Recycle Bin",
                            subtitle = if (recycleBinCount > 0) "$recycleBinCount deleted" else "Restore items",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenRecycleBin()
                            },
                            modifier = Modifier.weight(1f).testTag("settings_recycle_bin_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.ItemSpacing)
                    ) {
                        HubToolCard(
                            icon = Icons.Outlined.Storefront,
                            title = strings.businessBooks,
                            subtitle = if (businessBooksCount > 1) "$businessBooksCount books" else "Switch shop",
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenBusinessBooks()
                            },
                            modifier = Modifier.weight(1f).testTag("settings_business_books_card")
                        )
                        HubToolCard(
                            icon = Icons.Outlined.DateRange,
                            title = strings.dayBook,
                            subtitle = strings.profitAndLoss,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenDayBook()
                            },
                            modifier = Modifier.weight(1f).testTag("settings_day_book_card")
                        )
                    }
                }
            }

            // Dedicated Messaging & Auto-Receipts Settings
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(2),
                    verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                ) {
                    SectionHeader(title = "SMS & WhatsApp Receipts")
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Outlined.Sms,
                                    contentDescription = "Auto direct SMS",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(KhataTokens.IconMd)
                                )
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Column {
                                    Text("Auto Direct SMS on Payment", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Sends receipt SMS directly when you save a payment entry or settlement",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(KhataTokens.ItemSpacing))
                            GlassSwitch(
                                checked = settings.autoSmsOnPaymentEnabled,
                                onCheckedChange = { enabled ->
                                    if (enabled && !CommunicationUtils.hasSendSmsPermission(context)) {
                                        smsPermissionLauncher.launch(Manifest.permission.SEND_SMS)
                                    } else {
                                        onSetAutoSmsOnPaymentEnabled(enabled)
                                    }
                                },
                                modifier = Modifier.testTag("settings_auto_sms_switch")
                            )
                        }
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(
                                    Icons.Outlined.Share,
                                    contentDescription = "Auto WhatsApp receipt",
                                    tint = khataColors.receivable,
                                    modifier = Modifier.size(KhataTokens.IconMd)
                                )
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Column {
                                    Text("Auto WhatsApp on Payment", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Opens WhatsApp straight to the party's chat pre-filled with the receipt",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(KhataTokens.ItemSpacing))
                            GlassSwitch(
                                checked = settings.autoWhatsAppOnPaymentEnabled,
                                onCheckedChange = onSetAutoWhatsAppOnPaymentEnabled,
                                modifier = Modifier.testTag("settings_auto_whatsapp_switch")
                            )
                        }
                    }
                }
            }

            // Appearance & Language
            item {
                Column(modifier = Modifier.staggeredReveal(3)) {
                    SectionHeader(title = "Language & Appearance")
                    Spacer(Modifier.height(KhataTokens.SpacingSm))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Language, contentDescription = "App language", tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(KhataTokens.SpacingSm))
                            Text("App Language", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(KhataTokens.SpacingSm))
                        Row(horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onUpdateLanguage(lang)
                                    },
                                    label = { Text(lang.nativeLabel) },
                                    modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                                )
                            }
                        }
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Palette, contentDescription = "Theme mode", tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(KhataTokens.SpacingSm))
                            Text("Theme Mode", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(KhataTokens.SpacingSm))
                        val themeTabs = remember {
                            ThemeMode.entries.map { mode ->
                                val label = when (mode) {
                                    ThemeMode.SYSTEM -> "Follow System"
                                    ThemeMode.LIGHT -> "Light"
                                    ThemeMode.DARK -> "Dark"
                                }
                                GlassTabItem(
                                    label = label,
                                    testTag = "theme_chip_${mode.name.lowercase()}"
                                )
                            }
                        }
                        GlassTabBar(
                            tabs = themeTabs,
                            selectedIndex = ThemeMode.entries.indexOf(settings.themeMode).coerceAtLeast(0),
                            onSelect = { idx ->
                                onUpdateThemeMode(ThemeMode.entries[idx])
                            }
                        )
                    }
                }
            }

            // Appearance -> Animations
            item {
                val controlsEnabled = settings.animationsEnabled
                Column(modifier = Modifier.staggeredReveal(4)) {
                    SectionHeader(title = "Appearance • Animations")
                    Spacer(Modifier.height(KhataTokens.SpacingSm))
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_animations_card")
                    ) {
                        // 1. Master Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Animation,
                                    contentDescription = "Animations master toggle",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(KhataTokens.IconMd)
                                )
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Column {
                                    Text("Animations", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (controlsEnabled) {
                                            "Liquid motion enabled across transitions and cards"
                                        } else {
                                            "All transitions and motion effects disabled app-wide"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(KhataTokens.ItemSpacing))
                            GlassSwitch(
                                checked = settings.animationsEnabled,
                                onCheckedChange = onSetAnimationsEnabled,
                                modifier = Modifier.testTag("settings_animations_master_switch")
                            )
                        }

                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))

                        // 2. Animation Style
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (controlsEnabled && !settings.reduceMotionEnabled) 1f else 0.52f)
                        ) {
                            Text("Transition Style", style = MaterialTheme.typography.titleSmall)
                            Text(
                                if (settings.reduceMotionEnabled && controlsEnabled) {
                                    "Overridden to gentle Fade while Reduce Motion is active"
                                } else {
                                    settings.animationStyle.subtitle
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(KhataTokens.SpacingSm))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
                                verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs)
                            ) {
                                AnimationStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = settings.animationStyle == style,
                                        enabled = controlsEnabled && !settings.reduceMotionEnabled,
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onUpdateAnimationStyle(style)
                                        },
                                        label = { Text(style.label) },
                                        modifier = Modifier.testTag("anim_style_${style.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))

                        // 3. Animation Speed
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (controlsEnabled) 1f else 0.52f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Speed,
                                    contentDescription = "Animation speed",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(KhataTokens.IconMd)
                                )
                                Spacer(Modifier.width(KhataTokens.SpacingSm))
                                Text("Animation Speed", style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(Modifier.height(KhataTokens.SpacingSm))
                            val speedTabs = remember {
                                AnimationSpeed.entries.map { speed ->
                                    GlassTabItem(
                                        label = speed.label,
                                        testTag = "anim_speed_${speed.name.lowercase()}"
                                    )
                                }
                            }
                            GlassTabBar(
                                tabs = speedTabs,
                                selectedIndex = AnimationSpeed.entries.indexOf(settings.animationSpeed).coerceAtLeast(0),
                                onSelect = { idx ->
                                    onUpdateAnimationSpeed(AnimationSpeed.entries[idx])
                                },
                                enabled = controlsEnabled
                            )
                        }

                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))

                        // 4. Reduce Motion Mode
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .alpha(if (controlsEnabled) 1f else 0.52f),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Reduce Motion", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Keeps essential tap & state feedback; turns off scroll reveals, count-ups, shimmer, and parallax",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(KhataTokens.ItemSpacing))
                            GlassSwitch(
                                checked = settings.reduceMotionEnabled,
                                enabled = controlsEnabled,
                                onCheckedChange = onSetReduceMotionEnabled,
                                modifier = Modifier.testTag("settings_reduce_motion_switch")
                            )
                        }
                    }
                }
            }

            // Security & Privacy
            item {
                Column(modifier = Modifier.staggeredReveal(5)) {
                    SectionHeader(title = "App Security")
                    Spacer(Modifier.height(KhataTokens.SpacingSm))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Outlined.Lock, contentDescription = "App lock PIN", tint = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Column {
                                    Text("App Lock PIN", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        if (settings.isPinEnabled) "Protected with salted PIN"
                                        else "Optional 4–6 digit PIN to lock ledger",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs + KhataTokens.SpacingXxs),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (settings.isPinEnabled) {
                                    TextButton(
                                        onClick = { showDisablePinConfirm = true },
                                        modifier = Modifier.testTag("settings_disable_pin_button")
                                    ) {
                                        Text("Disable")
                                    }
                                }
                                GlassButton(
                                    onClick = { showPinDialog = true },
                                    variant = GlassButtonVariant.OUTLINE,
                                    contentPadding = PaddingValues(horizontal = KhataTokens.SpacingLg, vertical = KhataTokens.SpacingSm),
                                    modifier = Modifier.testTag("settings_set_pin_button")
                                ) {
                                    Text(if (settings.isPinEnabled) "Change" else "Enable")
                                }
                            }
                        }

                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = KhataTokens.SpacingSm)
                            ) {
                                Icon(
                                    Icons.Outlined.Fingerprint,
                                    contentDescription = "Biometric unlock",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Column {
                                    Text("Biometric Unlock", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        BiometricAuthHelper.availabilityDescription(biometricAvailability),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (biometricAvailability == BiometricAvailability.NONE_ENROLLED && !settings.biometricEnabled) {
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(BiometricAuthHelper.createEnrollIntent())
                                        }.onFailure {
                                            onEmitMessage("Open device Security settings to enroll fingerprint or face")
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_enroll_biometric_button")
                                ) {
                                    Text("Enroll")
                                }
                            } else {
                                GlassSwitch(
                                    checked = settings.biometricEnabled,
                                    enabled = biometricAvailable || settings.biometricEnabled,
                                    onCheckedChange = { targetEnabled ->
                                        val activity = context.findFragmentActivity()
                                        if (activity == null) {
                                            onSetBiometricEnabled(targetEnabled)
                                        } else if (targetEnabled && biometricAvailable) {
                                            activeBiometricPrompt?.cancelAuthentication()
                                            activeBiometricPrompt = BiometricAuthHelper.authenticate(
                                                activity = activity,
                                                title = "Enable Biometric Unlock",
                                                subtitle = "Confirm your fingerprint or face to lock Apna Hisaab",
                                                negativeButtonText = "Cancel",
                                                allowDeviceCredential = false
                                            ) { outcome ->
                                                activeBiometricPrompt = null
                                                when (outcome) {
                                                    is BiometricAuthOutcome.Succeeded -> {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onSetBiometricEnabled(true)
                                                    }
                                                    is BiometricAuthOutcome.FailedAttempt ->
                                                        onEmitMessage("Biometric not recognized. Try again.")
                                                    is BiometricAuthOutcome.Canceled -> Unit
                                                    is BiometricAuthOutcome.Lockout ->
                                                        onEmitMessage(outcome.message)
                                                    is BiometricAuthOutcome.Error ->
                                                        onEmitMessage(outcome.message)
                                                }
                                            }
                                        } else if (!targetEnabled && biometricAvailable) {
                                            activeBiometricPrompt?.cancelAuthentication()
                                            activeBiometricPrompt = BiometricAuthHelper.authenticate(
                                                activity = activity,
                                                title = "Disable Biometric Unlock",
                                                subtitle = "Confirm your identity to turn off biometric lock",
                                                negativeButtonText = "Cancel",
                                                allowDeviceCredential = false
                                            ) { outcome ->
                                                activeBiometricPrompt = null
                                                when (outcome) {
                                                    is BiometricAuthOutcome.Succeeded -> {
                                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        onSetBiometricEnabled(false)
                                                    }
                                                    is BiometricAuthOutcome.FailedAttempt ->
                                                        onEmitMessage("Biometric not recognized. Lock remains enabled.")
                                                    is BiometricAuthOutcome.Canceled -> Unit
                                                    is BiometricAuthOutcome.Lockout ->
                                                        onEmitMessage(outcome.message)
                                                    is BiometricAuthOutcome.Error ->
                                                        onEmitMessage(outcome.message)
                                                }
                                            }
                                        } else if (!targetEnabled) {
                                            // Biometrics removed on device; allow turning off so user isn't trapped.
                                            onSetBiometricEnabled(false)
                                        }
                                    },
                                    modifier = Modifier.testTag("settings_biometric_switch")
                                )
                            }
                        }

                        if (settings.isAppLockEnabled) {
                            Spacer(Modifier.height(KhataTokens.SpacingMd))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Spacer(Modifier.height(KhataTokens.SpacingSm))
                            Text("Auto-Lock Timeout", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(KhataTokens.SpacingXs))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm),
                                verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingXs)
                            ) {
                                listOf(
                                    0 to "Immediate",
                                    60 to "1 min",
                                    300 to "5 min",
                                    900 to "15 min"
                                ).forEach { (secs, label) ->
                                    FilterChip(
                                        selected = settings.autoLockTimeoutSeconds == secs,
                                        onClick = { onSetAutoLockTimeoutSeconds(secs) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("autolock_chip_$secs")
                                    )
                                }
                            }
                            Spacer(Modifier.height(KhataTokens.SpacingSm))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "App locks automatically after timeout",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onLockApp()
                                    },
                                    modifier = Modifier.testTag("settings_lock_now_button")
                                ) {
                                    Text("Lock Now")
                                }
                            }
                        }

                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f).padding(end = KhataTokens.SpacingSm)
                            ) {
                                Icon(
                                    Icons.Outlined.VisibilityOff,
                                    contentDescription = "Hide app preview in recents",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Column {
                                    Text("Hide Preview in Recents", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Blocks screenshots & obscures balances in the app switcher",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            GlassSwitch(
                                checked = settings.hideInRecentsEnabled,
                                onCheckedChange = onSetHideInRecentsEnabled,
                                modifier = Modifier.testTag("settings_hide_recents_switch")
                            )
                        }

                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Spacer(Modifier.height(KhataTokens.SpacingMd))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Outlined.Print,
                                    contentDescription = "Thermal printer width",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(KhataTokens.ItemSpacing))
                                Text("Thermal Receipt", style = MaterialTheme.typography.titleSmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)) {
                                listOf(58, 80).forEach { width ->
                                    FilterChip(
                                        selected = settings.thermalPrinterWidthMm == width,
                                        onClick = { onSetThermalPrinterWidthMm(width) },
                                        label = { Text("${width}mm") },
                                        modifier = Modifier.testTag("thermal_width_$width")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Advanced Settings Sub-Folder
            item {
                GlassCard(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenAdvancedSettings()
                    },
                    cornerRadius = KhataTokens.CardRadius,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(5)
                        .testTag("settings_advanced_folder_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Advanced Settings",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(KhataTokens.IconMd)
                            )
                        }
                        Spacer(Modifier.width(KhataTokens.SpacingMd))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Advanced Settings",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Invoices, Inventory, Reminders, UPI QR, Business Card, Import, Backup & Templates",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open Advanced Settings",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // App Updates (GitHub Releases — Notification-only / Manual Download)
            item {
                GlassCard(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenAppUpdates()
                    },
                    cornerRadius = KhataTokens.CardRadius,
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(6)
                        .testTag("settings_updates_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                                .background(
                                    if (isUpdateAvailable) khataColors.receivableContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SystemUpdate,
                                contentDescription = "App Updates",
                                tint = if (isUpdateAvailable) khataColors.receivable
                                else MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(KhataTokens.IconMd)
                            )
                        }
                        Spacer(Modifier.width(KhataTokens.SpacingMd))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                            ) {
                                Text(
                                    text = "App Updates",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                if (isUpdateAvailable) {
                                    StatusPill(
                                        text = "New",
                                        color = khataColors.receivable,
                                        containerColor = khataColors.receivableContainer
                                    )
                                }
                            }
                            Text(
                                text = if (isUpdateAvailable) {
                                    "Update ready to review & download • Installed v$installedVersionName"
                                } else {
                                    "Check GitHub Releases • Installed v$installedVersionName"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open App Updates",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Business Profile Dialog
    if (showProfileDialog) {
        var bName by remember { mutableStateOf(settings.businessName) }
        var oName by remember { mutableStateOf(settings.ownerName) }
        var phone by remember { mutableStateOf(settings.businessPhone) }
        var address by remember { mutableStateOf(settings.businessAddress) }
        var gstin by remember { mutableStateOf(settings.businessGstin) }
        var upi by remember { mutableStateOf(settings.merchantUpiId) }
        var profileError by remember { mutableStateOf<String?>(null) }

        GlassDialog(
            onDismissRequest = { showProfileDialog = false },
            title = { Text("Business Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)) {
                    OutlinedTextField(
                        value = bName,
                        onValueChange = { bName = it; profileError = null },
                        label = { Text("Business Name *") },
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    OutlinedTextField(
                        value = oName,
                        onValueChange = { oName = it },
                        label = { Text("Owner Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it; profileError = null },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Business Address") },
                        maxLines = 2,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    OutlinedTextField(
                        value = gstin,
                        onValueChange = { gstin = it.uppercase(); profileError = null },
                        label = { Text("GSTIN (Optional)") },
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    OutlinedTextField(
                        value = upi,
                        onValueChange = { upi = it.trim(); profileError = null },
                        label = { Text("Merchant UPI ID (e.g., shop@upi)") },
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    if (profileError != null) {
                        Text(
                            text = profileError!!,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                GlassButton(
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        val trimmedName = bName.trim()
                        if (trimmedName.isBlank()) {
                            profileError = "Business name cannot be empty."
                            return@GlassButton
                        }
                        ValidationUtils.validateOptionalPhone(phone)?.let { profileError = it; return@GlassButton }
                        ValidationUtils.validateOptionalGstin(gstin)?.let { profileError = it; return@GlassButton }
                        ValidationUtils.validateOptionalUpiId(upi)?.let { profileError = it; return@GlassButton }
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUpdateBusinessProfile(trimmedName, oName.trim(), phone.trim(), address.trim(), gstin.trim().uppercase(), upi.trim())
                        showProfileDialog = false
                    }
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    if (showDisablePinConfirm) {
        GlassDialog(
            onDismissRequest = { showDisablePinConfirm = false },
            title = { Text("Disable App Lock PIN?") },
            text = {
                Text(
                    if (settings.biometricEnabled) {
                        "Your PIN will be removed. Biometric unlock (fingerprint or face) will stay active to protect your ledger."
                    } else {
                        "Anyone with access to this phone will be able to open Apna Hisaab without entering a PIN."
                    }
                )
            },
            confirmButton = {
                GlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showDisablePinConfirm = false
                        onDisablePin()
                    },
                    variant = GlassButtonVariant.DANGER
                ) { Text("Disable PIN") }
            },
            dismissButton = {
                TextButton(onClick = { showDisablePinConfirm = false }) { Text(strings.cancel) }
            }
        )
    }

    // Set PIN Dialog
    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        GlassDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (settings.isPinEnabled) "Change App PIN" else "Enable App Lock PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)) {
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it },
                        label = { Text("Enter 4–6 digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius)
                    )
                    if (error != null) {
                        Text(error!!, color = khataColors.payable, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                GlassButton(
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        when {
                            pin.length < 4 -> error = "PIN must be at least 4 digits"
                            pin != confirmPin -> error = "PINs do not match"
                            else -> {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onSetPin(pin)
                                showPinDialog = false
                            }
                        }
                    }
                ) {
                    Text("Save PIN")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Invoice Branding & Numbering Dialog (Logo, Signature, Bank Details, Terms, Prefix, FY Reset)
    if (showBrandingDialog) {
        var prefix by remember { mutableStateOf(settings.invoicePrefix.ifBlank { "INV" }) }
        var resetFy by remember { mutableStateOf(settings.invoiceResetByFinancialYear) }
        var bankDetails by remember { mutableStateOf(settings.invoiceBankDetails) }
        var terms by remember { mutableStateOf(settings.invoiceTerms) }

        val logoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                AttachmentStorage.copyUriToInternalStorage(context, uri, "logo")?.let { path ->
                    onSetBusinessLogoPath(path)
                } ?: onEmitMessage("Could not save selected logo")
            }
        }
        val signaturePicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            if (uri != null) {
                AttachmentStorage.copyUriToInternalStorage(context, uri, "signature")?.let { path ->
                    onSetSignatureImagePath(path)
                } ?: onEmitMessage("Could not save selected signature")
            }
        }

        GlassDialog(
            onDismissRequest = { showBrandingDialog = false },
            title = { Text(strings.invoiceBranding) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                ) {
                    Text("Business Logo", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                    ) {
                        val logoFile = remember(settings.businessLogoPath) {
                            settings.businessLogoPath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
                        }
                        if (logoFile != null) {
                            AsyncImage(
                                model = logoFile,
                                contentDescription = "Business logo preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(KhataTokens.ControlRadius))
                            )
                        }
                        GlassButton(
                            onClick = {
                                logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            variant = GlassButtonVariant.OUTLINE,
                            leadingIcon = Icons.Outlined.Image,
                            modifier = Modifier.weight(1f).testTag("branding_pick_logo_button")
                        ) {
                            Text(if (logoFile != null) "Change Logo" else "Pick Logo")
                        }
                        if (logoFile != null) {
                            TextButton(onClick = { onSetBusinessLogoPath("") }) {
                                Text("Remove")
                            }
                        }
                    }

                    Text("Authorized Signature", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                    ) {
                        val sigFile = remember(settings.signatureImagePath) {
                            settings.signatureImagePath.takeIf { it.isNotBlank() }?.let(::File)?.takeIf { it.exists() }
                        }
                        if (sigFile != null) {
                            AsyncImage(
                                model = sigFile,
                                contentDescription = "Signature preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .size(width = 72.dp, height = 40.dp)
                                    .clip(RoundedCornerShape(KhataTokens.ControlRadius))
                            )
                        }
                        GlassButton(
                            onClick = {
                                signaturePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            variant = GlassButtonVariant.OUTLINE,
                            leadingIcon = Icons.Outlined.Image,
                            modifier = Modifier.weight(1f).testTag("branding_pick_signature_button")
                        ) {
                            Text(if (sigFile != null) "Change Sign" else "Pick Sign")
                        }
                        if (sigFile != null) {
                            TextButton(onClick = { onSetSignatureImagePath("") }) {
                                Text("Remove")
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    OutlinedTextField(
                        value = prefix,
                        onValueChange = { input ->
                            prefix = input.uppercase().filter { it.isLetterOrDigit() || it == '-' }.take(8)
                        },
                        label = { Text("Invoice Prefix (e.g., INV, SHP)") },
                        singleLine = true,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        modifier = Modifier.fillMaxWidth().testTag("branding_prefix_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = KhataTokens.SpacingSm)) {
                            Text("Reset Every Financial Year", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Uses FY format like ${prefix.ifBlank { "INV" }}-2026-27-0001 (Apr–Mar)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        GlassSwitch(
                            checked = resetFy,
                            onCheckedChange = { resetFy = it },
                            modifier = Modifier.testTag("branding_fy_reset_switch")
                        )
                    }

                    OutlinedTextField(
                        value = bankDetails,
                        onValueChange = { bankDetails = it },
                        label = { Text("Bank Details (Bank, A/C No, IFSC)") },
                        minLines = 2,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        modifier = Modifier.fillMaxWidth().testTag("branding_bank_input")
                    )

                    OutlinedTextField(
                        value = terms,
                        onValueChange = { terms = it },
                        label = { Text("Terms & Conditions") },
                        minLines = 2,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        modifier = Modifier.fillMaxWidth().testTag("branding_terms_input")
                    )
                }
            },
            confirmButton = {
                GlassButton(
                    variant = GlassButtonVariant.PRIMARY,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUpdateInvoiceBranding(
                            bankDetails.trim(),
                            terms.trim(),
                            prefix.trim().ifBlank { "INV" },
                            resetFy
                        )
                        showBrandingDialog = false
                    },
                    modifier = Modifier.testTag("branding_save_button")
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBrandingDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun HubToolCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        onClick = onClick,
        cornerRadius = KhataTokens.CardRadius,
        contentPadding = KhataTokens.CompactCardPadding,
        modifier = modifier
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(KhataTokens.AvatarSm)
                    .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(KhataTokens.IconMd)
                )
            }
            Spacer(Modifier.width(KhataTokens.ItemSpacing))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
