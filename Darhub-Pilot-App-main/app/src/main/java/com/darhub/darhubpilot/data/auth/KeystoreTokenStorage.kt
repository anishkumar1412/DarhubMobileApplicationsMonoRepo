package com.darhub.darhubpilot.data.auth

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
 * Stores the tokens in SharedPreferences, encrypted with an AES-256-GCM key that lives in the
 * Android Keystore (hardware-backed where available) and never leaves it. The stored values are
 * excluded from cloud backup / device transfer (see backup_rules.xml, data_extraction_rules.xml).
 *
 * If a value cannot be decrypted (e.g. the key was invalidated by a lock-screen change or the
 * prefs were restored on another device) the session is simply treated as gone and the pilot signs in again.
 */
class KeystoreTokenStorage(context: Context) : TokenStorage {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // The HTTP interceptor reads the token on every request; decrypting from the Keystore each time would be wasteful.
    // The cache only ever holds what is on disk: save() and clear() update both together.
    private var cache: StoredTokens? = null
    private var cacheLoaded = false

    @Synchronized
    override fun load(): StoredTokens? {
        if (cacheLoaded) return cache
        cache = readFromDisk()
        cacheLoaded = true
        return cache
    }

    private fun readFromDisk(): StoredTokens? {
        val access = prefs.getString(KEY_ACCESS, null)?.let(::decrypt)
        val refresh = prefs.getString(KEY_REFRESH, null)?.let(::decrypt)
        if (access.isNullOrEmpty() || refresh.isNullOrEmpty()) {
            if (prefs.contains(KEY_ACCESS) || prefs.contains(KEY_REFRESH)) {
                prefs.edit().clear().commit() // half-written or undecryptable
            }
            return null
        }
        return StoredTokens(access, refresh)
    }

    @Synchronized
    override fun save(tokens: StoredTokens) {
        prefs.edit()
            .putString(KEY_ACCESS, encrypt(tokens.accessToken))
            .putString(KEY_REFRESH, encrypt(tokens.refreshToken))
            .commit() // synchronous: a rotated refresh token must be on disk before the old one is forgotten
        cache = tokens
        cacheLoaded = true
    }

    @Synchronized
    override fun clear() {
        prefs.edit().clear().commit()
        cache = null
        cacheLoaded = true
    }

    // --- AES-GCM with a Keystore-held key ---

    private fun secretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, secretKey()) }
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP) // 12-byte IV, then ciphertext+tag
    }

    private fun decrypt(encoded: String): String? = try {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val iv = bytes.copyOfRange(0, GCM_IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMATION)
            .apply { init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv)) }
        String(cipher.doFinal(bytes.copyOfRange(GCM_IV_BYTES, bytes.size)), Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val PREFS_NAME = "pilot_auth"
        const val KEY_ACCESS = "access"
        const val KEY_REFRESH = "refresh"
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "darhub_pilot_token_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_IV_BYTES = 12
        const val GCM_TAG_BITS = 128
    }
}
