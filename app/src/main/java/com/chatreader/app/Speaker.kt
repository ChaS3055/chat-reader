package com.chatreader.app

import android.content.Context
import android.media.AudioAttributes
import android.speech.tts.TextToSpeech
import java.util.Locale

/** ตัวช่วยอ่านออกเสียงภาษาไทย ข้อความที่มาก่อน TTS พร้อมจะถูกเก็บไว้ในคิว */
class Speaker(context: Context, private val onReady: ((thaiOk: Boolean) -> Unit)? = null) {
    private var ready = false
    private val pending = mutableListOf<String>()
    private var counter = 0

    private lateinit var tts: TextToSpeech

    var rate: Float = 1.0f

    init {
        tts = TextToSpeech(context.applicationContext) { status -> onInit(status) }
    }

    private fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts.setLanguage(Locale("th", "TH"))
            val thaiOk = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
            tts.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            ready = true
            pending.forEach { speakNow(it) }
            pending.clear()
            onReady?.invoke(thaiOk)
        } else {
            onReady?.invoke(false)
        }
    }

    fun speak(text: String) {
        if (ready) speakNow(text) else pending.add(text)
    }

    private fun speakNow(text: String) {
        tts.setSpeechRate(rate)
        tts.speak(text, TextToSpeech.QUEUE_ADD, null, "msg-${counter++}")
    }

    fun stop() = tts.stop()

    fun shutdown() {
        tts.stop()
        tts.shutdown()
    }
}
