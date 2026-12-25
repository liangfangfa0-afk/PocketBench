package com.ljj.PocketBench.ai

enum class AiApiStyle {
    OPENAI,
    ANTHROPIC,
}

enum class AiProvider(
    val displayName: String,
    val prefKey: String,
    val endpoint: String,
    val defaultModel: String,
    val apiStyle: AiApiStyle = AiApiStyle.OPENAI,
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
    CLAUDE(
        displayName = "Claude",
        prefKey = "api_key_claude",
        endpoint = "https://api.anthropic.com/v1/messages",
        defaultModel = "claude-opus-5-5",
        apiStyle = AiApiStyle.ANTHROPIC,
    ),
    GEMINI(
        displayName = "Gemini",
        prefKey = "api_key_gemini",
        endpoint = "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions",
        defaultModel = "gemini-2.5-flash",
    ),
    QWEN(
        displayName = "通义千问",
        prefKey = "api_key_qwen",
        endpoint = "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions",
        defaultModel = "qwen-plus",
    ),
    KIMI(
        displayName = "Kimi",
        prefKey = "api_key_kimi",
        endpoint = "https://api.moonshot.cn/v1/chat/completions",
        defaultModel = "kimi-k2.5",
    ),
    ZHIPU(
        displayName = "智谱 GLM",
        prefKey = "api_key_zhipu",
        endpoint = "https://open.bigmodel.cn/api/paas/v4/chat/completions",
        defaultModel = "glm-4.5-flash",
    ),
    GROK(
        displayName = "Grok",
        prefKey = "api_key_grok",
        endpoint = "https://api.x.ai/v1/chat/completions",
        defaultModel = "grok-4.7",
    ),
    OPENROUTER(
        displayName = "OpenRouter",
        prefKey = "api_key_openrouter",
        endpoint = "https://openrouter.ai/api/v1/chat/completions",
        defaultModel = "openai/gpt-4o-mini",
    ),
}