package com.example.ui.screens

import androidx.biometric.BiometricPrompt
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.GlassCard
import com.example.ui.components.glass.GlassButton
import com.example.ui.components.glass.GlassButtonVariant
import com.example.ui.theme.KhataTokens
import com.example.ui.theme.LocalAnimationPreferences
import com.example.ui.theme.LocalKhataColors
import com.example.ui.theme.pressScale
import com.example.util.BiometricAuthHelper
import com.example.util.BiometricAuthHelper.findFragmentActivity
import com.example.util.BiometricAuthOutcome
import com.example.util.BiometricAvailability
import kotlinx.coroutines.delay

private const val MAX_PIN_ATTEMPTS = 5
private const val LOCKOUT_DURATION_MS = 30_000L

@Composable
fun AppLockScreen(
    businessName: String,
    biometricEnabled: Boolean,
    isPinEnabled: Boolean = true,
    onVerifyPin: (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptic = LocalHapticFeedback.current
    val khataColors = LocalKhataColors.current

    var availability by remember(context) {
        mutableStateOf(BiometricAuthHelper.checkAvailability(context))
    }
    var deviceCredentialAvailable by remember(context) {
        mutableStateOf(BiometricAuthHelper.canUseDeviceCredential(context))
    }
    var activePrompt by remember { mutableStateOf<BiometricPrompt?>(null) }
    var hasAutoPrompted by remember { mutableStateOf(false) }

    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var failedAttempts by remember { mutableIntStateOf(0) }
    var lockoutUntilMillis by remember { mutableLongStateOf(0L) }
    var remainingLockSeconds by remember { mutableIntStateOf(0) }

    val isLockedOut = remainingLockSeconds > 0
    val canUseBiometric = biometricEnabled && availability == BiometricAvailability.AVAILABLE
    val isBiometricOnly = biometricEnabled && !isPinEnabled

    // Re-evaluate hardware & enrollment status when returning from OS security settings.
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                availability = BiometricAuthHelper.checkAvailability(context)
                deviceCredentialAvailable = BiometricAuthHelper.canUseDeviceCredential(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activePrompt?.cancelAuthentication()
            activePrompt = null
        }
    }

    LaunchedEffect(lockoutUntilMillis) {
        if (lockoutUntilMillis > 0L) {
            while (true) {
                val diff = lockoutUntilMillis - System.currentTimeMillis()
                if (diff <= 0L) {
                    remainingLockSeconds = 0
                    lockoutUntilMillis = 0L
                    failedAttempts = 0
                    errorMessage = null
                    break
                }
                remainingLockSeconds = ((diff + 999L) / 1000L).toInt()
                delay(500L)
            }
        }
    }

    fun handleAuthOutcome(outcome: BiometricAuthOutcome) {
        when (outcome) {
            is BiometricAuthOutcome.Succeeded -> {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                failedAttempts = 0
                errorMessage = null
                activePrompt = null
                onUnlocked()
            }
            is BiometricAuthOutcome.FailedAttempt -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                errorMessage = "Fingerprint or face not recognized. Try again."
            }
            is BiometricAuthOutcome.Canceled -> {
                activePrompt = null
            }
            is BiometricAuthOutcome.Lockout -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                activePrompt = null
                errorMessage = outcome.message
            }
            is BiometricAuthOutcome.Error -> {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                activePrompt = null
                errorMessage = outcome.message
            }
        }
    }

    fun launchBiometric() {
        val activity = context.findFragmentActivity() ?: return
        activePrompt?.cancelAuthentication()
        errorMessage = null
        activePrompt = BiometricAuthHelper.authenticate(
            activity = activity,
            title = "Unlock Apna Hisaab",
            subtitle = businessName.ifBlank { "Authenticate to view your business ledger" },
            negativeButtonText = if (isPinEnabled) "Use PIN" else "Cancel",
            allowDeviceCredential = isBiometricOnly && deviceCredentialAvailable,
            onResult = ::handleAuthOutcome
        )
    }

    fun launchDeviceCredential() {
        val activity = context.findFragmentActivity() ?: return
        activePrompt?.cancelAuthentication()
        errorMessage = null
        activePrompt = BiometricAuthHelper.authenticateWithDeviceCredential(
            activity = activity,
            title = "Unlock Apna Hisaab",
            subtitle = "Confirm with your device passcode",
            onResult = ::handleAuthOutcome
        )
    }

    fun recordFailedPinAttempt() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        failedAttempts++
        enteredPin = ""
        if (failedAttempts >= MAX_PIN_ATTEMPTS) {
            lockoutUntilMillis = System.currentTimeMillis() + LOCKOUT_DURATION_MS
            remainingLockSeconds = (LOCKOUT_DURATION_MS / 1000L).toInt()
            errorMessage = "Too many failed attempts. Try again in ${remainingLockSeconds}s."
        } else {
            val left = MAX_PIN_ATTEMPTS - failedAttempts
            errorMessage = "Incorrect PIN. $left attempt${if (left == 1) "" else "s"} remaining."
        }
    }

    fun submitCurrentPin() {
        if (isLockedOut || enteredPin.length < 4) return
        if (onVerifyPin(enteredPin)) {
            failedAttempts = 0
            onUnlocked()
        } else {
            recordFailedPinAttempt()
        }
    }

    fun onDigitPressed(digit: String) {
        if (isLockedOut || enteredPin.length >= 6) return
        enteredPin += digit
        errorMessage = null
        if (enteredPin.length >= 4 && onVerifyPin(enteredPin)) {
            failedAttempts = 0
            onUnlocked()
        } else if (enteredPin.length == 6) {
            recordFailedPinAttempt()
        }
    }

    // Prompt automatically once when the lock screen opens and biometrics are available.
    LaunchedEffect(canUseBiometric, isBiometricOnly, deviceCredentialAvailable) {
        if (!hasAutoPrompted && (canUseBiometric || (isBiometricOnly && deviceCredentialAvailable))) {
            hasAutoPrompted = true
            delay(180L)
            if (canUseBiometric) {
                launchBiometric()
            } else if (isBiometricOnly && deviceCredentialAvailable) {
                launchDeviceCredential()
            }
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag(if (isBiometricOnly) "biometric_lock_screen" else "pin_lock_screen"),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isBiometricOnly) {
                BiometricOnlyContent(
                    businessName = businessName,
                    canUseBiometric = canUseBiometric,
                    deviceCredentialAvailable = deviceCredentialAvailable,
                    availability = availability,
                    statusMessage = errorMessage,
                    statusColor = khataColors.payable,
                    onAuthenticateBiometric = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        launchBiometric()
                    },
                    onAuthenticateDeviceCredential = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        launchDeviceCredential()
                    },
                    onUnlockWithoutSecurity = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onUnlocked()
                    }
                )
            } else {
                PinAndBiometricContent(
                    businessName = businessName,
                    enteredPin = enteredPin,
                    isLockedOut = isLockedOut,
                    statusText = when {
                        isLockedOut -> "Too many failed attempts. Try again in ${remainingLockSeconds}s."
                        errorMessage != null -> errorMessage
                        else -> null
                    },
                    statusColor = khataColors.payable,
                    canUseBiometric = canUseBiometric,
                    onDigitPressed = ::onDigitPressed,
                    onSubmitPin = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        submitCurrentPin()
                    },
                    onBackspace = {
                        if (enteredPin.isNotEmpty()) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            enteredPin = enteredPin.dropLast(1)
                            errorMessage = null
                        }
                    },
                    onTriggerBiometric = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        launchBiometric()
                    }
                )
            }
        }
    }
}

@Composable
private fun BiometricOnlyContent(
    businessName: String,
    canUseBiometric: Boolean,
    deviceCredentialAvailable: Boolean,
    availability: BiometricAvailability,
    statusMessage: String?,
    statusColor: Color,
    onAuthenticateBiometric: () -> Unit,
    onAuthenticateDeviceCredential: () -> Unit,
    onUnlockWithoutSecurity: () -> Unit
) {
    GlassCard(
        cornerRadius = KhataTokens.HeroRadius,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 380.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            BiometricPulseBadge(
                active = canUseBiometric || deviceCredentialAvailable,
                isError = statusMessage != null
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = businessName.ifBlank { "Apna Hisaab" },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = when {
                        canUseBiometric -> "Verify with fingerprint or face unlock to access your ledger"
                        deviceCredentialAvailable -> "Biometrics unavailable — verify with your device passcode"
                        else -> "No biometric or screen lock is currently configured on this device"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            if (statusMessage != null) {
                Text(
                    text = statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("biometric_status_message")
                )
            } else if (!canUseBiometric && availability != BiometricAvailability.AVAILABLE) {
                Text(
                    text = BiometricAuthHelper.availabilityDescription(availability),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("biometric_status_message")
                )
            }

            Spacer(Modifier.height(4.dp))

            when {
                canUseBiometric -> {
                    GlassButton(
                        onClick = onAuthenticateBiometric,
                        variant = GlassButtonVariant.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_unlock_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fingerprint,
                            contentDescription = "Unlock with fingerprint or face",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.size(KhataTokens.SpaceSm))
                        Text(
                            text = "Unlock with Biometrics",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (deviceCredentialAvailable) {
                        TextButton(
                            onClick = onAuthenticateDeviceCredential,
                            modifier = Modifier.testTag("biometric_device_credential_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Key,
                                contentDescription = "Use device passcode",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.size(KhataTokens.SpaceSm))
                            Text("Use Device Passcode")
                        }
                    }
                }
                deviceCredentialAvailable -> {
                    GlassButton(
                        onClick = onAuthenticateDeviceCredential,
                        variant = GlassButtonVariant.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_device_credential_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = "Use device passcode",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.size(KhataTokens.SpaceSm))
                        Text("Unlock with Device Passcode", fontWeight = FontWeight.SemiBold)
                    }
                }
                else -> {
                    GlassButton(
                        onClick = onUnlockWithoutSecurity,
                        variant = GlassButtonVariant.PRIMARY,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("biometric_fallback_continue_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Security,
                            contentDescription = "Continue to ledger",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.size(KhataTokens.SpaceSm))
                        Text("Continue to Ledger", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun BiometricPulseBadge(
    active: Boolean,
    isError: Boolean
) {
    val animPrefs = LocalAnimationPreferences.current
    val primaryColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.primaryContainer
    }
    val iconTint = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onPrimaryContainer
    }

    val pulseProgress = if (active && animPrefs.allowDecorativeMotion) {
        val transition = rememberInfiniteTransition(label = "biometric_pulse")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "biometric_ring"
        ).value
    } else {
        0f
    }

    Box(
        modifier = Modifier
            .size(104.dp)
            .semantics { contentDescription = "Biometric verification badge" },
        contentAlignment = Alignment.Center
    ) {
        if (active && animPrefs.allowDecorativeMotion) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val baseRadius = size.minDimension * 0.34f
                val maxRadius = size.minDimension * 0.49f
                val ringRadius = baseRadius + (maxRadius - baseRadius) * pulseProgress
                val ringAlpha = (1f - pulseProgress) * 0.28f
                drawCircle(
                    color = primaryColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(containerColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Fingerprint,
                contentDescription = "Fingerprint or face authentication",
                tint = iconTint,
                modifier = Modifier.size(38.dp)
            )
        }
    }
}

@Composable
private fun PinAndBiometricContent(
    businessName: String,
    enteredPin: String,
    isLockedOut: Boolean,
    statusText: String?,
    statusColor: Color,
    canUseBiometric: Boolean,
    onDigitPressed: (String) -> Unit,
    onSubmitPin: () -> Unit,
    onBackspace: () -> Unit,
    onTriggerBiometric: () -> Unit
) {
    Column(
        modifier = Modifier.widthIn(max = 360.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(RoundedCornerShape(KhataTokens.HeroRadius))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Outlined.Lock,
                contentDescription = "App lock security",
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }

        Text(
            businessName.ifBlank { "Apna Hisaab" },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            if (canUseBiometric) "Enter PIN or use fingerprint / face unlock"
            else "Enter your PIN to unlock ledger",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        // PIN Dots Indicator
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            val dotCount = maxOf(4, enteredPin.length)
            repeat(dotCount) { index ->
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(
                            if (index < enteredPin.length) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
        }

        if (statusText != null) {
            Text(
                statusText,
                style = MaterialTheme.typography.bodySmall,
                color = statusColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("pin_error_message")
            )
        } else {
            Spacer(Modifier.height(16.dp))
        }

        // Numeric Keypad
        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9")
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                row.forEach { digit ->
                    KeypadButton(
                        label = digit,
                        enabled = !isLockedOut,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pin_key_$digit"),
                        onClick = { onDigitPressed(digit) }
                    )
                }
            }
        }

        val okInteraction = remember { MutableInteractionSource() }
        val backInteraction = remember { MutableInteractionSource() }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            FilledTonalButton(
                enabled = !isLockedOut && enteredPin.length >= 4,
                onClick = onSubmitPin,
                interactionSource = okInteraction,
                shape = RoundedCornerShape(KhataTokens.ControlRadius),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .pressScale(okInteraction)
                    .testTag("pin_submit_button")
            ) {
                Text("OK", fontWeight = FontWeight.Bold)
            }

            KeypadButton(
                label = "0",
                enabled = !isLockedOut,
                modifier = Modifier
                    .weight(1f)
                    .testTag("pin_key_0"),
                onClick = { onDigitPressed("0") }
            )

            FilledTonalButton(
                enabled = !isLockedOut && enteredPin.isNotEmpty(),
                onClick = onBackspace,
                interactionSource = backInteraction,
                shape = RoundedCornerShape(KhataTokens.ControlRadius),
                modifier = Modifier
                    .weight(1f)
                    .height(58.dp)
                    .pressScale(backInteraction)
                    .testTag("pin_backspace_button")
            ) {
                Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = "Delete digit")
            }
        }

        if (canUseBiometric) {
            TextButton(
                onClick = onTriggerBiometric,
                modifier = Modifier.testTag("pin_biometric_button")
            ) {
                Icon(
                    Icons.Outlined.Fingerprint,
                    contentDescription = "Biometric unlock",
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.size(KhataTokens.SpaceSm))
                Text("Unlock with Biometrics")
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    FilledTonalButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(KhataTokens.ControlRadius),
        modifier = modifier
            .height(58.dp)
            .pressScale(interactionSource)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}
