package com.xbot.kotogram.core.telegram.messages

data class SpeechRecognitionTrial(
    val maxMediaDuration: Int,
    val weeklyCount: Int,
    val leftCount: Int,
    val nextResetDate: Int,
)
