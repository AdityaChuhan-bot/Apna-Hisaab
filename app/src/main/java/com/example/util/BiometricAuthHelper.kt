package com.example.util

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/** Availability state of biometric sensors and enrollment on the current device. */
enum class BiometricAvailability {
    AVAILABLE,
    NONE_ENROLLED,
    NO_HARDWARE,
    UNAVAILABLE
}

/** Normalized outcome returned by [BiometricAuthHelper.authenticate]. */
sealed class BiometricAuthOutcome {
    data object Succeeded : BiometricAuthOutcome()
    data object FailedAttempt : BiometricAuthOutcome()
    data object Canceled : BiometricAuthOutcome()
    data class Lockout(val isPermanent: Boolean, val message: String) : BiometricAuthOutcome()
    data class Error(val errorCode: Int, val message: String) : BiometricAuthOutcome()
}

/**
 * Helper around `androidx.biometric` supporting Fingerprint and Face Unlock across Android 7–16
 * with optional device credential fallback.
 */
object BiometricAuthHelper {

    private const val BIOMETRIC_ONLY_AUTHENTICATORS =
        BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.BIOMETRIC_WEAK

    /** Evaluates whether Fingerprint or Face Unlock can be used right now. */
    fun checkAvailability(context: Context): BiometricAvailability {
        val manager = BiometricManager.from(context)
        return when (manager.canAuthenticate(BIOMETRIC_ONLY_AUTHENTICATORS)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricAvailability.AVAILABLE
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricAvailability.NONE_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE,
            BiometricManager.BIOMETRIC_ERROR_UNSUPPORTED -> BiometricAvailability.NO_HARDWARE
            else -> BiometricAvailability.UNAVAILABLE
        }
    }

    /** Returns true when a device PIN/pattern/password or strong biometric fallback is configured. */
    fun canUseDeviceCredential(context: Context): Boolean {
        val manager = BiometricManager.from(context)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            manager.canAuthenticate(
                BIOMETRIC_ONLY_AUTHENTICATORS or BiometricManager.Authenticators.DEVICE_CREDENTIAL
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? android.app.KeyguardManager
            keyguard?.isDeviceSecure == true
        }
    }

    /** Human-readable status subtitle for Settings and Lock Screen UI. */
    fun availabilityDescription(availability: BiometricAvailability): String = when (availability) {
        BiometricAvailability.AVAILABLE -> "Use fingerprint or face unlock to open Apna Hisaab"
        BiometricAvailability.NONE_ENROLLED -> "Add a fingerprint or face in device settings first"
        BiometricAvailability.NO_HARDWARE -> "This device does not support biometric unlock"
        BiometricAvailability.UNAVAILABLE -> "Biometric sensor is temporarily unavailable"
    }

    /** Distinguishes user-initiated cancel/dismiss codes from real authentication errors. */
    fun isUserCancellation(errorCode: Int): Boolean =
        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
            errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
            errorCode == BiometricPrompt.ERROR_CANCELED

    /** Unwraps a Compose `LocalContext` to locate its host [FragmentActivity]. */
    tailrec fun Context.findFragmentActivity(): FragmentActivity? = when (this) {
        is FragmentActivity -> this
        is ContextWrapper -> baseContext.findFragmentActivity()
        else -> null
    }

    /**
     * Presents the system biometric dialog (Fingerprint / Face Unlock).
     *
     * Returns the created [BiometricPrompt] handle so callers can invoke `cancelAuthentication()`
     * when the owning composable or screen leaves composition.
     */
    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        negativeButtonText: String = "Cancel",
        allowDeviceCredential: Boolean = false,
        onResult: (BiometricAuthOutcome) -> Unit
    ): BiometricPrompt? {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(BiometricAuthOutcome.Succeeded)
                }

                override fun onAuthenticationFailed() {
                    onResult(BiometricAuthOutcome.FailedAttempt)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val outcome = when {
                        isUserCancellation(errorCode) -> BiometricAuthOutcome.Canceled
                        errorCode == BiometricPrompt.ERROR_LOCKOUT -> BiometricAuthOutcome.Lockout(
                            isPermanent = false,
                            message = errString.toString().ifBlank {
                                "Too many attempts. Try again shortly."
                            }
                        )
                        errorCode == BiometricPrompt.ERROR_LOCKOUT_PERMANENT -> BiometricAuthOutcome.Lockout(
                            isPermanent = true,
                            message = errString.toString().ifBlank {
                                "Biometrics locked. Unlock using your device passcode or PIN."
                            }
                        )
                        else -> BiometricAuthOutcome.Error(
                            errorCode = errorCode,
                            message = errString.toString().ifBlank {
                                "Biometric verification failed."
                            }
                        )
                    }
                    onResult(outcome)
                }
            }
        )

        val promptInfo = try {
            buildPromptInfo(
                title = title,
                subtitle = subtitle,
                negativeButtonText = negativeButtonText,
                allowDeviceCredential = allowDeviceCredential
            )
        } catch (e: IllegalArgumentException) {
            onResult(
                BiometricAuthOutcome.Error(
                    errorCode = BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    message = e.message ?: "Biometric prompt is not supported with this configuration."
                )
            )
            return null
        }

        return try {
            prompt.authenticate(promptInfo)
            prompt
        } catch (e: Exception) {
            onResult(
                BiometricAuthOutcome.Error(
                    errorCode = BiometricPrompt.ERROR_HW_UNAVAILABLE,
                    message = e.message ?: "Unable to start biometric prompt."
                )
            )
            null
        }
    }

    /**
     * Launches the device PIN / Pattern / Password credential prompt directly when the user taps
     * "Use Device Passcode" on Android 7–16.
     */
    fun authenticateWithDeviceCredential(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onResult: (BiometricAuthOutcome) -> Unit
    ): BiometricPrompt? {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onResult(BiometricAuthOutcome.Succeeded)
                }

                override fun onAuthenticationFailed() {
                    onResult(BiometricAuthOutcome.FailedAttempt)
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (isUserCancellation(errorCode)) {
                        onResult(BiometricAuthOutcome.Canceled)
                    } else {
                        onResult(
                            BiometricAuthOutcome.Error(
                                errorCode = errorCode,
                                message = errString.toString().ifBlank { "Device verification failed." }
                            )
                        )
                    }
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }

        return try {
            prompt.authenticate(builder.build())
            prompt
        } catch (e: Exception) {
            onResult(
                BiometricAuthOutcome.Error(
                    errorCode = BiometricPrompt.ERROR_NO_DEVICE_CREDENTIAL,
                    message = e.message ?: "No device screen lock configured."
                )
            )
            null
        }
    }

    /** Builds a platform-safe [BiometricPrompt.PromptInfo] across API 24–36. */
    fun buildPromptInfo(
        title: String,
        subtitle: String,
        negativeButtonText: String,
        allowDeviceCredential: Boolean
    ): BiometricPrompt.PromptInfo {
        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setConfirmationRequired(false)

        if (allowDeviceCredential) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setAllowedAuthenticators(
                    BIOMETRIC_ONLY_AUTHENTICATORS or BiometricManager.Authenticators.DEVICE_CREDENTIAL
                )
            } else {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            }
        } else {
            builder.setAllowedAuthenticators(BIOMETRIC_ONLY_AUTHENTICATORS)
            builder.setNegativeButtonText(negativeButtonText)
        }
        return builder.build()
    }

    /** Creates an intent to open OS biometric enrollment or fallback security settings. */
    fun createEnrollIntent(): Intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
            putExtra(
                Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED,
                BIOMETRIC_ONLY_AUTHENTICATORS
            )
        }
    } else {
        Intent(Settings.ACTION_SECURITY_SETTINGS)
    }
}
