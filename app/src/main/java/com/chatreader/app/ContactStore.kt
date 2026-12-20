package com.chatreader.app

import android.content.Context
import org.json.JSONObject

/** รายชื่อ/กลุ่มที่แอปเคยเห็นในแจ้งเตือน พร้อมสถานะเลือกอ่านและชื่อเล่น */
data class Contact(
    val pkg: String,
    val name: String,
    val isGroup: Boolean,
    val selected: Boolean,
    val nickname: String,
    val lastSeen: Long,
) {
    val key get() = keyOf(pkg, name)
    /** ชื่อที่ใช้อ่านออกเสียง */
    val spokenName get() = nickname.ifBlank { name }

    companion object {
        fun keyOf(pkg: String, name: String) = "$pkg|$name"
    }
}

class ContactStore(context: Context) {
    private val sp = context.getSharedPreferences("contacts", Context.MODE_PRIVATE)

    fun all(): List<Contact> {
        val json = JSONObject(sp.getString("data", "{}") ?: "{}")
        return json.keys().asSequence().map { k ->
            val o = json.getJSONObject(k)
            Contact(
                pkg = o.getString("pkg"),
                name = o.getString("name"),
                isGroup = o.optBoolean("group"),
                selected = o.optBoolean("selected"),
                nickname = o.optString("nick"),
                lastSeen = o.optLong("seen"),
            )
        }.sortedByDescending { it.lastSeen }.toList()
    }

    fun get(pkg: String, name: String): Contact? = all().firstOrNull { it.key == Contact.keyOf(pkg, name) }

    /** ชื่อเล่นของคนนี้ ถ้าตั้งไว้ในแอปไหนก็ได้ (ให้ชื่อเดียวกันข้าม LINE/IG ใช้ชื่อเล่นเดียวกัน) */
    fun spokenName(pkg: String, name: String): String {
        val list = all()
        list.firstOrNull { it.pkg == pkg && it.name == name && it.nickname.isNotBlank() }?.let { return it.nickname }
        list.firstOrNull { it.name == name && it.nickname.isNotBlank() }?.let { return it.nickname }
        return name
    }

    /** บันทึกว่าเห็นชื่อนี้ (เพิ่มใหม่ถ้ายังไม่มี) */
    fun touch(pkg: String, name: String, isGroup: Boolean) {
        if (name.isBlank()) return
        val existing = get(pkg, name)
        save(
            existing?.copy(lastSeen = System.currentTimeMillis(), isGroup = isGroup || existing.isGroup)
                ?: Contact(pkg, name, isGroup, selected = false, nickname = "", lastSeen = System.currentTimeMillis())
        )
    }

    fun save(c: Contact) {
        val json = JSONObject(sp.getString("data", "{}") ?: "{}")
        json.put(c.key, JSONObject().apply {
            put("pkg", c.pkg)
            put("name", c.name)
            put("group", c.isGroup)
            put("selected", c.selected)
            put("nick", c.nickname)
            put("seen", c.lastSeen)
        })
        sp.edit().putString("data", json.toString()).apply()
    }

    fun delete(c: Contact) {
        val json = JSONObject(sp.getString("data", "{}") ?: "{}")
        json.remove(c.key)
        sp.edit().putString("data", json.toString()).apply()
    }

    fun selectedCount() = all().count { it.selected }
}
