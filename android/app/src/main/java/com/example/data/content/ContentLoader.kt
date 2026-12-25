package com.example.data.content

import android.content.Context
import com.example.Features
import com.example.data.db.dao.LearningDao
import com.example.data.db.entity.ContentItemEntity
import com.example.engine.config.ItemFormat
import com.example.engine.config.ItemKind
import com.example.engine.config.Lang
import com.example.engine.config.Subject
import com.example.engine.selection.EngineContentItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class TopicInfo(
    val code: String,
    val subject: String,
    val nameEn: String,
    val nameHi: String
)

class ContentLoader(
    private val context: Context,
    private val learningDao: LearningDao
) {
    @Volatile
    private var topicsCache: List<TopicInfo>? = null

    fun loadTopics(): List<TopicInfo> {
        topicsCache?.let { return it }
        val result = runCatching {
            val raw = context.assets.open("content/topics.json").bufferedReader().use { it.readText() }
            val arr = JSONObject(raw).getJSONArray("topics")
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                TopicInfo(
                    code = o.getString("code"),
                    subject = o.getString("subject"),
                    nameEn = o.getString("nameEn"),
                    nameHi = o.getString("nameHi")
                )
            }
        }.getOrDefault(emptyList())
        topicsCache = result
        return result
    }

    suspend fun ensurePackLoaded(): Int = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.assets.open("content/pack.json").bufferedReader().use { it.readText() }
        }.getOrNull() ?: return@withContext 0

        val root = JSONObject(raw)
        val packVersion = root.optInt("packVersion", 1)
        val currentVersion = learningDao.getMaxPackVersion() ?: 0
        val currentCount = learningDao.getContentCount()
        if (currentCount > 0 && currentVersion >= packVersion) {
            return@withContext currentCount
        }

        val arr = root.getJSONArray("items")
        val batch = ArrayList<ContentItemEntity>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            if (!Features.shows(o.getString("kind"), o.getString("lang"))) continue
            val opts = o.optJSONArray("options")?.toString() ?: "[]"
            batch.add(
                ContentItemEntity(
                    id = o.getString("id"),
                    kind = o.getString("kind"),
                    format = o.getString("format"),
                    subject = o.getString("subject"),
                    classLevel = o.getInt("class"),
                    lang = o.getString("lang"),
                    topic = o.getString("topic"),
                    difficulty = o.getInt("difficulty"),
                    prompt = o.optString("prompt", ""),
                    ttsText = if (o.has("ttsText") && !o.isNull("ttsText")) o.getString("ttsText") else null,
                    optionsJson = opts,
                    answer = o.optString("answer", ""),
                    hint = if (o.has("hint") && !o.isNull("hint")) o.getString("hint") else null,
                    explanation = if (o.has("explanation") && !o.isNull("explanation")) o.getString("explanation") else null,
                    speakable = o.optBoolean("speakable", false),
                    reviewed = o.optBoolean("reviewed", false),
                    text = if (o.has("text") && !o.isNull("text")) o.getString("text") else null,
                    source = o.optString("source", "draft-agent"),
                    packVersion = packVersion
                )
            )
        }
        if (currentVersion < packVersion) {
            learningDao.deleteAllContent()
        }
        batch.chunked(500).forEach { chunk ->
            learningDao.upsertContentAll(chunk)
        }
        batch.size
    }
}

fun ContentItemEntity.toEngineItem(): EngineContentItem {
    val optsArr = runCatching { JSONArray(optionsJson) }.getOrNull()
    val options = if (optsArr != null) List(optsArr.length()) { optsArr.optString(it) } else emptyList()
    return EngineContentItem(
        id = id,
        kind = runCatching { ItemKind.valueOf(kind) }.getOrDefault(ItemKind.QUIZ),
        format = runCatching { ItemFormat.valueOf(format) }.getOrDefault(ItemFormat.MCQ),
        subject = runCatching { Subject.valueOf(subject) }.getOrDefault(Subject.MATHS),
        classLevel = classLevel,
        lang = Lang.fromCode(lang),
        topic = topic,
        difficulty = difficulty,
        prompt = prompt,
        ttsText = ttsText,
        options = options,
        answer = answer,
        hint = hint,
        explanation = explanation,
        speakable = speakable,
        reviewed = reviewed,
        text = text
    )
}
