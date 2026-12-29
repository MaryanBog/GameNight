package com.lockrion.gamenight.quiz

import kotlin.random.Random
import kotlin.test.*

class QuizRegressionTest {
    @Test fun bilingualBank() {
        val ru = quizQuestions(true)
        val en = quizQuestions(false)
        assertTrue(ru.size >= 60)
        assertEquals(ru.map { it.id }, en.map { it.id })
        for (bank in listOf(ru, en)) {
            assertEquals(bank.size, bank.map { it.id }.distinct().size)
            assertEquals(bank.size, bank.map { it.text.trim().lowercase() }.distinct().size)
            for (q in bank) {
                assertEquals(4, q.answers.map { it.trim().lowercase() }.distinct().size)
                assertTrue(q.correctIndex in 0..3)
            }
        }
    }

    @Test fun shufflePreservesCorrectAnswer() {
        for (language in listOf(true, false)) for (q in quizQuestions(language)) {
            repeat(20) { seed ->
                val shuffled = q.shuffled(Random(seed))
                assertEquals(q.answers.toSet(), shuffled.answers.toSet())
                assertEquals(q.answers[q.correctIndex], shuffled.answers[shuffled.correctIndex])
            }
        }
    }

    @Test fun completePartiesWithMixedResults() {
        for (language in listOf(true, false)) for (players in 1..12) {
            val g = QuizGame(players, quizQuestions(language), Random(players))
            val expected = MutableList(players) { 0 }
            val seen = mutableSetOf<String>()
            repeat(g.totalQuestions) { turn ->
                assertEquals(QuizPhase.READY, g.phase)
                assertNull(g.question)
                g.nextTurn()
                g.answer(0)
                g.startTurn(true)
                assertEquals(QuizPhase.READING, g.phase)
                val q = assertNotNull(g.question)
                assertTrue(seen.add(q.id))
                g.tick(100)
                assertEquals(30, g.remainingSeconds)
                g.readingFinished()
                when (turn % 3) {
                    0 -> { g.answer(q.correctIndex); expected[turn % players]++ }
                    1 -> g.answer((q.correctIndex + 1) % 4)
                    else -> g.tick(30)
                }
                assertEquals(QuizPhase.RESULT, g.phase)
                g.answer(q.correctIndex)
                assertEquals(expected, g.scores)
                g.nextTurn()
            }
            assertEquals(QuizPhase.FINISHED, g.phase)
            assertNull(g.question)
            g.nextTurn()
            g.startTurn(false)
            assertEquals(QuizPhase.FINISHED, g.phase)
            for (s in g.standings()) {
                assertEquals(expected[s.player - 1], s.score)
                assertEquals(1 + expected.count { it > s.score }, s.place)
            }
        }
    }

    @Test fun invalidBankAndAnswers() {
        val bank = quizQuestions(false)
        assertFailsWith<IllegalArgumentException> { QuizGame(1, bank.take(59)) }
        assertFailsWith<IllegalArgumentException> { QuizGame(1, List(60) { bank.first() }) }
        val g = QuizGame(1, bank)
        g.startTurn(false)
        g.answer(-1)
        g.answer(4)
        assertEquals(QuizPhase.ANSWERING, g.phase)
        assertFailsWith<IllegalArgumentException> { g.tick(-1) }
        g.tick(Int.MAX_VALUE)
        assertEquals(0, g.remainingSeconds)
        assertEquals(QuizPhase.RESULT, g.phase)
    }
}
