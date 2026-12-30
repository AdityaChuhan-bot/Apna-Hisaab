package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.InstallMobile
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.update.ApkDownloadState
import com.example.data.update.GitHubReleaseInfo
import com.example.data.update.UpdateCheckResult
import com.example.data.update.UpdateUiState
import com.example.ui.components.GlassCard
import com.example.ui.components.HeroGlassCard
import com.example.ui.components.KhataTopAppBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import com.example.ui.theme.staggeredReveal
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun AppUpdateScreen(
    state: UpdateUiState,
    onCheckForUpdates: () -> Unit,
    onStartDownload: (GitHubReleaseInfo) -> Unit,
    onCancelDownload: () -> Unit,
    onCreateInstallIntent: (String) -> Intent?,
    canRequestPackageInstalls: () -> Boolean,
    onCreateUnknownSourcesIntent: () -> Intent,
    onEmitMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val khataColors = LocalKhataColors.current
    val haptic = LocalHapticFeedback.current

    var needsUnknownSourcesGrant by remember { mutableStateOf(false) }
    var lastAutoPromptedApkPath by remember { mutableStateOf<String?>(null) }

    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            onEmitMessage("Update notifications enabled")
        } else {
            onEmitMessage("You can still check for updates manually anytime from this screen")
        }
    }

    fun launchPackageInstaller(apkFilePath: String) {
        if (!canRequestPackageInstalls()) {
            needsUnknownSourcesGrant = true
            onEmitMessage("Allow Apna Hisaab to install updates in Android settings, then tap Install Update")
            runCatching { context.startActivity(onCreateUnknownSourcesIntent()) }
                .onFailure { onEmitMessage("Open Android Settings to allow app installs from Apna Hisaab") }
            return
        }
        needsUnknownSourcesGrant = false
        val installIntent = onCreateInstallIntent(apkFilePath)
        if (installIntent == null) {
            onEmitMessage("Downloaded update file is no longer available. Tap Retry Download.")
            return
        }
        runCatching { context.startActivity(installIntent) }
            .onFailure {
                onEmitMessage("Could not launch Android installer: ${it.localizedMessage ?: "unknown error"}")
            }
    }

    val readyState = state.downloadState as? ApkDownloadState.ReadyToInstall
    LaunchedEffect(readyState?.apkFilePath) {
        val path = readyState?.apkFilePath ?: return@LaunchedEffect
        if (lastAutoPromptedApkPath != path) {
            lastAutoPromptedApkPath = path
            if (canRequestPackageInstalls()) {
                launchPackageInstaller(path)
            } else {
                needsUnknownSourcesGrant = true
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("app_update_screen")
    ) {
        KhataTopAppBar(
            title = "App Updates",
            subtitle = "GitHub Releases • Manual Install",
            onBack = onBack,
            backTestTag = "update_back_button"
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = KhataTokens.ScreenHorizontalPadding,
                end = KhataTokens.ScreenHorizontalPadding,
                top = KhataTokens.SpacingLg,
                bottom = 48.dp
            ),
            verticalArrangement = Arrangement.spacedBy(KhataTokens.CompactCardPadding)
        ) {
            // Hero Status Banner
            item {
                val availableRelease = state.availableRelease
                val isUpToDate = state.checkResult is UpdateCheckResult.UpToDate

                HeroGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(0)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(KhataTokens.IconTileRadius))
                                    .background(khataColors.heroSurfaceOverlay),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = when {
                                        availableRelease != null -> Icons.Outlined.NewReleases
                                        isUpToDate -> Icons.Outlined.CheckCircle
                                        state.checkResult is UpdateCheckResult.Offline -> Icons.Outlined.CloudOff
                                        else -> Icons.Outlined.SystemUpdate
                                    },
                                    contentDescription = "Update status",
                                    tint = khataColors.onHero,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.width(KhataTokens.SpacingMd))
                            Column {
                                Text(
                                    text = when {
                                        state.isChecking -> "Checking GitHub Releases…"
                                        availableRelease != null -> "Apna Hisaab update available"
                                        isUpToDate -> "You're using the latest version."
                                        state.checkResult is UpdateCheckResult.Offline -> "You are offline"
                                        state.checkResult is UpdateCheckResult.RateLimited -> "GitHub API limit reached"
                                        state.checkResult is UpdateCheckResult.Error -> "Could not check right now"
                                        else -> "Notification-only updates"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = khataColors.onHero,
                                    modifier = Modifier.testTag("update_status_headline")
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Installed: v${state.installedVersionName} (Build #${state.installedVersionCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = khataColors.onHeroMuted,
                                    modifier = Modifier.testTag("update_installed_version")
                                )
                            }
                        }

                        if (state.isChecking) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = khataColors.onHero,
                                strokeWidth = 2.5.dp
                            )
                        }
                    }

                    Spacer(Modifier.height(KhataTokens.SpacingMd))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.lastCheckedMillis > 0L) {
                                "Last checked: ${formatTimestamp(state.lastCheckedMillis)}"
                            } else {
                                "Not checked yet"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = khataColors.onHeroMuted
                        )
                        StatusPill(
                            text = if (state.isOnline) "Online" else "Offline",
                            color = khataColors.onHero,
                            containerColor = khataColors.heroSurfaceOverlay
                        )
                    }

                    Spacer(Modifier.height(KhataTokens.SpacingMd))

                    val checkInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onCheckForUpdates()
                        },
                        enabled = !state.isChecking && state.downloadState !is ApkDownloadState.Downloading && state.downloadState !is ApkDownloadState.Verifying,
                        interactionSource = checkInteraction,
                        shape = RoundedCornerShape(KhataTokens.ControlRadius),
                        border = BorderStroke(KhataTokens.CardBorderWidth, khataColors.heroBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = KhataTokens.ButtonHeight)
                            .pressScale(checkInteraction)
                            .testTag("update_check_now_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = khataColors.onHero,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(KhataTokens.SpacingSm))
                        Text(
                            text = if (state.isChecking) "Checking…" else "Check for Updates",
                            color = khataColors.onHero
                        )
                    }
                }
            }

            // Status Error / Offline / Rate-limit Feedback Card
            when (val result = state.checkResult) {
                is UpdateCheckResult.Offline -> {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredReveal(1)
                                .testTag("update_offline_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudOff,
                                    contentDescription = "Offline",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(KhataTokens.SpacingMd))
                                Column {
                                    Text(
                                        text = "Internet required for update checks",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "All ledger, customer, report, and backup features keep working 100% offline. Apna Hisaab will automatically check again once internet returns.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                is UpdateCheckResult.RateLimited -> {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredReveal(1)
                                .testTag("update_rate_limit_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = "Rate limited",
                                    tint = khataColors.payable
                                )
                                Spacer(Modifier.width(KhataTokens.SpacingMd))
                                Column {
                                    Text(
                                        text = "GitHub rate limit reached",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val waitHint = result.retryAfterSeconds?.let { sec ->
                                        val mins = ((sec + 59) / 60).coerceAtLeast(1)
                                        " Please try again in about $mins minute(s)."
                                    }.orEmpty()
                                    Text(
                                        text = "GitHub temporarily throttled unauthenticated API checks from this network.$waitHint",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                is UpdateCheckResult.Error -> {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredReveal(1)
                                .testTag("update_error_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = "Update check error",
                                    tint = khataColors.payable
                                )
                                Spacer(Modifier.width(KhataTokens.SpacingMd))
                                Column {
                                    Text(
                                        text = "Update check failed",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = result.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    item {
                        GlassCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredReveal(1)
                                .testTag("update_up_to_date_card")
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = "Up to date",
                                    tint = khataColors.receivable,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.width(KhataTokens.SpacingMd))
                                Column {
                                    Text(
                                        text = "You're using the latest version.",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.testTag("update_up_to_date_text")
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    val latestMeta = result.latestRelease?.let {
                                        "Latest published release on GitHub: ${it.displayVersion}"
                                    } ?: "No newer release is currently published on GitHub."
                                    Text(
                                        text = latestMeta,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                is UpdateCheckResult.UpdateAvailable -> {
                    val release = result.release

                    // Update Details & Manual Download Card
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .staggeredReveal(1),
                            verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                        ) {
                            SectionHeader(title = "Available Release")
                            GlassCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("update_release_card")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = release.releaseName,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.testTag("update_release_name")
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        val publishedFormatted = formatIsoDate(release.publishedAt)
                                        Text(
                                            text = buildString {
                                                append("Version ")
                                                append(release.displayVersion)
                                                if (publishedFormatted.isNotBlank()) {
                                                    append(" • ")
                                                    append(publishedFormatted)
                                                }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.testTag("update_available_version")
                                        )
                                    }
                                    StatusPill(
                                        text = release.displayVersion,
                                        color = khataColors.receivable,
                                        containerColor = khataColors.receivableContainer
                                    )
                                }

                                Spacer(Modifier.height(KhataTokens.SpacingMd))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(Modifier.height(KhataTokens.SpacingMd))

                                Text(
                                    text = "Release Notes",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(KhataTokens.SpacingXs))
                                Text(
                                    text = release.releaseNotes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("update_release_notes")
                                )

                                Spacer(Modifier.height(KhataTokens.SpacingMd))
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Spacer(Modifier.height(KhataTokens.SpacingMd))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = release.apkAssetName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (release.apkSizeBytes > 0L) {
                                        Text(
                                            text = formatBytes(release.apkSizeBytes),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                Spacer(Modifier.height(KhataTokens.SpacingMd))

                                // Download & Install State Machine UI (Strictly manual trigger)
                                when (val dl = state.downloadState) {
                                    is ApkDownloadState.Idle -> {
                                        val btnInteraction = remember { MutableInteractionSource() }
                                        Button(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                onStartDownload(release)
                                            },
                                            interactionSource = btnInteraction,
                                            shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = KhataTokens.ButtonHeight)
                                                .pressScale(btnInteraction)
                                                .testTag("update_download_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Download,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(KhataTokens.SpacingSm))
                                            Text("Update")
                                        }
                                    }

                                    is ApkDownloadState.Downloading -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("update_download_progress_block"),
                                            verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "Downloading APK…",
                                                    style = MaterialTheme.typography.titleSmall
                                                )
                                                val progressLabel = if (dl.totalBytes > 0L) {
                                                    "${formatBytes(dl.bytesDownloaded)} / ${formatBytes(dl.totalBytes)}"
                                                } else {
                                                    formatBytes(dl.bytesDownloaded)
                                                }
                                                Text(
                                                    text = progressLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                            if (dl.progressFraction != null) {
                                                LinearProgressIndicator(
                                                    progress = { dl.progressFraction },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(8.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                )
                                            } else {
                                                LinearProgressIndicator(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(8.dp)
                                                        .clip(RoundedCornerShape(4.dp))
                                                )
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onCancelDownload()
                                                },
                                                shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = KhataTokens.ButtonHeight)
                                                    .testTag("update_cancel_download_button")
                                            ) {
                                                Text("Cancel Download")
                                            }
                                        }
                                    }

                                    is ApkDownloadState.Verifying -> {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = KhataTokens.SpacingSm)
                                                .testTag("update_verifying_row"),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingMd)
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.5.dp
                                            )
                                            Text(
                                                text = "Verifying Apna Hisaab package signature & ID…",
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    }

                                    is ApkDownloadState.ReadyToInstall -> {
                                        Column(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.VerifiedUser,
                                                    contentDescription = "Verified APK",
                                                    tint = khataColors.receivable
                                                )
                                                Text(
                                                    text = if (needsUnknownSourcesGrant) {
                                                        "APK verified! Allow Apna Hisaab to install updates in Android settings, then tap Install Update."
                                                    } else {
                                                        "APK verified for Apna Hisaab. Tap below to open Android's installer."
                                                    },
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Button(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    launchPackageInstaller(dl.apkFilePath)
                                                },
                                                shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = khataColors.receivable
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = KhataTokens.ButtonHeight)
                                                    .testTag("update_install_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.InstallMobile,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(KhataTokens.SpacingSm))
                                                Text("Install Update")
                                            }
                                        }
                                    }

                                    is ApkDownloadState.Failed -> {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("update_download_failed_block"),
                                            verticalArrangement = Arrangement.spacedBy(KhataTokens.SpacingSm)
                                        ) {
                                            Text(
                                                text = dl.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = khataColors.payable
                                            )
                                            Button(
                                                onClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    onStartDownload(release)
                                                },
                                                shape = RoundedCornerShape(KhataTokens.ControlRadius),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .heightIn(min = KhataTokens.ButtonHeight)
                                                    .testTag("update_retry_button")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Refresh,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(Modifier.width(KhataTokens.SpacingSm))
                                                Text("Retry Download")
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(KhataTokens.SpacingXs))
                                TextButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl))
                                            )
                                        }.onFailure {
                                            onEmitMessage("Could not open browser for GitHub Releases")
                                        }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.End)
                                        .testTag("update_view_on_github_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(KhataTokens.SpacingXs))
                                    Text("View release on GitHub")
                                }
                            }
                        }
                    }
                }
                null -> Unit
            }

            // Android 13+ Optional Notification Permission Card
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                item {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .staggeredReveal(2)
                            .testTag("update_notification_permission_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = "Enable update notifications",
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(KhataTokens.SpacingMd))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Enable Update Notifications",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Allow notifications so Apna Hisaab can alert you once when a newer GitHub release is published.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(KhataTokens.SpacingSm))
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = RoundedCornerShape(KhataTokens.ControlRadius),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = KhataTokens.ButtonHeight)
                                .testTag("update_enable_notifications_button")
                        ) {
                            Text("Allow Notifications")
                        }
                    }
                }
            }

            // Security & Privacy Assurance Card
            item {
                GlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .staggeredReveal(3)
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = "Update security",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Spacer(Modifier.width(KhataTokens.SpacingMd))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "How Apna Hisaab Updates Work",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "• Notification-only: Apna Hisaab never downloads or installs updates in the background.\n" +
                                    "• Verified source: Downloads use HTTPS strictly from GitHub Releases for AdityaChuhan-bot/Khatapro.\n" +
                                    "• Package check: Downloaded APKs are checked against Apna Hisaab's package ID before Android prompts you to install.\n" +
                                    "• Offline-first: Internet is only used for update checks; your ledger remains 100% offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTimestamp(millis: Long): String {
    if (millis <= 0L) return "Never"
    return runCatching {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(millis))
    }.getOrDefault("")
}

private fun formatIsoDate(iso: String): String {
    if (iso.isBlank()) return ""
    return runCatching {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso) ?: return iso
        SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
    }.getOrDefault(iso.substringBefore('T'))
}

private fun formatBytes(bytes: Long): String {
    if (bytes < 1024L) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    return String.format(Locale.US, "%.1f MB", mb)
}
