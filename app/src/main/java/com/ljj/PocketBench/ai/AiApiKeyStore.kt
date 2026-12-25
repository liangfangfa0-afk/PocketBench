package com.ljj.PocketBench.ai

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
 * API Key 只保存在本机，并使用 Android Keystore 中的不可导出 AES-GCM 密钥加密。
 * SharedPreferences 里只写入版本化密文，不保存明文，也不写日志。
 */
object AiApiKeyStore {
    private const val PREFS_NAME = "pocketbench_ai_keys"
    private const val KEY_ALIAS = "pocketbench_ai_master_key_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PAYLOAD_PREFIX = "v1:"
    const val MAX_KEY_LENGTH = 4096

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveKey(context: Context, provider: AiProvider, rawKey: String) {
        val key = rawKey.trim()
        require(key.isNotBlank()) { "API Key 不能为空" }
        require(key.length <= MAX_KEY_LENGTH) { "API Key 过长" }
        val validation = AiApiKeyValidator.validate(provider, key)
        require(validation.isValid) { validation.message ?: "API Key 格式不正确" }
        val encrypted = encrypt(key)
        val saved = prefs(context).edit().putString(provider.prefKey, encrypted).commit()
        check(saved) { "密钥写入失败" }
    }

    fun loadKey(context: Context, provider: AiProvider): String? {
        val stored = runCatching { prefs(context).getString(provider.prefKey, null) }.getOrNull()
            ?: return null
        return runCatching { decrypt(stored) }.getOrNull()?.takeIf { it.isNotBlank() }
    }

    fun hasKey(context: Context, provider: AiProvider): Boolean = loadKey(context, provider) != null

    fun clearKey(context: Context, provider: AiProvider): Boolean =
        runCatching { prefs(context).edit().remove(provider.prefKey).commit() }.getOrDefault(false)

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val payload = ByteArray(1 + iv.size + ciphertext.size)
        payload[0] = iv.size.toByte()
        System.arraycopy(iv, 0, payload, 1, iv.size)
        System.arraycopy(ciphertext, 0, payload, 1 + iv.size, ciphertext.size)
        return PAYLOAD_PREFIX + Base64.encodeToString(payload, Base64.NO_WRAP)
    }

    private fun decrypt(stored: String): String {
        if (!stored.startsWith(PAYLOAD_PREFIX)) return ""
        val payload = Base64.decode(stored.removePrefix(PAYLOAD_PREFIX), Base64.NO_WRAP)
        if (payload.size < 2) return ""
        val ivLength = payload[0].toInt() and 0xFF
        if (ivLength !in 12..16 || payload.size <= 1 + ivLength) return ""
        val iv = payload.copyOfRange(1, 1 + ivLength)
        val ciphertext = payload.copyOfRange(1 + ivLength, payload.size)
        val key = getExistingKey() ?: return ""
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun getExistingKey(): SecretKey? {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
    }

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        getExistingKey()?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }
}
