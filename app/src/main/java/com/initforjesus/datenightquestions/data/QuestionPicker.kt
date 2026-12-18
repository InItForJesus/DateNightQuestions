package com.initforjesus.datenightquestions.data

import kotlin.random.Random

/** How the next question is chosen. */
data class PickRules(
    /**
     * Days before an answered question can come back. Null means answered questions return only
     * once every question has been answered.
     */
    val repeatAfterDays: Int? = null,
    /** Make questions that were skipped more often less likely to come up. */
    val fewerSkipped: Boolean = true,
)

/** Which questions can be drawn at all. */
data class QuestionFilter(
    /** Categories the user turned off. Every category is on unless it is listed here. */
    val hiddenCategories: Set<String> = emptySet(),
    val favoritesOnly: Boolean = false,
) {
    val isActive: Boolean get() = hiddenCategories.isNotEmpty() || favoritesOnly

    fun matches(question: Question): Boolean =
        question.category !in hiddenCategories && (!favoritesOnly || question.isFavorite)
}

fun List<Question>.matching(filter: QuestionFilter): List<Question> = filter(filter::matches)

private const val DAY_MILLIS = 24L * 60 * 60 * 1000

/**
 * Picks the next question, or null when [questions] is empty.
 *
 * - The question just shown ([previous]) is avoided when there is any other choice.
 * - Answered questions are left out until [PickRules.repeatAfterDays] have passed, or, with no
 *   day limit, until every question has been answered. If that leaves nothing, all come back.
 * - With [PickRules.fewerSkipped], a question skipped n times is 1 / (n + 1) as likely.
 */
fun pickQuestion(
    questions: List<Question>,
    previous: Question? = null,
    rules: PickRules = PickRules(),
    now: Long = System.currentTimeMillis(),
    random: Random = Random.Default,
): Question? {
    val candidates = questions.filter { it.id != previous?.id }.ifEmpty { questions }
    val fresh = candidates.filter { question ->
        val answeredAt = question.lastAnsweredAt
        val days = rules.repeatAfterDays
        answeredAt == null || (days != null && now - answeredAt >= days * DAY_MILLIS)
    }
    val pool = fresh.ifEmpty { candidates }
    if (pool.isEmpty()) return null
    if (!rules.fewerSkipped) return pool[random.nextInt(pool.size)]

    val weights = pool.map { 1.0 / (1 + it.skipCount.coerceAtLeast(0)) }
    var target = random.nextDouble() * weights.sum()
    for ((index, weight) in weights.withIndex()) {
        target -= weight
        if (target < 0) return pool[index]
    }
    return pool.last()
}
