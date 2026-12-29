package com.lockrion.gamenight.quiz

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.time.TimeSource

@Composable
fun QuizGameScreen(game: QuizGame, russian: Boolean, voiceEnabled: Boolean, onFinish: () -> Unit) {
    var revision by remember(game) { mutableStateOf(0) }
    val phase = remember(game, revision) { game.phase }
    fun tr(ru: String, en: String) = if (russian) ru else en
    fun update(action: () -> Unit) { action(); revision++ }
    val host = rememberVoiceHost()
    var voiceFailed by remember(game) { mutableStateOf(false) }
    LaunchedEffect(game, phase, voiceEnabled) {
        if (voiceEnabled && !voiceFailed) {
            val message = when (phase) {
                QuizPhase.READY -> tr("Ход игрока ${game.currentPlayer}", "Player ${game.currentPlayer}, your turn")
                QuizPhase.READING -> game.question?.let { it.text + ". " + it.answers.mapIndexed { i, a -> "${i + 1}. $a" }.joinToString(". ") }
                QuizPhase.RESULT -> game.question?.let { (if (game.correct) tr("Правильно! Одно очко.", "Correct! One point.") else if (game.selectedAnswer == null) tr("Время вышло.", "Time is up.") else tr("Неправильно.", "Incorrect.")) + tr(" Правильный ответ: ", " Correct answer: ") + it.answers[it.correctIndex] }
                QuizPhase.FINISHED -> tr("Игра завершена. ", "Game over. ") + game.standings().filter { it.place == 1 }.joinToString(". ") { tr("Игрок ${it.player}, очков ${it.score}", "Player ${it.player}, score ${it.score}") }
                else -> null
            }
            if (message != null && !host.speak(message, russian)) voiceFailed = true
        }
        if (phase == QuizPhase.READING) update { game.readingFinished() }
    }
    if (voiceEnabled && voiceFailed) Text(tr("Офлайн-голос недоступен. Игра без озвучивания.", "Offline voice unavailable. Playing without speech."))
    LaunchedEffect(game, phase) {
        if (phase == QuizPhase.ANSWERING) {
            val start = TimeSource.Monotonic.markNow()
            var elapsed = 0
            while (game.phase == QuizPhase.ANSWERING) {
                delay(100)
                val now = start.elapsedNow().inWholeSeconds.toInt()
                if (now > elapsed) { update { game.tick(now - elapsed) }; elapsed = now }
            }
        }
    }
    if (phase == QuizPhase.FINISHED) {
        Text("🏆", style = MaterialTheme.typography.h3)
        Text(tr("Результаты", "Results"), style = MaterialTheme.typography.h5, fontWeight = FontWeight.Bold)
        game.standings().forEach { standing ->
            Surface(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colors.primary.copy(alpha = if (standing.place == 1) .18f else .07f)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${standing.place}.", fontWeight = FontWeight.Bold)
                        Text(tr("Игрок ${standing.player}", "Player ${standing.player}"), Modifier.weight(1f).padding(horizontal = 12.dp))
                        Text("${standing.score}/${game.rounds}", fontWeight = FontWeight.Bold)
                    }
                    LinearProgressIndicator(progress = standing.score.toFloat() / game.rounds, modifier = Modifier.fillMaxWidth())
                }
            }
        }
        Button(onClick = onFinish, modifier = Modifier.fillMaxWidth()) { Text(tr("На главный экран", "Home")) }
        return
    }
    val gold = if (MaterialTheme.colors.isLight) Color(0xFF916000) else Color(0xFFFFC857)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(tr("Раунд ${game.currentRound} / ${game.rounds}", "Round ${game.currentRound} / ${game.rounds}"), style = MaterialTheme.typography.body2)
        Text(tr("Очки: ${game.scores[game.currentPlayer - 1]}", "Score: ${game.scores[game.currentPlayer - 1]}"), color = gold, fontWeight = FontWeight.Bold)
    }
    LinearProgressIndicator(progress = ((game.currentRound - 1) * game.players + game.currentPlayer - 1).toFloat() / game.totalQuestions, modifier = Modifier.fillMaxWidth(), color = gold)
    Text(tr("Игрок ${game.currentPlayer}", "Player ${game.currentPlayer}"), style = MaterialTheme.typography.h5, fontWeight = FontWeight.Bold)
    if (phase == QuizPhase.READY) {
        Button(onClick = { update { game.startTurn(voiceEnabled && !voiceFailed) } }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text(tr("Начать ход", "Start turn"), fontWeight = FontWeight.Bold) }
        return
    }
    val question = game.question ?: return
    if (phase == QuizPhase.ANSWERING) {
        Box(Modifier.size(92.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = game.remainingSeconds / 30f, modifier = Modifier.fillMaxSize(), strokeWidth = 6.dp, color = if (game.remainingSeconds <= 5) MaterialTheme.colors.error else gold)
            Text("${game.remainingSeconds}", style = MaterialTheme.typography.h4, fontWeight = FontWeight.Bold)
        }
    }
    Text(question.text, modifier = Modifier.fillMaxWidth(), style = MaterialTheme.typography.h6.copy(fontSize = 22.sp, lineHeight = 28.sp), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
    question.answers.forEachIndexed { index, answer ->
        val prefix = if (phase == QuizPhase.RESULT && index == question.correctIndex) "✓ " else if (phase == QuizPhase.RESULT && index == game.selectedAnswer) "✗ " else ""
        val accent = when {
            phase == QuizPhase.RESULT && index == question.correctIndex -> if (MaterialTheme.colors.isLight) Color(0xFF176B42) else Color(0xFF75E0A4)
            phase == QuizPhase.RESULT && index == game.selectedAnswer -> MaterialTheme.colors.error
            else -> gold
        }
        OutlinedButton(onClick = { update { game.answer(index) } }, enabled = phase == QuizPhase.ANSWERING, modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp), border = BorderStroke(1.dp, accent.copy(alpha = .45f)), colors = ButtonDefaults.outlinedButtonColors(backgroundColor = accent.copy(alpha = .07f), contentColor = accent, disabledContentColor = accent)) {
            Text("${'A' + index}.", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            Text(prefix + answer, Modifier.weight(1f).padding(start = 12.dp), fontSize = 17.sp, color = if (phase == QuizPhase.RESULT && (index == question.correctIndex || index == game.selectedAnswer)) accent else MaterialTheme.colors.onSurface)
        }
    }
    if (phase == QuizPhase.RESULT) {
        Text(if (game.correct) tr("Правильно! +1", "Correct! +1") else if (game.selectedAnswer == null) tr("Время вышло!", "Time is up!") else tr("Неправильно!", "Incorrect!"))
        Text(tr("Правильный ответ: ", "Correct answer: ") + question.answers[question.correctIndex])
        Button(onClick = { update { game.nextTurn() } }, modifier = Modifier.fillMaxWidth()) { Text(tr("Далее", "Next")) }
    }
}
