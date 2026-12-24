package com.ljj.PocketBench.ai

enum class AiProvider(
    val displayName: String,
    val prefKey: String,
    val endpoint: String,
    val defaultModel: String,
) {
    DEEPSEEK(
        displayName = "DeepSeek",
        prefKey = "api_key_deepseek",
        endpoint = "https://api.deepseek.com/chat/completions",
        defaultModel = "deepseek-chat",
    ),
    GPT(
        displayName = "GPT",
        prefKey = "api_key_gpt",
        endpoint = "https://api.openai.com/v1/chat/completions",
        defaultModel = "gpt-4o-mini",
    ),
}
