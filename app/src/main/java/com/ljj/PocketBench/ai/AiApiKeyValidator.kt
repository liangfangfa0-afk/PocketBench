package com.ljj.PocketBench.ai

/**
 * 在保存或发送前校验 API Key 是否符合对应服务商的常见官方格式。
 * 校验只在本机进行，不发起网络请求，也不会记录或输出密钥内容。
 */
object AiApiKeyValidator {
    data class Result(val isValid: Boolean, val message: String? = null)

    private data class Rule(val pattern: Regex, val hint: String)

    private val rules: Map<AiProvider, Rule> = mapOf(
        AiProvider.DEEPSEEK to Rule(
            pattern = Regex("^sk-[A-Za-z0-9]{20,}$"),
            hint = "以 sk- 开头，后接字母或数字",
        ),
        AiProvider.GPT to Rule(
            pattern = Regex("^sk-(?:(?:proj|svcacct|admin)-[A-Za-z0-9_-]{20,}|[A-Za-z0-9]{20,})$"),
            hint = "以 sk- 或 sk-proj- 开头",
        ),
        AiProvider.CLAUDE to Rule(
            pattern = Regex("^sk-ant-(?:api|admin)\\d{2}-[A-Za-z0-9_-]{20,}$"),
            hint = "以 sk-ant-api03- 开头（管理员密钥为 sk-ant-admin01- 开头）",
        ),
        AiProvider.GEMINI to Rule(
            pattern = Regex("^(?:AIza[0-9A-Za-z_-]{30,}|AQ\\.[A-Za-z0-9_-]{20,})$"),
            hint = "以 AIza 开头（Google AI Studio 密钥）",
        ),
        AiProvider.QWEN to Rule(
            pattern = Regex("^sk-[A-Za-z0-9]{20,}$"),
            hint = "以 sk- 开头，后接字母或数字",
        ),
        AiProvider.KIMI to Rule(
            pattern = Regex("^sk-[A-Za-z0-9]{20,}$"),
            hint = "以 sk- 开头，后接字母或数字",
        ),
        AiProvider.ZHIPU to Rule(
            pattern = Regex("^[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}$"),
            hint = "为 id.secret 两段格式，中间用英文句点分隔",
        ),
        AiProvider.GROK to Rule(
            pattern = Regex("^xai-[A-Za-z0-9_-]{20,}$"),
            hint = "以 xai- 开头",
        ),
        AiProvider.OPENROUTER to Rule(
            pattern = Regex("^sk-or-v1-[A-Za-z0-9_-]{20,}$"),
            hint = "以 sk-or-v1- 开头",
        ),
    )

    fun hintFor(provider: AiProvider): String = rules.getValue(provider).hint

    fun validate(provider: AiProvider, rawKey: String): Result {
        val key = rawKey.trim()
        if (key.isEmpty()) {
            return Result(false, "API 密钥格式不正确：内容为空。")
        }
        if (key.length > AiApiKeyStore.MAX_KEY_LENGTH) {
            return Result(false, "API 密钥格式不正确：内容过长。")
        }
        if (key.any { it.isWhitespace() || it.isISOControl() }) {
            return Result(
                false,
                "API 密钥格式不正确：包含空格或换行。请只填写 API Key 本身，不要带 Bearer 前缀或引号。",
            )
        }
        if (key.any { it.code !in 33..126 }) {
            return Result(false, "API 密钥格式不正确：包含非英文或非法字符，请重新复制官方 API Key。")
        }
        val rule = rules.getValue(provider)
        if (!rule.pattern.matches(key)) {
            return Result(
                false,
                "API 密钥格式不正确，与 ${provider.displayName} 官方格式不符：密钥${rule.hint}。请重新复制官方 API Key，避免选错服务商或复制不完整。",
            )
        }
        return Result(true)
    }
}