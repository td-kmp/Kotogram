package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial

internal val SpeechRecognitionReducer =
    reducer(AccountState::speechRecognitionTrial, { copy(speechRecognitionTrial = it) }) {
        on<UpdateSpeechRecognitionTrial> { it }
    }
