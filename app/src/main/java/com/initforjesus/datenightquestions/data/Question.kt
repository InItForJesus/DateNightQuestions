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
)
