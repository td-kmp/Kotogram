package com.xbot.kotogram.core.telegram.messages

import arrow.core.Either
import com.xbot.kotogram.core.telegram.TelegramError
import kotlinx.coroutines.flow.StateFlow

interface TranscriptionRepository {
    val speechRecognitionTrial: StateFlow<SpeechRecognitionTrial?>

    suspend fun recognizeSpeech(
        chatId: Long,
        messageId: Long,
    ): Either<TelegramError, Unit>

    suspend fun rateSpeechRecognition(
        chatId: Long,
        messageId: Long,
        isGood: Boolean,
    ): Either<TelegramError, Unit>
}
