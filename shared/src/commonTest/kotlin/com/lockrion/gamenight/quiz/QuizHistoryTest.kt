package com.lockrion.gamenight.quiz

import kotlin.random.Random
import kotlin.test.*

class QuizHistoryTest {
    @Test fun fullCycleAcrossGamesAndLanguages() {
        var saved = ""
        val seen = mutableSetOf<String>()
        val size = quizQuestions(false).size
        repeat(size) { i ->
            val game = QuizGame(1, quizQuestions(i % 2 == 0), Random(i), QuizHistory(saved) { saved = it })
            game.startTurn(false)
            assertTrue(seen.add(assertNotNull(game.question).id))
        }
        val history = QuizHistory(saved) { saved = it }
        history.next(quizQuestions(false), Random(0))
        assertEquals(1, saved.split(',').size)
    }
    @Test fun updateAddsUnseenQuestions() {
        val bank = quizQuestions(false)
        val history = QuizHistory(bank.dropLast(1).joinToString(",") { it.id })
        assertEquals(bank.last().id, history.next(bank, Random(0)).id)
    }
    @Test fun readyDoesNotConsumeQuestion() {
        var writes = 0
        val game = QuizGame(1, quizQuestions(false), history = QuizHistory { writes++ })
        assertEquals(0, writes)
        game.startTurn(false)
        game.startTurn(false)
        assertEquals(1, writes)
    }
}
