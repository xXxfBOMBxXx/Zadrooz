package ir.zadrooz.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Encrypts sensitive local birthday data at rest using Android Keystore AES-256-GCM.
 * Gracefully falls back to plaintext marker ONLY in non-Android JVM environments (e.g. unit tests)
 * or if the device Keystore is unavailable.
 */
object ZadroozCrypto {
    private const val PREFIX = "ENC_V1:"
    private const val KEY_ALIAS = "zadrooz_local_data_key_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    fun encryptIfAvailable(plaintext: String): String {
        return runCatching {
            val key = getOrCreateKey() ?: return plaintext
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
            val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            "$PREFIX$ivB64:$dataB64"
        }.getOrDefault(plaintext)
    }

    fun decryptIfNeeded(raw: String): String {
        if (!raw.startsWith(PREFIX)) return raw
        val parts = raw.removePrefix(PREFIX).split(":", limit = 2)
        if (parts.size != 2) throw IllegalArgumentException("Corrupted encrypted storage format")
        val key = getOrCreateKey() ?: throw IllegalStateException("Keystore unavailable to decrypt data")
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        return String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey? {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }
}

data class GoogleAccountProfile(
    val email: String,
    val displayName: String,
    val photoUrl: String? = null
)

class AccountPreferences(context: Context) {
    private val prefs = context.getSharedPreferences("zadrooz_account_prefs", Context.MODE_PRIVATE)

    fun saveAccount(profile: GoogleAccountProfile) {
        prefs.edit()
            .putString(KEY_EMAIL, profile.email)
            .putString(KEY_NAME, profile.displayName)
            .putString(KEY_PHOTO, profile.photoUrl)
            .apply()
    }

    fun loadAccount(): GoogleAccountProfile? {
        val email = prefs.getString(KEY_EMAIL, null) ?: return null
        val name = prefs.getString(KEY_NAME, null).orEmpty().ifBlank { email }
        val photo = prefs.getString(KEY_PHOTO, null)
        return GoogleAccountProfile(email = email, displayName = name, photoUrl = photo)
    }

    fun clearAccount() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_EMAIL = "email"
        const val KEY_NAME = "display_name"
        const val KEY_PHOTO = "photo_url"
    }
}
