package com.initforjesus.datenightquestions.data

import kotlin.random.Random

/**
 * Picks a random question, avoiding the one just shown when there is any other choice.
 * Returns null when [questions] is empty.
 */
fun pickQuestion(
    questions: List<Question>,
    previous: Question? = null,
    random: Random = Random.Default,
): Question? {
    val choices = if (questions.size > 1 && previous != null) questions - previous else questions
    return if (choices.isEmpty()) null else choices[random.nextInt(choices.size)]
}
