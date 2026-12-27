package com.example

import androidx.biometric.BiometricPrompt
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppSettings
import com.example.data.local.SettingsDataStore
import com.example.ui.screens.AppLockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.KhataProTheme
import com.example.util.BiometricAuthHelper
import com.example.util.BiometricAvailability
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BiometricAuthTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appSettings_isAppLockEnabled_coversAllCombinations() {
        assertFalse(AppSettings().isAppLockEnabled)
        assertTrue(AppSettings(biometricEnabled = true).isAppLockEnabled)
        assertTrue(AppSettings(pinHash = "hash", pinSalt = "salt").isAppLockEnabled)
        assertTrue(
            AppSettings(pinHash = "hash", pinSalt = "salt", biometricEnabled = true).isAppLockEnabled
        )
    }

    @Test
    fun biometricAuthHelper_classifiesCancellationAndMessages() {
        assertTrue(BiometricAuthHelper.isUserCancellation(BiometricPrompt.ERROR_USER_CANCELED))
        assertTrue(BiometricAuthHelper.isUserCancellation(BiometricPrompt.ERROR_NEGATIVE_BUTTON))
        assertTrue(BiometricAuthHelper.isUserCancellation(BiometricPrompt.ERROR_CANCELED))
        assertFalse(BiometricAuthHelper.isUserCancellation(BiometricPrompt.ERROR_LOCKOUT))
        assertFalse(BiometricAuthHelper.isUserCancellation(BiometricPrompt.ERROR_HW_UNAVAILABLE))

        assertTrue(
            BiometricAuthHelper.availabilityDescription(BiometricAvailability.AVAILABLE)
                .contains("fingerprint", ignoreCase = true)
        )
        assertTrue(
            BiometricAuthHelper.availabilityDescription(BiometricAvailability.NONE_ENROLLED)
                .contains("settings", ignoreCase = true)
        )
    }

    @Test
    fun settingsDataStore_clearPin_preservesBiometricEnabled() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val store = SettingsDataStore(context)
        store.setPinHash("abc123hash", "abc123salt")
        store.setBiometricEnabled(true)

        store.clearPin()
        val updated = store.settingsFlow.first()

        assertFalse(updated.isPinEnabled)
        assertTrue(updated.biometricEnabled)
        assertTrue(updated.isAppLockEnabled)
    }

    @Test
    fun appLockScreen_biometricOnlyMode_hidesPinKeypadAndRendersBusinessName() {
        composeRule.setContent {
            KhataProTheme {
                AppLockScreen(
                    businessName = "Sharma Traders",
                    biometricEnabled = true,
                    isPinEnabled = false,
                    onVerifyPin = { false },
                    onUnlocked = {}
                )
            }
        }

        composeRule.onNodeWithTag("biometric_lock_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Sharma Traders").assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithTag("pin_key_1").fetchSemanticsNodes().size)
    }

    @Test
    fun appLockScreen_pinAndBiometricMode_unlocksWithValidPin() {
        var unlocked = false
        composeRule.setContent {
            KhataProTheme {
                AppLockScreen(
                    businessName = "Gupta Mart",
                    biometricEnabled = true,
                    isPinEnabled = true,
                    onVerifyPin = { it == "1234" },
                    onUnlocked = { unlocked = true }
                )
            }
        }

        composeRule.onNodeWithTag("pin_lock_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_key_1").performClick()
        composeRule.onNodeWithTag("pin_key_2").performClick()
        composeRule.onNodeWithTag("pin_key_3").performClick()
        composeRule.onNodeWithTag("pin_key_4").performClick()
        composeRule.waitForIdle()

        assertTrue(unlocked)
    }

    @Test
    fun settingsScreen_showsStandaloneBiometricRowAndLockNowWithoutPin() {
        var lockClicked = false
        composeRule.setContent {
            KhataProTheme {
                SettingsScreen(
                    settings = AppSettings(biometricEnabled = true),
                    onUpdateBusinessProfile = { _, _, _, _, _, _ -> },
                    onUpdateLanguage = {},
                    onUpdateThemeMode = {},
                    onSetPin = {},
                    onDisablePin = {},
                    onSetBiometricEnabled = {},
                    onLockApp = { lockClicked = true },
                    onSetAutoSmsOnPaymentEnabled = {},
                    onEmitMessage = {}
                )
            }
        }

        composeRule.onNodeWithTag("more_screen")
            .performScrollToNode(hasTestTag("settings_biometric_switch"))
        composeRule.onNodeWithTag("settings_biometric_switch").assertIsDisplayed()

        composeRule.onNodeWithTag("more_screen")
            .performScrollToNode(hasTestTag("settings_lock_now_button"))
        composeRule.onNodeWithTag("settings_lock_now_button")
            .assertIsDisplayed()
            .performClick()

        assertTrue(lockClicked)
    }
}
