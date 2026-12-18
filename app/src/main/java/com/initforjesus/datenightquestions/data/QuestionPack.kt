package com.initforjesus.datenightquestions.data

import com.initforjesus.datenightquestions.data.db.CategoryEntity
import com.initforjesus.datenightquestions.data.db.QuestionEntity
import com.initforjesus.datenightquestions.data.db.SourceEntity
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The JSON format of a question pack, as stored in assets/initialdata.json. */
@Serializable
data class QuestionPack(
    @SerialName("allowedSources") val sources: List<SourceInfo> = emptyList(),
    @SerialName("allowedCategories") val categories: List<String> = emptyList(),
    @SerialName("data") val data: List<SourceQuestions> = emptyList(),
)

@Serializable
data class SourceInfo(
    @SerialName("sourceID") val id: String,
    @SerialName("sourceName") val name: String? = null,
    @SerialName("sourceURL") val url: String? = null,
)

@Serializable
data class SourceQuestions(
    @SerialName("sourceID") val sourceId: String,
    @SerialName("categories") val categories: List<CategoryQuestions> = emptyList(),
)

@Serializable
data class CategoryQuestions(
    @SerialName("category") val category: String,
    @SerialName("questions") val questions: List<String> = emptyList(),
)

private val packJson = Json { ignoreUnknownKeys = true }

fun parseQuestionPack(json: String): QuestionPack = packJson.decodeFromString(json)

/** The rows a pack adds to the database. */
data class PackSeed(
    val sources: List<SourceEntity>,
    val categories: List<CategoryEntity>,
    val questions: List<QuestionEntity>,
)

/**
 * Turns a pack into database rows. Blank questions and exact duplicates are dropped, a source
 * that isn't listed in [QuestionPack.sources] falls back to its ID as its name, and every
 * category a question uses is created even if [QuestionPack.categories] leaves it out.
 */
fun QuestionPack.toSeed(): PackSeed {
    val listed = sources.associateBy { it.id }
    val sourceRows = (sources.map { it.id } + data.map { it.sourceId }).distinct().map { id ->
        val info = listed[id]
        SourceEntity(id = id, name = info?.name?.takeIf { it.isNotBlank() } ?: id, url = info?.url)
    }
    val questionRows = data.flatMap { source ->
        source.categories.flatMap { category ->
            category.questions
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { QuestionEntity(text = it, category = category.category, sourceId = source.sourceId) }
        }
    }.distinctBy { it.text }
    val categoryRows = (categories + questionRows.map { it.category }).distinct().map { CategoryEntity(it) }
    return PackSeed(sourceRows, categoryRows, questionRows)
}
