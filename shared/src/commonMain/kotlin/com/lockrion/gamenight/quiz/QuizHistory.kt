package com.lockrion.gamenight.quiz

import kotlin.random.Random

/** IDs are shared by all languages. Persist only questions actually revealed. */
class QuizHistory(saved: String = "", private val persist: (String) -> Unit = {}) {
    private val seen = saved.split(',').filter { it.isNotBlank() }.toMutableSet()

    fun next(bank: List<QuizQuestion>, random: Random): QuizQuestion {
        require(bank.isNotEmpty())
        var available = bank.filterNot { it.id in seen }
        if (available.isEmpty()) {
            seen.clear()
            available = bank
        }
        val question = available.random(random)
        seen.add(question.id)
        persist(seen.sorted().joinToString(","))
        return question
    }
}
