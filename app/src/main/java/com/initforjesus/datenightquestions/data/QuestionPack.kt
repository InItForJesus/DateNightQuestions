package com.initforjesus.datenightquestions.data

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

/** One question ready to show, with its category and source resolved. */
data class Question(
    val text: String,
    val category: String,
    val sourceName: String,
    val sourceUrl: String?,
)

private val packJson = Json { ignoreUnknownKeys = true }

fun parseQuestionPack(json: String): QuestionPack = packJson.decodeFromString(json)

/**
 * Flattens a pack into a list of questions. Blank questions and exact duplicates are dropped,
 * and a source that isn't listed in [QuestionPack.sources] falls back to its ID as its name.
 */
fun QuestionPack.toQuestions(): List<Question> {
    val sourcesById = sources.associateBy { it.id }
    return data.flatMap { source ->
        val info = sourcesById[source.sourceId]
        val name = info?.name?.takeIf { it.isNotBlank() } ?: source.sourceId
        source.categories.flatMap { category ->
            category.questions
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .map { Question(it, category.category, name, info?.url) }
        }
    }.distinctBy { it.text }
}
