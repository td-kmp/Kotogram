package com.xbot.kotogram.core.telegram.store

import io.xbot.tdlib.api.Update
import io.xbot.tdlib.api.UpdateSpeechRecognitionTrial

internal object SpeechRecognitionReducer : SliceReducer<UpdateSpeechRecognitionTrial?>(
    AccountState::speechRecognitionTrial,
    { state, trial -> state.copy(speechRecognitionTrial = trial) },
) {
    override fun reduce(
        slice: UpdateSpeechRecognitionTrial?,
        update: Update,
    ): UpdateSpeechRecognitionTrial? = update as? UpdateSpeechRecognitionTrial ?: slice
}
