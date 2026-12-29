package com.lockrion.gamenight.quiz

import kotlin.test.*
import kotlin.random.Random

class QuizGameTest {
    private fun game(players: Int) = QuizGame(players, (1..60).map {
        QuizQuestion("$it", "Question $it", listOf("A", "B", "C", "D"), 0)
    }, Random(42))

    @Test fun allPlayerCounts() {
        for (n in 1..12) {
            val g = game(n)
            val ids = mutableSetOf<String>()
            repeat(g.totalQuestions) { turn ->
                assertEquals(turn % n + 1, g.currentPlayer)
                assertEquals(turn / n + 1, g.currentRound)
                assertNull(g.question)
                g.startTurn(false)
                val q = g.question!!
                assertTrue(ids.add(q.id))
                assertEquals("A", q.answers[q.correctIndex])
                g.answer(q.correctIndex)
                g.answer(q.correctIndex)
                assertTrue(g.correct)
                g.nextTurn()
            }
            assertEquals(QuizPhase.FINISHED, g.phase)
            assertEquals(List(n) { 60 / n }, g.scores)
            assertTrue(g.standings().all { it.place == 1 })
        }
    }
    @Test fun voiceAndTimeout() {
        val g = game(2)
        g.startTurn(true)
        g.tick(30)
        g.answer(0)
        assertEquals(30, g.remainingSeconds)
        assertEquals(QuizPhase.READING, g.phase)
        g.readingFinished()
        g.tick(29)
        assertEquals(1, g.remainingSeconds)
        g.tick()
        assertEquals(QuizPhase.RESULT, g.phase)
        assertNull(g.selectedAnswer)
        g.answer(g.question!!.correctIndex)
        assertEquals(listOf(0, 0), g.scores)
        g.nextTurn()
        assertEquals(30, g.remainingSeconds)
    }
    @Test fun wrongAnswer() {
        val g = game(1)
        g.startTurn(false)
        g.answer((g.question!!.correctIndex + 1) % 4)
        assertFalse(g.correct)
        assertEquals(listOf(0), g.scores)
    }
    @Test fun invalidPlayerCount() { assertFailsWith<IllegalArgumentException> { game(0) }; assertFailsWith<IllegalArgumentException> { game(13) } }
}
