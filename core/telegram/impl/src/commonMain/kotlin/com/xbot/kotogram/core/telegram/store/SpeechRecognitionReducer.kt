package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial

internal fun AccountState.reduceSpeechRecognition(update: Update): AccountState {
    val reduced = speechRecognitionTrial.reduce(update)
    return if (reduced === speechRecognitionTrial) this else copy(speechRecognitionTrial = reduced)
}

private fun UpdateSpeechRecognitionTrial?.reduce(update: Update): UpdateSpeechRecognitionTrial? = when (update) {
    is UpdateSpeechRecognitionTrial -> update.let { it }
    else -> this
}
