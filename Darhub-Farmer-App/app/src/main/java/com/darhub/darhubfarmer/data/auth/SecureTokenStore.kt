package com.darhub.darhubfarmer.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class StoredTokens(val accessToken: String, val refreshToken: String)

/**
 * Keeps the access/refresh tokens encrypted (AES-256-GCM, key held in the Android Keystore) and out of
 * cloud backup. A value that cannot be decrypted (key invalidated, prefs restored elsewhere) simply
 * means "no session": the farmer signs in again.
 */
class SecureTokenStore private constructor(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private var cache: StoredTokens? = null
    private var cacheLoaded = false

    @Synchronized
    fun load(): StoredTokens? {
        if (cacheLoaded) return cache
        val access = prefs.getString(KEY_ACCESS, null)?.let(::decrypt)
        val refresh = prefs.getString(KEY_REFRESH, null)?.let(::decrypt)
        cache = if (access.isNullOrEmpty() || refresh.isNullOrEmpty()) {
            if (prefs.contains(KEY_ACCESS) || prefs.contains(KEY_REFRESH)) prefs.edit().clear().commit()
            null
        } else StoredTokens(access, refresh)
        cacheLoaded = true
        return cache
    }

    @Synchronized
    fun save(tokens: StoredTokens) {
        prefs.edit()
            .putString(KEY_ACCESS, encrypt(tokens.accessToken))
            .putString(KEY_REFRESH, encrypt(tokens.refreshToken))
            .commit() // synchronous: a renewed refresh token must be on disk before the old one is forgotten
        cache = tokens
        cacheLoaded = true
    }

    @Synchronized
    fun clear() {
        prefs.edit().clear().commit()
        cache = null
        cacheLoaded = true
    }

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
        return Base64.encodeToString(cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String? = try {
        val bytes = Base64.decode(encoded, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, bytes.copyOfRange(0, GCM_IV_BYTES)))
        }
        String(cipher.doFinal(bytes.copyOfRange(GCM_IV_BYTES, bytes.size)), Charsets.UTF_8)
    } catch (_: Exception) {
        null
    }

    companion object {
        @Volatile private var instance: SecureTokenStore? = null

        /** One shared instance, so every SessionManager (there are many) sees the same, current tokens. */
        fun get(context: Context): SecureTokenStore =
            instance ?: synchronized(this) { instance ?: SecureTokenStore(context.applicationContext).also { instance = it } }

        private const val PREFS_NAME = "darhub_auth"
        private const val KEY_ACCESS = "access"
        private const val KEY_REFRESH = "refresh"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "darhub_farmer_token_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
    }
}
