package com.chatreader.app

import android.app.Notification
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class ChatListenerService : NotificationListenerService() {

    private var speaker: Speaker? = null
    private lateinit var prefs: Prefs

    /** ข้อความล่าสุดที่อ่านไปแล้วของแต่ละแจ้งเตือน กันอ่านซ้ำเวลาแอปอัปเดตแจ้งเตือนเดิม */
    private val lastSpoken = LinkedHashMap<String, String>()

    override fun onListenerConnected() {
        prefs = Prefs(this)
        if (speaker == null) speaker = Speaker(this)
    }

    override fun onListenerDisconnected() {
        speaker?.shutdown()
        speaker = null
    }

    override fun onDestroy() {
        speaker?.shutdown()
        speaker = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!::prefs.isInitialized) prefs = Prefs(this)
        val appName = SUPPORTED_APPS[sbn.packageName] ?: return
        if (!prefs.enabled || !prefs.isAppEnabled(sbn.packageName)) return

        val n = sbn.notification
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        if (n.category == Notification.CATEGORY_CALL) return

        val msg = extractMessage(n.extras) ?: return
        val (sender, text) = msg
        if (text.isBlank()) return

        val chatTitle = n.extras.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
            ?: n.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val mute = prefs.muteWordList()
        if (mute.any { chatTitle.contains(it, true) || sender.contains(it, true) }) return

        // กันอ่านซ้ำ
        val dedupeKey = sbn.key
        val signature = "$sender|$text"
        if (lastSpoken[dedupeKey] == signature) return
        lastSpoken[dedupeKey] = signature
        if (lastSpoken.size > 100) lastSpoken.remove(lastSpoken.keys.first())

        if (prefs.headphonesOnly && !headphonesConnected()) return

        val sentence = if (prefs.readSender && sender.isNotBlank()) {
            "$sender ส่ง$appName มาว่า $text"
        } else {
            text
        }
        speaker?.rate = prefs.speechRate
        speaker?.speak(sentence)
    }

    /** ดึง (ชื่อผู้ส่ง, ข้อความ) จากแจ้งเตือน ใช้ MessagingStyle ถ้ามี ไม่งั้นใช้ title/text */
    private fun extractMessage(extras: Bundle): Pair<String, String>? {
        @Suppress("DEPRECATION")
        val messages = extras.getParcelableArray(Notification.EXTRA_MESSAGES)
        if (!messages.isNullOrEmpty()) {
            val last = messages.last() as? Bundle
            val text = last?.getCharSequence("text")?.toString()
            if (last != null && !text.isNullOrBlank()) {
                val sender = last.getCharSequence("sender")?.toString()
                    ?: senderFromPerson(last)
                    ?: extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
                    ?: ""
                return sender to text
            }
        }
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: return null
        return title to text
    }

    private fun senderFromPerson(b: Bundle): String? {
        @Suppress("DEPRECATION")
        val person = b.get("sender_person") as? android.app.Person
        return person?.name?.toString()
    }

    private fun headphonesConnected(): Boolean {
        val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val types = setOf(
            AudioDeviceInfo.TYPE_WIRED_HEADSET,
            AudioDeviceInfo.TYPE_WIRED_HEADPHONES,
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP,
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO,
            AudioDeviceInfo.TYPE_USB_HEADSET,
            26, // TYPE_BLE_HEADSET (Android 12+)
        )
        return am.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any { it.type in types }
    }
}
