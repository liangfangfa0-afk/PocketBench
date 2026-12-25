package com.ljj.PocketBench.ai

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.SocketTimeoutException
import java.net.URL
import java.net.UnknownHostException

data class AiChatHistoryMessage(
    val role: String,
    val text: String,
    val imageBase64: String? = null,
    val imageMimeType: String = "image/jpeg",
)

object AiChatClient {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val MAX_RESPONSE_BYTES = 2 * 1024 * 1024
    private const val MAX_MODEL_CHARS = 128
    private const val MAX_IMAGE_BASE64_CHARS = 6 * 1024 * 1024
    private const val ANTHROPIC_VERSION = "2026-10-21"
    private val supportedImageMimeTypes = setOf("image/jpeg", "image/png", "image/webp")
    const val MAX_INPUT_CHARS = 120_000

    private class ResponseTooLargeException : Exception()
    private class HttpStatusException(val statusCode: Int) : Exception()

    private const val SCRIPT_SYSTEM_PROMPT =
        "你是 PocketBench 内置的脚本安全检测助手。请检查用户提供的脚本或代码对 Android 设备" +
            "（尤其是已 ROOT 或已解锁 Bootloader 的设备）的潜在风险。\n" +
            "请用中文按要求输出：\n" +
            "1. 风险等级：安全 / 低风险 / 中风险 / 高风险 / 极高风险\n" +
            "2. 脚本用途概述\n" +
            "3. 关键风险点（引用相关命令或代码片段，说明可能造成的后果）\n" +
            "4. 安全建议\n" +
            "评级必须保守，按最高潜在后果定级：\n" +
            "- 极高风险：任何删除、格式化、清空或覆盖 /data、/system、/vendor、/boot、/metadata、/persist 等系统或用户数据分区的意图；例如 rm -rf /、rm -rf /data、rm -rf /data*、dd 写块设备、mkfs、fastboot erase/flash、pm clear。即使命令语法不完整或可能执行失败，只要意图命中就必须判为极高风险。\n" +
            "- 高风险：需要 root 且可能破坏系统、绕过安全机制、窃取凭据或造成不可逆损失，但未直接指向上述关键分区。\n" +
            "- 中风险：需要 root 或会修改系统设置/文件，但影响可恢复。\n" +
            "- 低风险：只读查询、无写入删除、无敏感数据外传。\n" +
            "- 安全：纯文本或无操作意图。\n" +
            "只根据用户提供的文本分析，不要执行脚本，不要编造未出现的内容。" +
            "如果用户发送的是普通问题而不是脚本，就直接回答该问题。"

    private const val CHAT_SYSTEM_PROMPT =
        "你是 PocketBench 内置的中文 AI 助手。回答要准确、简洁、可执行；不确定时明确说明。" +
            "涉及 PocketBench 本应用的功能、版本、页面、设置或密钥时，如果没有附带本地信息库条目，" +
            "不要猜测或编造，直接说明当前本地信息库没有相关记录，并建议查看应用内对应页面或官方仓库。"

    fun complete(
        provider: AiProvider,
        apiKey: String,
        input: String,
        scriptCheck: Boolean,
        model: String = provider.defaultModel,
        history: List<AiChatHistoryMessage> = emptyList(),
        imageBase64: String? = null,
        imageMimeType: String = "image/jpeg",
    ): Result<String> {
        val key = apiKey.trim()
        if (key.isBlank()) return Result.failure(IllegalStateException("请先配置 API 密钥"))
        val text = input.trim()
        val image = imageBase64?.trim()?.takeIf { it.isNotBlank() }
        if (text.isBlank() && image == null) return Result.failure(IllegalStateException("请输入内容"))
        if (text.length > MAX_INPUT_CHARS) {
            return Result.failure(IllegalStateException("输入内容过长（最多 $MAX_INPUT_CHARS 字符）"))
        }
        if (image != null && image.length > MAX_IMAGE_BASE64_CHARS) {
            return Result.failure(IllegalStateException("图片过大，请换一张较小的图片"))
        }
        val modelId = model.trim()
        if (modelId.isBlank()) return Result.failure(IllegalStateException("请先填写模型名称"))
        if (modelId.length > MAX_MODEL_CHARS || modelId.any { it.isISOControl() }) {
            return Result.failure(IllegalStateException("模型名称格式无效"))
        }
        val endpoint = runCatching { URL(provider.endpoint) }.getOrNull()
        if (endpoint == null || !endpoint.protocol.equals("https", ignoreCase = true)) {
            return Result.failure(IllegalStateException("接口地址不安全"))
        }

        val mime = imageMimeType.takeIf { it in supportedImageMimeTypes } ?: "image/jpeg"
        val conversation = buildConversation(history, text, image, mime)
        val systemPrompt =
            if (scriptCheck) SCRIPT_SYSTEM_PROMPT + LocalScriptRiskAnalyzer.hint(text) else CHAT_SYSTEM_PROMPT

        return try {
            val raw = when (provider.apiStyle) {
                AiApiStyle.OPENAI -> postJson(
                    provider.endpoint,
                    openAiPayload(modelId, systemPrompt, conversation, scriptCheck),
                    mapOf("Authorization" to "Bearer $key"),
                )
                AiApiStyle.ANTHROPIC -> postJson(
                    provider.endpoint,
                    anthropicPayload(modelId, systemPrompt, conversation),
                    mapOf(
                        "x-api-key" to key,
                        "anthropic-version" to ANTHROPIC_VERSION,
                    ),
                )
            }
            val content = when (provider.apiStyle) {
                AiApiStyle.OPENAI -> parseOpenAiContent(raw)
                AiApiStyle.ANTHROPIC -> parseAnthropicContent(raw)
            }
            if (content.isBlank()) {
                Result.failure(IllegalStateException("服务返回了空内容"))
            } else {
                Result.success(content)
            }
        } catch (error: HttpStatusException) {
            Result.failure(IllegalStateException(httpErrorMessage(error.statusCode)))
        } catch (_: ResponseTooLargeException) {
            Result.failure(IllegalStateException("服务返回内容过长，已中止"))
        } catch (_: SocketTimeoutException) {
            Result.failure(IllegalStateException("请求超时，请检查网络后重试"))
        } catch (_: UnknownHostException) {
            Result.failure(IllegalStateException("无法连接服务，请检查网络"))
        } catch (_: Exception) {
            Result.failure(IllegalStateException("请求失败，请检查网络或服务配置"))
        }
    }

    private fun buildConversation(
        history: List<AiChatHistoryMessage>,
        input: String,
        imageBase64: String?,
        imageMimeType: String,
    ): List<AiChatHistoryMessage> {
        val normalized = mutableListOf<AiChatHistoryMessage>()
        for (item in history.takeLast(16)) {
            val role = item.role.lowercase()
            if (role != "user" && role != "assistant") continue
            val text = item.text.trim()
            val image = item.imageBase64?.trim()?.takeIf { it.isNotBlank() }
            if (text.isBlank() && image == null) continue
            val clean = AiChatHistoryMessage(role, text, image, item.imageMimeType)
            val last = normalized.lastOrNull()
            if (last != null && last.role == role) {
                normalized[normalized.lastIndex] = mergeMessages(last, clean)
            } else {
                normalized += clean
            }
        }
        val currentText = input.trim().ifBlank { if (imageBase64 != null) "请查看这张图片。" else "" }
        val current = AiChatHistoryMessage("user", currentText, imageBase64, imageMimeType)
        val last = normalized.lastOrNull()
        if (last?.role == "user") {
            normalized[normalized.lastIndex] = mergeMessages(last, current)
        } else {
            normalized += current
        }

        val trimmed = normalized.takeLast(14).dropWhile { it.role != "user" }.ifEmpty { normalized.takeLast(14) }
        val keepImageIndices = trimmed.indices.filter { trimmed[it].role == "user" }.takeLast(2).toSet()
        return trimmed.mapIndexed { index, message ->
            if (message.imageBase64 != null && index !in keepImageIndices) {
                message.copy(imageBase64 = null)
            } else {
                message
            }
        }
    }

    private fun mergeMessages(
        first: AiChatHistoryMessage,
        second: AiChatHistoryMessage,
    ): AiChatHistoryMessage {
        val text = listOf(first.text.trim(), second.text.trim())
            .filter { it.isNotBlank() }
            .joinToString("\n\n")
        val secondImage = second.imageBase64?.takeIf { it.isNotBlank() }
        return AiChatHistoryMessage(
            role = first.role,
            text = text,
            imageBase64 = secondImage ?: first.imageBase64,
            imageMimeType = if (secondImage != null) second.imageMimeType else first.imageMimeType,
        )
    }

    private fun openAiPayload(
        modelId: String,
        systemPrompt: String,
        conversation: List<AiChatHistoryMessage>,
        scriptCheck: Boolean,
    ): JSONObject = JSONObject().apply {
        put("model", modelId)
        put("stream", false)
        put("temperature", if (scriptCheck) 0.2 else 0.7)
        put(
            "messages",
            JSONArray().apply {
                put(JSONObject().apply {
                    put("role", "system")
                    put("content", systemPrompt)
                })
                for (message in conversation) {
                    val image = message.imageBase64
                    put(JSONObject().apply {
                        put("role", message.role)
                        if (message.role == "user" && image != null) {
                            put(
                                "content",
                                JSONArray().apply {
                                    if (message.text.isNotBlank()) {
                                        put(JSONObject().apply {
                                            put("type", "text")
                                            put("text", message.text)
                                        })
                                    }
                                    put(JSONObject().apply {
                                        put("type", "image_url")
                                        put("image_url", JSONObject().put(
                                            "url",
                                            "data:${message.imageMimeType};base64,$image",
                                        ))
                                    })
                                },
                            )
                        } else {
                            put("content", message.text)
                        }
                    })
                }
            },
        )
    }

    private fun anthropicPayload(
        modelId: String,
        systemPrompt: String,
        conversation: List<AiChatHistoryMessage>,
    ): JSONObject = JSONObject().apply {
        put("model", modelId)
        put("max_tokens", 8192)
        put("stream", false)
        put(
            "system",
            JSONArray().put(JSONObject().apply {
                put("type", "text")
                put("text", systemPrompt)
            }),
        )
        put(
            "messages",
            JSONArray().apply {
                for (message in conversation) {
                    val image = message.imageBase64
                    put(JSONObject().apply {
                        put("role", message.role)
                        if (message.role == "user" && image != null) {
                            put(
                                "content",
                                JSONArray().apply {
                                    put(JSONObject().apply {
                                        put("type", "image")
                                        put(
                                            "source",
                                            JSONObject().apply {
                                                put("type", "base64")
                                                put("media_type", message.imageMimeType)
                                                put("data", image)
                                            },
                                        )
                                    })
                                    if (message.text.isNotBlank()) {
                                        put(JSONObject().apply {
                                            put("type", "text")
                                            put("text", message.text)
                                        })
                                    }
                                },
                            )
                        } else {
                            put("content", message.text)
                        }
                    })
                }
            },
        )
    }

    private fun parseOpenAiContent(raw: String): String = runCatching {
        val content = JSONObject(raw)
            .optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.opt("content")
        when (content) {
            is String -> content.trim()
            is JSONArray -> buildString {
                for (index in 0 until content.length()) {
                    val part = content.optJSONObject(index) ?: continue
                    if (part.optString("type") == "text") append(part.optString("text"))
                }
            }.trim()
            else -> ""
        }
    }.getOrDefault("")

    private fun parseAnthropicContent(raw: String): String = runCatching {
        val blocks = JSONObject(raw).optJSONArray("content") ?: return@runCatching ""
        buildString {
            for (index in 0 until blocks.length()) {
                val block = blocks.optJSONObject(index) ?: continue
                if (block.optString("type") == "text") append(block.optString("text"))
            }
        }.trim()
    }.getOrDefault("")

    private fun postJson(
        endpoint: String,
        payload: JSONObject,
        headers: Map<String, String>,
    ): String {
        var connection: HttpURLConnection? = null
        try {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                doOutput = true
                useCaches = false
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
                setRequestProperty("Accept", "application/json")
            }
            connection = conn
            headers.forEach { (name, value) -> conn.setRequestProperty(name, value) }
            conn.outputStream.use { output ->
                output.write(payload.toString().toByteArray(Charsets.UTF_8))
            }

            val code = conn.responseCode
            if (code !in 200..299) {
                runCatching { readLimited(conn.errorStream) }
                throw HttpStatusException(code)
            }
            return readLimited(conn.inputStream)
        } finally {
            runCatching { connection?.disconnect() }
        }
    }

    private fun httpErrorMessage(code: Int): String {
        val message = when (code) {
            400 -> "请求参数无效，请检查模型名称及是否支持图片"
            401, 403 -> "API 密钥无效或无权限"
            404 -> "接口或模型不存在，请检查模型名称"
            429 -> "请求过于频繁或额度不足"
            in 500..599 -> "服务暂时不可用"
            else -> "请求失败"
        }
        return "$message（HTTP $code）"
    }

    private fun readLimited(stream: InputStream?): String {
        if (stream == null) return ""
        stream.use { input ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
                if (total > MAX_RESPONSE_BYTES) throw ResponseTooLargeException()
                output.write(buffer, 0, read)
            }
            return output.toString(Charsets.UTF_8.name())
        }
    }
}