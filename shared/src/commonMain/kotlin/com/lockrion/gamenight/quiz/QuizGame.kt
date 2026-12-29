package com.lockrion.gamenight.quiz

import kotlin.random.Random

data class QuizQuestion(val id: String, val text: String, val answers: List<String>, val correctIndex: Int) {
    init {
        require(id.isNotBlank() && text.isNotBlank())
        require(answers.size == 4 && answers.all { it.isNotBlank() } && answers.distinct().size == 4)
        require(correctIndex in answers.indices)
    }
    fun shuffled(random: Random): QuizQuestion {
        val order = answers.indices.shuffled(random)
        return copy(answers = order.map { answers[it] }, correctIndex = order.indexOf(correctIndex))
    }
}

enum class QuizPhase { READY, READING, ANSWERING, RESULT, FINISHED }

data class QuizStanding(val player: Int, val score: Int, val place: Int)

class QuizGame(val players: Int, bank: List<QuizQuestion>, private val random: Random = Random.Default, private val history: QuizHistory = QuizHistory()) {
    init { require(players in 1..12) }
    val rounds = 60 / players
    val totalQuestions = rounds * players
    private val questions = bank.distinctBy { it.id }.also { require(it.size >= totalQuestions) }
    private var activeQuestion: QuizQuestion? = null
    private val points = IntArray(players)
    private var turn = 0
    var phase = QuizPhase.READY
        private set
    var selectedAnswer: Int? = null
        private set
    var remainingSeconds = 30
        private set
    val currentPlayer: Int get() = if (phase == QuizPhase.FINISHED) players else turn % players + 1
    val currentRound: Int get() = if (phase == QuizPhase.FINISHED) rounds else turn / players + 1
    val question: QuizQuestion? get() = if (phase == QuizPhase.READY || phase == QuizPhase.FINISHED) null else checkNotNull(activeQuestion)
    val scores: List<Int> get() = points.toList()
    val correct: Boolean get() = phase == QuizPhase.RESULT && selectedAnswer == checkNotNull(activeQuestion).correctIndex

    fun startTurn(voiceEnabled: Boolean) {
        if (phase != QuizPhase.READY) return
        activeQuestion = history.next(questions, random).shuffled(random)
        phase = if (voiceEnabled) QuizPhase.READING else QuizPhase.ANSWERING
    }
    fun readingFinished() {
        if (phase == QuizPhase.READING) phase = QuizPhase.ANSWERING
    }
    fun answer(index: Int) {
        if (phase != QuizPhase.ANSWERING || index !in 0..3) return
        selectedAnswer = index
        if (index == checkNotNull(activeQuestion).correctIndex) points[turn % players]++
        phase = QuizPhase.RESULT
    }
    fun tick(seconds: Int = 1) {
        require(seconds >= 0)
        if (phase != QuizPhase.ANSWERING) return
        remainingSeconds = (remainingSeconds - seconds).coerceAtLeast(0)
        if (remainingSeconds == 0) phase = QuizPhase.RESULT
    }
    fun nextTurn() {
        if (phase != QuizPhase.RESULT) return
        turn++
        activeQuestion = null
        selectedAnswer = null
        remainingSeconds = 30
        phase = if (turn == totalQuestions) QuizPhase.FINISHED else QuizPhase.READY
    }
    fun standings(): List<QuizStanding> = points.indices.map { i ->
        QuizStanding(i + 1, points[i], 1 + points.count { it > points[i] })
    }.sortedWith(compareBy<QuizStanding> { it.place }.thenBy { it.player })
}
