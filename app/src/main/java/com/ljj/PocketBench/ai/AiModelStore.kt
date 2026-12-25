package com.ljj.PocketBench.ai

import android.content.Context

/**
 * 按服务商保存用户选择的模型 ID。模型名称不是敏感信息，使用普通 SharedPreferences；
 * API Key 仍然只由 AiApiKeyStore 使用 Android Keystore 加密保存。
 */
object AiModelStore {
    private const val PREFS_NAME = "pocketbench_ai_models"
    const val MAX_MODEL_LENGTH = 128

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context, provider: AiProvider): String {
        val saved = runCatching { prefs(context).getString(provider.name, null) }.getOrNull()
            ?.trim()
            .orEmpty()
        return saved.takeIf { it.isNotBlank() && it.length <= MAX_MODEL_LENGTH } ?: provider.defaultModel
    }

    fun save(context: Context, provider: AiProvider, rawModel: String): Boolean {
        val model = rawModel.trim()
        if (model.isBlank() || model.length > MAX_MODEL_LENGTH) return false
        if (model.any { it.isISOControl() }) return false
        return runCatching {
            prefs(context).edit().putString(provider.name, model).commit()
        }.getOrDefault(false)
    }
}