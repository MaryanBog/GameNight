package com.lockrion.gamenight.quiz

import androidx.compose.runtime.Composable

interface VoiceHost {
    suspend fun speak(text: String, russian: Boolean): Boolean
    fun stop()
}

@Composable
expect fun rememberVoiceHost(): VoiceHost
