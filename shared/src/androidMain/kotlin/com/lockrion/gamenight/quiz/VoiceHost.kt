package com.lockrion.gamenight.quiz

import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID

@Composable
actual fun rememberVoiceHost(): VoiceHost {
    val context = LocalContext.current.applicationContext
    val host = remember(context) { AndroidVoiceHost(context) }
    DisposableEffect(host) { onDispose { host.close() } }
    return host
}

private class AndroidVoiceHost(context: android.content.Context) : VoiceHost {
    private val ready = CompletableDeferred<Boolean>()
    private val engine = TextToSpeech(context) { ready.complete(it == TextToSpeech.SUCCESS) }
    private var pending: CompletableDeferred<Boolean>? = null
    override suspend fun speak(text: String, russian: Boolean): Boolean {
        if (withTimeoutOrNull(10000) { ready.await() } != true) return false
        stop()
        val locale = if (russian) Locale("ru", "RU") else Locale.US
        val voices = engine.voices.orEmpty().filter { it.locale.language == locale.language && !it.isNetworkConnectionRequired && !it.features.orEmpty().contains("notInstalled") }
        val voice = voices.sortedWith(compareByDescending<android.speech.tts.Voice> { it.name.contains("male", true) && !it.name.contains("female", true) }.thenByDescending { it.locale == locale }.thenByDescending { it.quality }).firstOrNull() ?: return false
        if (engine.setVoice(voice) != TextToSpeech.SUCCESS) return false
        val id = UUID.randomUUID().toString()
        val done = CompletableDeferred<Boolean>()
        pending = done
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) = Unit
            override fun onDone(utteranceId: String?) { if (utteranceId == id) done.complete(true) }
            @Deprecated("Deprecated in Android")
            override fun onError(utteranceId: String?) { if (utteranceId == id) done.complete(false) }
        })
        return try {
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, id) != TextToSpeech.SUCCESS) false
            else withTimeoutOrNull(120000) { done.await() } == true
        } finally { if (pending === done) stop() }
    }
    override fun stop() { pending?.complete(false); pending = null; engine.stop() }
    fun close() { stop(); engine.shutdown() }
}
