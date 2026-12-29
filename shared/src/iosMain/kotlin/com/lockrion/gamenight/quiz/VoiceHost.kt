package com.lockrion.gamenight.quiz

import androidx.compose.runtime.*

@Composable
actual fun rememberVoiceHost(): VoiceHost = remember {
    object : VoiceHost {
        override suspend fun speak(text: String, russian: Boolean) = false
        override fun stop() = Unit
    }
}
