package com.example.data.local

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class AnimationStyle(val label: String, val subtitle: String) {
    FADE("Fade", "Clean opacity crossfade"),
    SLIDE("Slide", "Directional spring glide"),
    GLASS_MORPH("Glass Morph", "Depth scale + translucent morph")
}

enum class AnimationSpeed(
    val label: String,
    val durationMultiplier: Float,
    val stiffnessMultiplier: Float
) {
    SLOW("Slow", 1.55f, 0.52f),
    NORMAL("Normal", 1.0f, 1.0f),
    FAST("Fast", 0.58f, 1.75f)
}

@Immutable
data class AnimationPreferences(
    val animationsEnabled: Boolean = true,
    val style: AnimationStyle = AnimationStyle.SLIDE,
    val speed: AnimationSpeed = AnimationSpeed.NORMAL,
    val reduceMotion: Boolean = false
) {
    /** True when essential micro-feedback and brief state crossfades are allowed. */
    val allowEssentialMotion: Boolean get() = animationsEnabled

    /** True when decorative motion (stagger, scroll reveals, count-ups, shimmer, bounce) is allowed. */
    val allowDecorativeMotion: Boolean get() = animationsEnabled && !reduceMotion

    /** Scales a base duration in milliseconds according to master toggle, reduceMotion, and speed. */
    fun duration(baseMs: Int, essential: Boolean = true): Int {
        if (!animationsEnabled) return 0
        if (reduceMotion) {
            return if (essential) {
                (baseMs * 0.45f * speed.durationMultiplier).toInt().coerceIn(50, 140)
            } else {
                0
            }
        }
        return (baseMs * speed.durationMultiplier).toInt().coerceAtLeast(16)
    }

    /** Scales spring stiffness according to speed. */
    fun stiffness(baseStiffness: Float): Float =
        (baseStiffness * speed.stiffnessMultiplier).coerceIn(80f, 2000f)

    /** Adjusts damping ratio so Fast / Reduce Motion never over-oscillates. */
    fun damping(baseDamping: Float): Float = when {
        reduceMotion -> baseDamping.coerceAtLeast(0.95f)
        speed == AnimationSpeed.FAST -> (baseDamping + 0.08f).coerceAtMost(0.95f)
        else -> baseDamping
    }
}

data class AppSettings(
    val businessName: String = "My Business",
    val ownerName: String = "",
    val businessPhone: String = "",
    val businessAddress: String = "",
    val businessGstin: String = "",
    val merchantUpiId: String = "",
    val customQrImagePath: String = "",
    val language: AppLanguage = AppLanguage.ENGLISH,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val animationsEnabled: Boolean = true,
    val animationStyle: AnimationStyle = AnimationStyle.SLIDE,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val reduceMotionEnabled: Boolean = false,
    val pinHash: String = "",
    val pinSalt: String = "",
    val biometricEnabled: Boolean = false,
    val autoBackupEnabled: Boolean = true,
    val lastAutoBackupMillis: Long = 0L,
    val autoSmsOnPaymentEnabled: Boolean = true,
    val autoWhatsAppOnPaymentEnabled: Boolean = true,
    val customReminderTemplate: String = "",
    val customReceiptTemplate: String = "",
    val lastUpdateCheckMillis: Long = 0L,
    val lastNotifiedUpdateTag: String = "",
    val cachedReleaseTag: String = "",
    val cachedReleaseName: String = "",
    val cachedReleaseNotes: String = "",
    val cachedReleaseApkName: String = "",
    val cachedReleaseApkUrl: String = "",
    val cachedReleaseApkSize: Long = 0L,
    val cachedReleasePublishedAt: String = "",
    val cachedReleaseHtmlUrl: String = "",
    val autoLockTimeoutSeconds: Int = 0,
    val hideInRecentsEnabled: Boolean = false,
    val dueDateNotificationsEnabled: Boolean = true,
    val backupScheduleIntervalDays: Int = 7,
    val autoBackupFolderUri: String = "",
    val activeBusinessId: Long = 1L,
    val thermalPrinterWidthMm: Int = 58,
    val businessLogoPath: String = "",
    val signatureImagePath: String = "",
    val invoiceBankDetails: String = "",
    val invoiceTerms: String = "",
    val invoicePrefix: String = "INV",
    val invoiceResetByFinancialYear: Boolean = true
) {
    val isPinEnabled: Boolean get() = pinHash.isNotBlank() && pinSalt.isNotBlank()
    val isAppLockEnabled: Boolean get() = isPinEnabled || biometricEnabled
    val animationPreferences: AnimationPreferences
        get() = AnimationPreferences(
            animationsEnabled = animationsEnabled,
            style = animationStyle,
            speed = animationSpeed,
            reduceMotion = reduceMotionEnabled
        )
}

private val Context.khataProDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "khatapro_settings"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val BUSINESS_NAME = stringPreferencesKey("business_name")
        val OWNER_NAME = stringPreferencesKey("owner_name")
        val BUSINESS_PHONE = stringPreferencesKey("business_phone")
        val BUSINESS_ADDRESS = stringPreferencesKey("business_address")
        val BUSINESS_GSTIN = stringPreferencesKey("business_gstin")
        val MERCHANT_UPI_ID = stringPreferencesKey("merchant_upi_id")
        val CUSTOM_QR_IMAGE_PATH = stringPreferencesKey("custom_qr_image_path")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val ANIMATION_STYLE = stringPreferencesKey("animation_style")
        val ANIMATION_SPEED = stringPreferencesKey("animation_speed")
        val REDUCE_MOTION_ENABLED = booleanPreferencesKey("reduce_motion_enabled")
        val PIN_HASH = stringPreferencesKey("pin_hash")
        val PIN_SALT = stringPreferencesKey("pin_salt")
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_AUTO_BACKUP = longPreferencesKey("last_auto_backup")
        val AUTO_SMS_ON_PAYMENT = booleanPreferencesKey("auto_sms_on_payment")
        val AUTO_WHATSAPP_ON_PAYMENT = booleanPreferencesKey("auto_whatsapp_on_payment")
        val CUSTOM_REMINDER_TEMPLATE = stringPreferencesKey("custom_reminder_template")
        val CUSTOM_RECEIPT_TEMPLATE = stringPreferencesKey("custom_receipt_template")
        val LAST_UPDATE_CHECK_MILLIS = longPreferencesKey("last_update_check_millis")
        val LAST_NOTIFIED_UPDATE_TAG = stringPreferencesKey("last_notified_update_tag")
        val CACHED_RELEASE_TAG = stringPreferencesKey("cached_release_tag")
        val CACHED_RELEASE_NAME = stringPreferencesKey("cached_release_name")
        val CACHED_RELEASE_NOTES = stringPreferencesKey("cached_release_notes")
        val CACHED_RELEASE_APK_NAME = stringPreferencesKey("cached_release_apk_name")
        val CACHED_RELEASE_APK_URL = stringPreferencesKey("cached_release_apk_url")
        val CACHED_RELEASE_APK_SIZE = longPreferencesKey("cached_release_apk_size")
        val CACHED_RELEASE_PUBLISHED_AT = stringPreferencesKey("cached_release_published_at")
        val CACHED_RELEASE_HTML_URL = stringPreferencesKey("cached_release_html_url")
        val AUTO_LOCK_TIMEOUT_SECONDS = intPreferencesKey("auto_lock_timeout_seconds")
        val HIDE_IN_RECENTS_ENABLED = booleanPreferencesKey("hide_in_recents_enabled")
        val DUE_DATE_NOTIFICATIONS_ENABLED = booleanPreferencesKey("due_date_notifications_enabled")
        val BACKUP_SCHEDULE_INTERVAL_DAYS = intPreferencesKey("backup_schedule_interval_days")
        val AUTO_BACKUP_FOLDER_URI = stringPreferencesKey("auto_backup_folder_uri")
        val ACTIVE_BUSINESS_ID = longPreferencesKey("active_business_id")
        val THERMAL_PRINTER_WIDTH_MM = intPreferencesKey("thermal_printer_width_mm")
        val BUSINESS_LOGO_PATH = stringPreferencesKey("business_logo_path")
        val SIGNATURE_IMAGE_PATH = stringPreferencesKey("signature_image_path")
        val INVOICE_BANK_DETAILS = stringPreferencesKey("invoice_bank_details")
        val INVOICE_TERMS = stringPreferencesKey("invoice_terms")
        val INVOICE_PREFIX = stringPreferencesKey("invoice_prefix")
        val INVOICE_RESET_BY_FY = booleanPreferencesKey("invoice_reset_by_fy")
    }

    val settingsFlow: Flow<AppSettings> = context.khataProDataStore.data.map { prefs ->
        AppSettings(
            businessName = prefs[Keys.BUSINESS_NAME] ?: "My Business",
            ownerName = prefs[Keys.OWNER_NAME] ?: "",
            businessPhone = prefs[Keys.BUSINESS_PHONE] ?: "",
            businessAddress = prefs[Keys.BUSINESS_ADDRESS] ?: "",
            businessGstin = prefs[Keys.BUSINESS_GSTIN] ?: "",
            merchantUpiId = prefs[Keys.MERCHANT_UPI_ID] ?: "",
            customQrImagePath = prefs[Keys.CUSTOM_QR_IMAGE_PATH] ?: "",
            language = prefs[Keys.LANGUAGE]?.let {
                runCatching { AppLanguage.valueOf(it) }.getOrNull()
            } ?: AppLanguage.ENGLISH,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrNull()
            } ?: ThemeMode.SYSTEM,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            animationStyle = prefs[Keys.ANIMATION_STYLE]?.let {
                runCatching { AnimationStyle.valueOf(it) }.getOrNull()
            } ?: AnimationStyle.SLIDE,
            animationSpeed = prefs[Keys.ANIMATION_SPEED]?.let {
                runCatching { AnimationSpeed.valueOf(it) }.getOrNull()
            } ?: AnimationSpeed.NORMAL,
            reduceMotionEnabled = prefs[Keys.REDUCE_MOTION_ENABLED] ?: false,
            pinHash = prefs[Keys.PIN_HASH] ?: "",
            pinSalt = prefs[Keys.PIN_SALT] ?: "",
            biometricEnabled = prefs[Keys.BIOMETRIC_ENABLED] ?: false,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastAutoBackupMillis = prefs[Keys.LAST_AUTO_BACKUP] ?: 0L,
            autoSmsOnPaymentEnabled = prefs[Keys.AUTO_SMS_ON_PAYMENT] ?: true,
            autoWhatsAppOnPaymentEnabled = prefs[Keys.AUTO_WHATSAPP_ON_PAYMENT] ?: true,
            customReminderTemplate = prefs[Keys.CUSTOM_REMINDER_TEMPLATE] ?: "",
            customReceiptTemplate = prefs[Keys.CUSTOM_RECEIPT_TEMPLATE] ?: "",
            lastUpdateCheckMillis = prefs[Keys.LAST_UPDATE_CHECK_MILLIS] ?: 0L,
            lastNotifiedUpdateTag = prefs[Keys.LAST_NOTIFIED_UPDATE_TAG] ?: "",
            cachedReleaseTag = prefs[Keys.CACHED_RELEASE_TAG] ?: "",
            cachedReleaseName = prefs[Keys.CACHED_RELEASE_NAME] ?: "",
            cachedReleaseNotes = prefs[Keys.CACHED_RELEASE_NOTES] ?: "",
            cachedReleaseApkName = prefs[Keys.CACHED_RELEASE_APK_NAME] ?: "",
            cachedReleaseApkUrl = prefs[Keys.CACHED_RELEASE_APK_URL] ?: "",
            cachedReleaseApkSize = prefs[Keys.CACHED_RELEASE_APK_SIZE] ?: 0L,
            cachedReleasePublishedAt = prefs[Keys.CACHED_RELEASE_PUBLISHED_AT] ?: "",
            cachedReleaseHtmlUrl = prefs[Keys.CACHED_RELEASE_HTML_URL] ?: "",
            autoLockTimeoutSeconds = prefs[Keys.AUTO_LOCK_TIMEOUT_SECONDS] ?: 0,
            hideInRecentsEnabled = prefs[Keys.HIDE_IN_RECENTS_ENABLED] ?: false,
            dueDateNotificationsEnabled = prefs[Keys.DUE_DATE_NOTIFICATIONS_ENABLED] ?: true,
            backupScheduleIntervalDays = prefs[Keys.BACKUP_SCHEDULE_INTERVAL_DAYS] ?: 7,
            autoBackupFolderUri = prefs[Keys.AUTO_BACKUP_FOLDER_URI] ?: "",
            activeBusinessId = prefs[Keys.ACTIVE_BUSINESS_ID] ?: 1L,
            thermalPrinterWidthMm = prefs[Keys.THERMAL_PRINTER_WIDTH_MM] ?: 58,
            businessLogoPath = prefs[Keys.BUSINESS_LOGO_PATH] ?: "",
            signatureImagePath = prefs[Keys.SIGNATURE_IMAGE_PATH] ?: "",
            invoiceBankDetails = prefs[Keys.INVOICE_BANK_DETAILS] ?: "",
            invoiceTerms = prefs[Keys.INVOICE_TERMS] ?: "",
            invoicePrefix = prefs[Keys.INVOICE_PREFIX]?.ifBlank { "INV" } ?: "INV",
            invoiceResetByFinancialYear = prefs[Keys.INVOICE_RESET_BY_FY] ?: true
        )
    }

    suspend fun updateBusinessProfile(
        businessName: String,
        ownerName: String,
        phone: String,
        address: String,
        gstin: String,
        merchantUpiId: String
    ) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.BUSINESS_NAME] = businessName.trim().ifBlank { "My Business" }
            prefs[Keys.OWNER_NAME] = ownerName.trim()
            prefs[Keys.BUSINESS_PHONE] = phone.trim()
            prefs[Keys.BUSINESS_ADDRESS] = address.trim()
            prefs[Keys.BUSINESS_GSTIN] = gstin.trim().uppercase()
            prefs[Keys.MERCHANT_UPI_ID] = merchantUpiId.trim()
        }
    }

    suspend fun updateMerchantUpiId(upiId: String) {
        context.khataProDataStore.edit { it[Keys.MERCHANT_UPI_ID] = upiId.trim() }
    }

    suspend fun updateCustomQrAndUpi(
        qrImagePath: String,
        detectedUpiId: String? = null,
        detectedMerchantName: String? = null
    ) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_QR_IMAGE_PATH] = qrImagePath
            if (!detectedUpiId.isNullOrBlank()) {
                prefs[Keys.MERCHANT_UPI_ID] = detectedUpiId.trim()
            }
            val currentName = prefs[Keys.BUSINESS_NAME] ?: "My Business"
            if (!detectedMerchantName.isNullOrBlank() && (currentName.isBlank() || currentName == "My Business")) {
                prefs[Keys.BUSINESS_NAME] = detectedMerchantName.trim()
            }
        }
    }

    suspend fun clearCustomQrImage() {
        context.khataProDataStore.edit { it.remove(Keys.CUSTOM_QR_IMAGE_PATH) }
    }

    suspend fun updateLanguage(language: AppLanguage) {
        context.khataProDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun updateThemeMode(themeMode: ThemeMode) {
        context.khataProDataStore.edit { it[Keys.THEME_MODE] = themeMode.name }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.ANIMATIONS_ENABLED] = enabled }
    }

    suspend fun updateAnimationStyle(style: AnimationStyle) {
        context.khataProDataStore.edit { it[Keys.ANIMATION_STYLE] = style.name }
    }

    suspend fun updateAnimationSpeed(speed: AnimationSpeed) {
        context.khataProDataStore.edit { it[Keys.ANIMATION_SPEED] = speed.name }
    }

    suspend fun setReduceMotionEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.REDUCE_MOTION_ENABLED] = enabled }
    }

    suspend fun setPinHash(hash: String, salt: String) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.PIN_HASH] = hash
            prefs[Keys.PIN_SALT] = salt
        }
    }

    suspend fun clearPin() {
        context.khataProDataStore.edit { prefs ->
            prefs.remove(Keys.PIN_HASH)
            prefs.remove(Keys.PIN_SALT)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.BIOMETRIC_ENABLED] = enabled }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setAutoSmsOnPaymentEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.AUTO_SMS_ON_PAYMENT] = enabled }
    }

    suspend fun setAutoWhatsAppOnPaymentEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.AUTO_WHATSAPP_ON_PAYMENT] = enabled }
    }

    suspend fun recordAutoBackupTimestamp(millis: Long) {
        context.khataProDataStore.edit { it[Keys.LAST_AUTO_BACKUP] = millis }
    }

    suspend fun updateMessageTemplates(reminder: String, receipt: String) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.CUSTOM_REMINDER_TEMPLATE] = reminder.trim()
            prefs[Keys.CUSTOM_RECEIPT_TEMPLATE] = receipt.trim()
        }
    }

    suspend fun recordUpdateCheck(
        checkedAtMillis: Long,
        tagName: String? = null,
        releaseName: String? = null,
        releaseNotes: String? = null,
        apkAssetName: String? = null,
        apkDownloadUrl: String? = null,
        apkSizeBytes: Long? = null,
        publishedAt: String? = null,
        htmlUrl: String? = null
    ) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.LAST_UPDATE_CHECK_MILLIS] = checkedAtMillis
            if (tagName != null) {
                prefs[Keys.CACHED_RELEASE_TAG] = tagName
                prefs[Keys.CACHED_RELEASE_NAME] = releaseName.orEmpty()
                prefs[Keys.CACHED_RELEASE_NOTES] = releaseNotes.orEmpty()
                prefs[Keys.CACHED_RELEASE_APK_NAME] = apkAssetName.orEmpty()
                prefs[Keys.CACHED_RELEASE_APK_URL] = apkDownloadUrl.orEmpty()
                prefs[Keys.CACHED_RELEASE_APK_SIZE] = apkSizeBytes ?: 0L
                prefs[Keys.CACHED_RELEASE_PUBLISHED_AT] = publishedAt.orEmpty()
                prefs[Keys.CACHED_RELEASE_HTML_URL] = htmlUrl.orEmpty()
            }
        }
    }

    suspend fun recordNotifiedUpdateTag(tagName: String) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.LAST_NOTIFIED_UPDATE_TAG] = tagName.trim()
        }
    }

    /** Clears update-check cache/state for deterministic test setup and reset flows. */
    suspend fun clearUpdateCheckState() {
        context.khataProDataStore.edit { prefs ->
            prefs.remove(Keys.LAST_UPDATE_CHECK_MILLIS)
            prefs.remove(Keys.LAST_NOTIFIED_UPDATE_TAG)
            prefs.remove(Keys.CACHED_RELEASE_TAG)
            prefs.remove(Keys.CACHED_RELEASE_NAME)
            prefs.remove(Keys.CACHED_RELEASE_NOTES)
            prefs.remove(Keys.CACHED_RELEASE_APK_NAME)
            prefs.remove(Keys.CACHED_RELEASE_APK_URL)
            prefs.remove(Keys.CACHED_RELEASE_APK_SIZE)
            prefs.remove(Keys.CACHED_RELEASE_PUBLISHED_AT)
            prefs.remove(Keys.CACHED_RELEASE_HTML_URL)
        }
    }

    suspend fun setAutoLockTimeoutSeconds(seconds: Int) {
        context.khataProDataStore.edit { it[Keys.AUTO_LOCK_TIMEOUT_SECONDS] = seconds.coerceAtLeast(0) }
    }

    suspend fun setHideInRecentsEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.HIDE_IN_RECENTS_ENABLED] = enabled }
    }

    suspend fun setDueDateNotificationsEnabled(enabled: Boolean) {
        context.khataProDataStore.edit { it[Keys.DUE_DATE_NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setBackupScheduleIntervalDays(days: Int) {
        context.khataProDataStore.edit { it[Keys.BACKUP_SCHEDULE_INTERVAL_DAYS] = days.coerceAtLeast(0) }
    }

    suspend fun setAutoBackupFolderUri(uri: String) {
        context.khataProDataStore.edit { it[Keys.AUTO_BACKUP_FOLDER_URI] = uri }
    }

    suspend fun setActiveBusinessId(id: Long) {
        context.khataProDataStore.edit { it[Keys.ACTIVE_BUSINESS_ID] = id.coerceAtLeast(1L) }
    }

    suspend fun setThermalPrinterWidthMm(widthMm: Int) {
        context.khataProDataStore.edit { it[Keys.THERMAL_PRINTER_WIDTH_MM] = if (widthMm >= 80) 80 else 58 }
    }

    suspend fun updateInvoiceBranding(
        bankDetails: String,
        terms: String,
        prefix: String,
        resetByFinancialYear: Boolean
    ) {
        context.khataProDataStore.edit { prefs ->
            prefs[Keys.INVOICE_BANK_DETAILS] = bankDetails.trim()
            prefs[Keys.INVOICE_TERMS] = terms.trim()
            prefs[Keys.INVOICE_PREFIX] = prefix.trim().uppercase().filter { it.isLetterOrDigit() || it == '-' }.ifBlank { "INV" }.take(10)
            prefs[Keys.INVOICE_RESET_BY_FY] = resetByFinancialYear
        }
    }

    suspend fun setBusinessLogoPath(path: String) {
        context.khataProDataStore.edit {
            if (path.isBlank()) it.remove(Keys.BUSINESS_LOGO_PATH) else it[Keys.BUSINESS_LOGO_PATH] = path
        }
    }

    suspend fun setSignatureImagePath(path: String) {
        context.khataProDataStore.edit {
            if (path.isBlank()) it.remove(Keys.SIGNATURE_IMAGE_PATH) else it[Keys.SIGNATURE_IMAGE_PATH] = path
        }
    }
}

