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

private val exportJson = Json {
    prettyPrint = true
    explicitNulls = false
}

fun parseQuestionPack(json: String): QuestionPack = packJson.decodeFromString(json)

fun encodeQuestionPack(pack: QuestionPack): String = exportJson.encodeToString(QuestionPack.serializer(), pack)

/** The source written for the user's own questions, which have none. */
const val MY_QUESTIONS_SOURCE_ID = "my-questions"
const val MY_QUESTIONS_SOURCE_NAME = "My questions"

/**
 * Builds a pack from [questions], grouped by source and then category in the order they first
 * appear. Questions without a source are put under [MY_QUESTIONS_SOURCE_ID].
 */
fun List<Question>.toPack(): QuestionPack {
    val bySource = groupBy { it.sourceId ?: MY_QUESTIONS_SOURCE_ID }
    val sources = bySource.map { (id, questions) ->
        val first = questions.first()
        if (first.sourceId == null) {
            SourceInfo(id, MY_QUESTIONS_SOURCE_NAME, null)
        } else {
            SourceInfo(id, first.sourceName, first.sourceUrl)
        }
    }
    val data = bySource.map { (id, questions) ->
        SourceQuestions(
            sourceId = id,
            categories = questions.groupBy { it.category }.map { (category, inCategory) ->
                CategoryQuestions(category, inCategory.map { it.text })
            },
        )
    }
    return QuestionPack(sources = sources, categories = map { it.category }.distinct(), data = data)
}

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
