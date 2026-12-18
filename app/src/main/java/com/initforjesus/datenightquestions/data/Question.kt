package com.initforjesus.datenightquestions.data

/** One question ready to show, with its source resolved. Room fills it from a join query. */
data class Question(
    val id: Long,
    val text: String,
    val category: String,
    val sourceName: String?,
    val sourceUrl: String?,
    /** When the question was last marked answered, in epoch milliseconds, or null if never. */
    val lastAnsweredAt: Long?,
    /** How many times in a row it was skipped since it was last answered. */
    val skipCount: Int = 0,
    /** True for questions the user wrote. */
    val isCustom: Boolean = false,
    val isFavorite: Boolean = false,
    /** The source's ID, or null for questions the user wrote. */
    val sourceId: String? = null,
)
