package com.chatreader.app

import android.content.Context

/** แอปแชทที่รองรับ: package name -> ชื่อที่ใช้อ่านออกเสียง */
val SUPPORTED_APPS = linkedMapOf(
    "jp.naver.line.android" to "ไลน์",
    "com.facebook.orca" to "เมสเซนเจอร์",
    "com.facebook.katana" to "เฟซบุ๊ก",
    "com.instagram.android" to "ไอจี",
)

class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = sp.getBoolean("enabled", true)
        set(v) = sp.edit().putBoolean("enabled", v).apply()

    var headphonesOnly: Boolean
        get() = sp.getBoolean("headphones_only", false)
        set(v) = sp.edit().putBoolean("headphones_only", v).apply()

    var readSender: Boolean
        get() = sp.getBoolean("read_sender", true)
        set(v) = sp.edit().putBoolean("read_sender", v).apply()

    /** ความเร็วเสียง 0.5 - 2.0 */
    var speechRate: Float
        get() = sp.getFloat("speech_rate", 1.0f)
        set(v) = sp.edit().putFloat("speech_rate", v).apply()

    var muteWords: String
        get() = sp.getString("mute_words", "") ?: ""
        set(v) = sp.edit().putString("mute_words", v).apply()

    /** true = อ่านเฉพาะคน/กลุ่มที่เลือก, false = อ่านทุกคน */
    var onlySelected: Boolean
        get() = sp.getBoolean("only_selected", false)
        set(v) = sp.edit().putBoolean("only_selected", v).apply()

    fun isAppEnabled(pkg: String): Boolean = sp.getBoolean("app_$pkg", true)
    fun setAppEnabled(pkg: String, on: Boolean) = sp.edit().putBoolean("app_$pkg", on).apply()

    fun muteWordList(): List<String> =
        muteWords.split(",").map { it.trim() }.filter { it.isNotEmpty() }
}
