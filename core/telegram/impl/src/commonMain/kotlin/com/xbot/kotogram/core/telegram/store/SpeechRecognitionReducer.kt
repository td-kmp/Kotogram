package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial

internal fun AccountState.reduceSpeechRecognition(action: Any): AccountState {
    val reduced = speechRecognitionTrial.reduce(action)
    return if (reduced === speechRecognitionTrial) this else copy(speechRecognitionTrial = reduced)
}

private fun UpdateSpeechRecognitionTrial?.reduce(action: Any): UpdateSpeechRecognitionTrial? = when (action) {
    is UpdateSpeechRecognitionTrial -> action.let { it }
    else -> this
}
