package com.chatreader.app

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private var speaker: Speaker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = Prefs(this)

        findViewById<Button>(R.id.permissionButton).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        findViewById<Button>(R.id.contactsButton).setOnClickListener {
            startActivity(Intent(this, ContactsActivity::class.java))
        }

        findViewById<Switch>(R.id.enabledSwitch).apply {
            isChecked = prefs.enabled
            setOnCheckedChangeListener { _, on -> prefs.enabled = on }
        }

        val appBoxes = mapOf(
            R.id.appLine to "jp.naver.line.android",
            R.id.appMessenger to "com.facebook.orca",
            R.id.appFacebook to "com.facebook.katana",
            R.id.appInstagram to "com.instagram.android",
        )
        for ((id, pkg) in appBoxes) {
            findViewById<CheckBox>(id).apply {
                isChecked = prefs.isAppEnabled(pkg)
                setOnCheckedChangeListener { _, on -> prefs.setAppEnabled(pkg, on) }
            }
        }

        findViewById<CheckBox>(R.id.headphonesOnly).apply {
            isChecked = prefs.headphonesOnly
            setOnCheckedChangeListener { _, on -> prefs.headphonesOnly = on }
        }
        findViewById<CheckBox>(R.id.readSender).apply {
            isChecked = prefs.readSender
            setOnCheckedChangeListener { _, on -> prefs.readSender = on }
        }

        val rateLabel = findViewById<TextView>(R.id.rateLabel)
        findViewById<SeekBar>(R.id.rateSeek).apply {
            progress = (prefs.speechRate * 10).toInt() - 5
            rateLabel.text = "ความเร็วเสียง: ${"%.1f".format(prefs.speechRate)}x"
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar, p: Int, fromUser: Boolean) {
                    prefs.speechRate = (p + 5) / 10f
                    rateLabel.text = "ความเร็วเสียง: ${"%.1f".format(prefs.speechRate)}x"
                }
                override fun onStartTrackingTouch(s: SeekBar) {}
                override fun onStopTrackingTouch(s: SeekBar) {}
            })
        }

        findViewById<EditText>(R.id.muteWords).apply {
            setText(prefs.muteWords)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(e: Editable?) { prefs.muteWords = e.toString() }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }

        findViewById<Button>(R.id.testButton).setOnClickListener {
            val sp = speaker ?: Speaker(this) { thaiOk ->
                if (!thaiOk) runOnUiThread {
                    Toast.makeText(
                        this,
                        "เครื่องยังไม่มีเสียงภาษาไทย กด \"ตั้งค่าเสียงพูด\" เพื่อดาวน์โหลด",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }.also { speaker = it }
            sp.rate = prefs.speechRate
            sp.speak("สมชาย ส่งไลน์มาว่า ถึงบ้านหรือยัง")
        }

        findViewById<Button>(R.id.ttsSettingsButton).setOnClickListener {
            startActivity(Intent("com.android.settings.TTS_SETTINGS"))
        }
    }

    override fun onResume() {
        super.onResume()
        findViewById<Button>(R.id.contactsButton).text =
            if (prefs.onlySelected) "👥 เลือกคนที่จะอ่าน (อ่านเฉพาะ ${ContactStore(this).selectedCount()} รายการ)"
            else "👥 เลือกคนที่จะอ่าน / ตั้งชื่อเล่น (ตอนนี้อ่านทุกคน)"
        val status = findViewById<TextView>(R.id.statusText)
        if (hasNotificationAccess()) {
            status.text = "✅ พร้อมใช้งาน: แอปได้รับสิทธิ์อ่านการแจ้งเตือนแล้ว"
            status.setBackgroundColor(0xFFE8F5E9.toInt())
        } else {
            status.text = "⚠️ ยังไม่ได้รับสิทธิ์ กดปุ่มด้านล่าง แล้วเปิดสวิตช์ \"${getString(R.string.app_name)}\""
            status.setBackgroundColor(0xFFFFF3E0.toInt())
        }
    }

    override fun onDestroy() {
        speaker?.shutdown()
        super.onDestroy()
    }

    private fun hasNotificationAccess(): Boolean {
        val flat = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        val me = ComponentName(this, ChatListenerService::class.java)
        return flat.split(":").any { ComponentName.unflattenFromString(it) == me }
    }
}
