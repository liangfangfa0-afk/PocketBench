package com.ljj.PocketBench.ai

import android.content.Context
import org.json.JSONObject
import java.util.Locale

object AppKnowledgeBase {
    data class Answer(
        val title: String,
        val body: String,
        val source: String,
    ) {
        fun format(): String = "【本地信息库】$title\n$body\n\n来源：$source"
    }

    private data class Entry(
        val title: String,
        val keywords: List<String>,
        val answer: String,
        val source: String,
    )

    @Volatile
    private var cachedEntries: List<Entry>? = null

    fun findAnswer(context: Context, question: String): Answer? {
        val normalized = question.lowercase(Locale.ROOT).trim()
        if (normalized.isBlank()) return null
        val entries = runCatching { cachedEntries ?: loadEntries(context).also { cachedEntries = it } }
            .getOrNull()
            ?: return null
        val best = entries
            .map { entry ->
                val score = entry.keywords
                    .filter { keyword -> normalized.contains(keyword.lowercase(Locale.ROOT)) }
                    .sumOf { it.length }
                entry to score
            }
            .maxByOrNull { it.second }
        if (best == null || best.second <= 0) return null
        return Answer(best.first.title, best.first.answer, best.first.source)
    }

    private fun loadEntries(context: Context): List<Entry> {
        val raw = context.applicationContext.assets.open("ai_knowledge.json")
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val versionName = runCatching {
            context.applicationContext.packageManager
                .getPackageInfo(context.applicationContext.packageName, 0)
                .versionName
                .orEmpty()
        }.getOrDefault("")
        val versionCode = runCatching {
            context.applicationContext.packageManager
                .getPackageInfo(context.applicationContext.packageName, 0)
                .longVersionCode
                .toString()
        }.getOrDefault("")
        val array = JSONObject(raw).optJSONArray("entries") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val title = item.optString("title").trim()
                val answer = item.optString("answer").trim()
                if (title.isBlank() || answer.isBlank()) continue
                val keywordsArray = item.optJSONArray("keywords") ?: continue
                val keywords = buildList {
                    for (keywordIndex in 0 until keywordsArray.length()) {
                        val keyword = keywordsArray.optString(keywordIndex).trim()
                        if (keyword.isNotBlank()) add(keyword)
                    }
                }
                if (keywords.isEmpty()) continue
                add(
                    Entry(
                        title = title,
                        keywords = keywords,
                        answer = answer
                            .replace("{{VERSION_NAME}}", versionName)
                            .replace("{{VERSION_CODE}}", versionCode),
                        source = item.optString("source").trim(),
                    ),
                )
            }
        }
    }
}