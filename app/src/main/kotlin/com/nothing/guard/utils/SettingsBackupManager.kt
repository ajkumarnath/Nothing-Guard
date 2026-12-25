package com.nothing.guard.utils

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * v1 encrypted settings-backup engine. This class deliberately does not perform Drive I/O;
 * evidence uploads and their existing Drive folder remain independent.
 *
 * Format: NGSETTINGS backup envelope, AES-256-GCM payload, with the data key wrapped both
 * by an Android Keystore key (same-device recovery) and by a password-derived key
 * (cross-device recovery).
 */
object SettingsBackupManager {
    private const val FORMAT = "NGSETTINGS"
    private const val FORMAT_VERSION = 1
    private const val PROTECTION_PREFS = "nothingguard_protection"
    private const val SAFEZONE_PREFS = "nothingguard_safezone"
    private const val BACKUP_PREFS = "nothingguard_backup_security"
    private const val PASSWORD_BLOB = "recovery_password_blob"
    private const val KEY_ALIAS = "NothingGuard.SettingsBackup.v1"
    private const val KDF_ITERATIONS = 310_000
    private const val KDF_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024
    private const val MIN_GCM_IV_BYTES = 12
    private const val GCM_TAG_BYTES = 16

    // Explicit allowlists prevent runtime state, OAuth state, SIM subscription IDs and
    // active alert state from leaking into portable backups.
    private val protectionKeys = setOf(
        "pocket_armed", "app_theme", "dark_mode", "amoled_mode", "system_font",
        "has_completed_onboarding", "pocket_alarm_ringtone_uri", "charging_alarm_ringtone_uri",
        "sim_alarm_ringtone_uri", "persistent_charging_armed", "one_time_charging_armed",
        "intruder_selfie_armed", "trusted_contacts", "sms_control_armed", "sim_tamper_contact",
        "charging_alarm_delay_seconds", "pocket_arming_delay", "pocket_grace_period",
        "pocket_use_strobe", "pocket_force_volume", "intruder_capture_mode",
        "intruder_video_duration", "debug_logging_enabled", "fake_shutdown_enabled",
        "auto_enable_location_data"
    )
    private val safeZoneKeys = setOf(
        "enabled", "zones", "rule_pause_pocket", "rule_pause_charging", "rule_arm_pocket",
        "rule_arm_charging", "rule_arm_sim", "rule_arm_intruder"
    )

    /** Stores the recovery password encrypted by an app-specific Android Keystore key. */
    @Synchronized
    fun setRecoveryPassword(context: Context, password: CharArray) {
        require(password.size >= 12) { "Recovery password must contain at least 12 characters." }
        val plain = String(password).toByteArray(StandardCharsets.UTF_8)
        try {
            val key = getOrCreateDeviceKey()
            val encrypted = encrypt(key, plain)
            context.applicationContext.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
                .edit().putString(PASSWORD_BLOB, encode(encrypted.iv) + "." + encode(encrypted.bytes))
                .commit().also { check(it) { "Could not securely save the recovery password." } }
        } finally {
            plain.fill(0)
            password.fill('\u0000')
        }
    }

    fun hasRecoveryPassword(context: Context): Boolean =
        !context.applicationContext.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
            .getString(PASSWORD_BLOB, null).isNullOrBlank()

    /** Creates a portable .ngbackup envelope. The password is reused from encrypted local storage. */
    @Synchronized
    fun createEncryptedBackup(context: Context): ByteArray {
        val password = loadRecoveryPassword(context)
            ?: throw IllegalStateException("Set a recovery password before creating a backup.")
        var payload: ByteArray? = null
        var dataKeyBytes: ByteArray? = null
        try {
            val payloadBytes = buildPayload(context).toString().toByteArray(StandardCharsets.UTF_8)
            payload = payloadBytes
            require(payloadBytes.size <= MAX_BACKUP_BYTES / 2) { "Settings payload exceeds the safety limit." }
            val keyBytes = ByteArray(32).also { SecureRandom().nextBytes(it) }
            dataKeyBytes = keyBytes
            val dataKey = SecretKeySpec(keyBytes, "AES")
            val payloadCipher = encrypt(dataKey, payloadBytes)
            val passwordSalt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val passwordKey = derivePasswordKey(password, passwordSalt)
            val passwordWrappedKey = encrypt(passwordKey, keyBytes)
            val deviceWrappedKey = encrypt(getOrCreateDeviceKey(), keyBytes)

            val envelope = JSONObject().apply {
                put("format", FORMAT)
                put("formatVersion", FORMAT_VERSION)
                put("createdAtUtc", System.currentTimeMillis())
                put("cipher", "AES-256-GCM")
                put("kdf", "PBKDF2-HMAC-SHA256")
                put("kdfIterations", KDF_ITERATIONS)
                put("passwordSalt", encode(passwordSalt))
                put("payloadIv", encode(payloadCipher.iv))
                put("payload", encode(payloadCipher.bytes))
                put("passwordKeyIv", encode(passwordWrappedKey.iv))
                put("passwordWrappedKey", encode(passwordWrappedKey.bytes))
                put("deviceKeyIv", encode(deviceWrappedKey.iv))
                put("deviceWrappedKey", encode(deviceWrappedKey.bytes))
            }.toString().toByteArray(StandardCharsets.UTF_8)
            require(envelope.size <= MAX_BACKUP_BYTES) { "Encrypted settings backup exceeds the 10 MB safety limit." }
            return envelope
        } finally {
            payload?.fill(0)
            dataKeyBytes?.fill(0)
            password.fill('\u0000')
        }
    }

    /** Validates and decrypts a backup with the recovery password; safe on a replacement phone. */
    @Synchronized
    fun decryptBackup(backupBytes: ByteArray, recoveryPassword: CharArray): JSONObject {
        try {
            require(backupBytes.isNotEmpty() && backupBytes.size <= MAX_BACKUP_BYTES) {
                "Backup file is empty or exceeds the 10 MB safety limit."
            }
            val envelope = try {
                JSONObject(String(backupBytes, StandardCharsets.UTF_8))
            } catch (_: Exception) {
                throw IllegalArgumentException("Backup file is malformed or corrupted.")
            }
            require(envelope.optString("format") == FORMAT) { "This is not a Nothing Guard settings backup." }
            require(envelope.optInt("formatVersion", -1) == FORMAT_VERSION) { "Unsupported backup version." }
            require(envelope.optString("cipher") == "AES-256-GCM") { "Unsupported backup encryption." }
            require(envelope.optString("kdf") == "PBKDF2-HMAC-SHA256") { "Unsupported recovery-password protection." }
            require(envelope.optInt("kdfIterations", -1) == KDF_ITERATIONS) { "Unsupported backup key-derivation settings." }

            val salt = decode(envelope.getString("passwordSalt"))
            require(salt.size == 16) { "Backup security metadata is invalid." }
            val keyIv = decode(envelope.getString("passwordKeyIv"))
            val wrappedKey = decode(envelope.getString("passwordWrappedKey"))
            validateGcmFields(keyIv, wrappedKey, "Backup key")
            val payloadIv = decode(envelope.getString("payloadIv"))
            val encryptedPayload = decode(envelope.getString("payload"))
            validateGcmFields(payloadIv, encryptedPayload, "Backup contents")

            val wrappingKey = derivePasswordKey(recoveryPassword, salt)
            val dataKey = try {
                decrypt(wrappingKey, keyIv, wrappedKey)
            } catch (_: Exception) {
                throw IllegalArgumentException("Incorrect recovery password or damaged backup file.")
            }
            require(dataKey.size == 32) { "Backup encryption key is invalid." }
            val clearPayload = try {
                decrypt(SecretKeySpec(dataKey, "AES"), payloadIv, encryptedPayload)
            } catch (_: Exception) {
                throw IllegalArgumentException("Backup integrity verification failed. The file may have been modified or corrupted.")
            } finally {
                dataKey.fill(0)
            }
            try {
                val payload = try {
                    JSONObject(String(clearPayload, StandardCharsets.UTF_8))
                } catch (_: Exception) {
                    throw IllegalArgumentException("Decrypted backup contents are invalid.")
                }
                validatePayload(payload)
                return payload
            } finally {
                clearPayload.fill(0)
            }
        } finally {
            recoveryPassword.fill('\u0000')
        }
    }

    private fun validateGcmFields(iv: ByteArray, encrypted: ByteArray, label: String) {
        require(iv.size == MIN_GCM_IV_BYTES) { "$label security metadata is invalid." }
        require(encrypted.size >= GCM_TAG_BYTES && encrypted.size <= MAX_BACKUP_BYTES) {
            "$label data is truncated or exceeds the safety limit."
        }
    }

    /** Reject unknown schemas, unexpected keys and values that could corrupt preferences. */
    private fun validatePayload(payload: JSONObject) {
        require(payload.optString("format") == FORMAT) { "Backup payload validation failed." }
        require(payload.optInt("schemaVersion", -1) == 1) { "Unsupported settings schema version." }
        val protection = payload.optJSONObject("protection")
            ?: throw IllegalArgumentException("Protection settings section is missing or invalid.")
        val safeZones = payload.optJSONObject("safeZones")
            ?: throw IllegalArgumentException("Safe Zones section is missing or invalid.")
        validateSection(protection, protectionKeys)
        validateSection(safeZones, safeZoneKeys)
        require(protection.length() + safeZones.length() > 0) { "Backup contains no restorable settings." }
    }

    private fun validateSection(section: JSONObject, allowed: Set<String>) {
        val keys = section.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            require(key in allowed) { "Backup contains an unsupported setting: $key" }
            val value = section.get(key)
            require(value is String || value is Boolean || value is Int || value is Long || value is Double || value is JSONArray) {
                "Backup contains an invalid value for $key."
            }
            if (value is JSONArray) {
                require(value.length() <= 500) { "Backup contains too many entries for $key." }
                for (i in 0 until value.length()) require(value.opt(i) is String) {
                    "Backup contains an invalid list value for $key."
                }
            }
            if (value is String) require(value.length <= 100_000) { "Backup setting $key is too large." }
        }
    }

    /** Captures an allowlisted in-memory rollback snapshot before a restore transaction. */
    @Synchronized
    fun captureCurrentSettings(context: Context): JSONObject = buildPayload(context)

    /** Applies only the selected allowlisted categories. Runtime state is never restored. */
    @Synchronized
    fun applyDecryptedSettings(
        context: Context,
        payload: JSONObject,
        includeProtection: Boolean = true,
        includeSafeZones: Boolean = true
    ) {
        require(payload.optString("format") == FORMAT) { "Invalid settings payload." }
        val app = context.applicationContext
        if (includeProtection) {
            val protection = app.getSharedPreferences(PROTECTION_PREFS, Context.MODE_PRIVATE)
            applySection(protection, payload.optJSONObject("protection"), protectionKeys)
        }
        if (includeSafeZones) {
            val safeZones = app.getSharedPreferences(SAFEZONE_PREFS, Context.MODE_PRIVATE)
            applySection(safeZones, payload.optJSONObject("safeZones"), safeZoneKeys)
        }
    }

    private fun buildPayload(context: Context): JSONObject {
        val app = context.applicationContext
        val protection = app.getSharedPreferences(PROTECTION_PREFS, Context.MODE_PRIVATE)
        val safeZones = app.getSharedPreferences(SAFEZONE_PREFS, Context.MODE_PRIVATE)
        return JSONObject().apply {
            put("format", FORMAT)
            put("schemaVersion", 1)
            put("createdAtUtc", System.currentTimeMillis())
            put("appVersion", "3.4.4")
            put("protection", readSection(protection, protectionKeys))
            put("safeZones", readSection(safeZones, safeZoneKeys))
        }
    }

    private fun readSection(prefs: SharedPreferences, keys: Set<String>): JSONObject = JSONObject().apply {
        keys.forEach { key ->
            if (!prefs.contains(key)) return@forEach
            when (val value = prefs.all[key]) {
                is String -> put(key, value)
                is Boolean, is Int, is Long, is Float -> put(key, value)
                is Set<*> -> put(key, JSONArray(value.filterIsInstance<String>()))
            }
        }
    }

    private fun applySection(prefs: SharedPreferences, section: JSONObject?, allowed: Set<String>) {
        if (section == null) return
        val editor = prefs.edit()
        // A selected category is restored as a snapshot: remove allowlisted keys
        // absent from the backup so older local values do not leak through.
        allowed.forEach { key -> if (!section.has(key)) editor.remove(key) }
        val keys = section.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            if (key !in allowed) continue
            val value = section.get(key)
            when (value) {
                is String -> editor.putString(key, value)
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Double -> editor.putFloat(key, value.toFloat())
                is JSONArray -> editor.putStringSet(key, (0 until value.length()).map { value.getString(it) }.toSet())
            }
        }
        check(editor.commit()) { "Could not apply settings section." }
    }

    private data class Ciphertext(val iv: ByteArray, val bytes: ByteArray)

    private fun encrypt(key: SecretKey, clear: ByteArray): Ciphertext {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        return Ciphertext(cipher.iv, cipher.doFinal(clear))
    }

    private fun decrypt(key: SecretKey, iv: ByteArray, encrypted: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(encrypted)
    }

    private fun derivePasswordKey(password: CharArray, salt: ByteArray): SecretKey {
        val spec = PBEKeySpec(password, salt, KDF_ITERATIONS, KDF_BITS)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES").also { bytes.fill(0) }
        } finally {
            spec.clearPassword()
        }
    }

    private fun getOrCreateDeviceKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun loadRecoveryPassword(context: Context): CharArray? {
        val blob = context.applicationContext.getSharedPreferences(BACKUP_PREFS, Context.MODE_PRIVATE)
            .getString(PASSWORD_BLOB, null) ?: return null
        val parts = blob.split('.', limit = 2)
        require(parts.size == 2) { "Stored recovery-password data is invalid." }
        val clear = decrypt(getOrCreateDeviceKey(), decode(parts[0]), decode(parts[1]))
        return try { String(clear, StandardCharsets.UTF_8).toCharArray() } finally { clear.fill(0) }
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(value: String): ByteArray = Base64.decode(value, Base64.NO_WRAP)
}
