package com.magnuskotlin.chess.presentation.feedback

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import com.magnuskotlin.chess.presentation.viewmodel.GameFeedbackEvent

class ToneCuePlayer(context: Context) {
    private val audioManager = context.applicationContext.getSystemService(AudioManager::class.java)
    private val toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 35)

    fun play(event: GameFeedbackEvent) {
        if (audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) return

        val (tone, durationMillis) = when (event) {
            GameFeedbackEvent.MOVE -> ToneGenerator.TONE_PROP_BEEP to 45
            GameFeedbackEvent.CAPTURE -> ToneGenerator.TONE_PROP_ACK to 65
            GameFeedbackEvent.CHECK -> ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD to 90
            GameFeedbackEvent.CASTLE -> ToneGenerator.TONE_PROP_PROMPT to 60
            GameFeedbackEvent.PROMOTION -> ToneGenerator.TONE_PROP_BEEP2 to 75
            GameFeedbackEvent.GAME_END -> ToneGenerator.TONE_PROP_NACK to 130
            GameFeedbackEvent.PIECE_SELECTED,
            GameFeedbackEvent.ILLEGAL_MOVE -> return
        }
        toneGenerator.stopTone()
        toneGenerator.startTone(tone, durationMillis)
    }

    fun stop() {
        toneGenerator.stopTone()
    }

    fun release() {
        toneGenerator.release()
    }
}
