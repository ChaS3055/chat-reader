package com.chatreader.app

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

/** หน้าเลือกคน/กลุ่มที่จะให้อ่าน และตั้งชื่อเล่นสำหรับอ่านออกเสียง */
class ContactsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var store: ContactStore
    private lateinit var listBox: LinearLayout
    private lateinit var hint: TextView
    private var speaker: Speaker? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "เลือกคนที่จะอ่าน"
        prefs = Prefs(this)
        store = ContactStore(this)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        root.addView(Switch(this).apply {
            text = "อ่านเฉพาะคน / กลุ่มที่เลือก"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
            isChecked = prefs.onlySelected
            setOnCheckedChangeListener { _, on -> prefs.onlySelected = on; refresh() }
        })

        hint = TextView(this).apply {
            setPadding(0, dp(8), 0, dp(12))
            setTextColor(0xFF666666.toInt())
        }
        root.addView(hint)

        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(listBox)

        setContentView(ScrollView(this).apply { addView(root) })
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        speaker?.shutdown()
        super.onDestroy()
    }

    private fun refresh() {
        val contacts = store.all()
        hint.text = when {
            contacts.isEmpty() ->
                "ยังไม่มีรายชื่อ เมื่อมีคนทักมาทาง LINE / Messenger / Facebook / IG ชื่อจะขึ้นที่นี่ให้เลือกเอง"
            prefs.onlySelected ->
                "ติ๊กคนหรือกลุ่มที่อยากให้อ่าน (เลือกไว้ ${contacts.count { it.selected }} รายการ)\n" +
                    "ถ้าเลือกคนไว้ ข้อความของเขาในกลุ่มก็จะถูกอ่านด้วย • กดค้างเพื่อลบออกจากรายการ"
            else ->
                "ตอนนี้อ่านทุกคน เปิดสวิตช์ด้านบนถ้าอยากให้อ่านเฉพาะคนที่ติ๊กไว้\nกด \"ชื่อเล่น\" เพื่อตั้งชื่อที่ให้แอปอ่านออกเสียง"
        }

        listBox.removeAllViews()
        for (c in contacts) listBox.addView(row(c))
    }

    private fun row(c: Contact): LinearLayout {
        val app = SUPPORTED_APPS[c.pkg] ?: c.pkg
        val sub = buildString {
            append(app)
            if (c.isGroup) append(" • กลุ่ม")
            if (c.nickname.isNotBlank()) append(" • อ่านว่า \"${c.nickname}\"")
        }
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(6), 0, dp(6))

            addView(CheckBox(this@ContactsActivity).apply {
                text = "${c.name}\n$sub"
                isChecked = c.selected
                isEnabled = prefs.onlySelected
                setOnCheckedChangeListener { _, on -> store.save(c.copy(selected = on)); refresh() }
                setOnLongClickListener { confirmDelete(c); true }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

            addView(Button(this@ContactsActivity).apply {
                text = "ชื่อเล่น"
                setOnClickListener { editNickname(c) }
            })
        }
    }

    private fun editNickname(c: Contact) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setText(c.nickname)
            hint = "เช่น พ่อ, น้องนก, หัวหน้า"
        }
        AlertDialog.Builder(this)
            .setTitle("ชื่อเล่นของ ${c.name}")
            .setMessage("แอปจะอ่านชื่อนี้แทนชื่อจริง (เว้นว่างเพื่อใช้ชื่อเดิม)")
            .setView(input)
            .setPositiveButton("บันทึกและลองฟัง") { _, _ ->
                val nick = input.text.toString().trim()
                store.save(c.copy(nickname = nick))
                refresh()
                preview(nick.ifBlank { c.name }, c)
            }
            .setNegativeButton("ยกเลิก", null)
            .show()
    }

    private fun preview(name: String, c: Contact) {
        val sp = speaker ?: Speaker(this).also { speaker = it }
        sp.rate = prefs.speechRate
        val app = SUPPORTED_APPS[c.pkg] ?: ""
        sp.speak(if (c.isGroup) "มีข้อความในกลุ่ม $name" else "$name ส่ง$app มาว่า สวัสดี")
    }

    private fun confirmDelete(c: Contact) {
        AlertDialog.Builder(this)
            .setTitle("ลบ ${c.name} ออกจากรายการ?")
            .setMessage("ถ้าเขาทักมาอีก ชื่อจะกลับมาในรายการ (แต่ไม่ได้ติ๊กไว้)")
            .setPositiveButton("ลบ") { _, _ -> store.delete(c); refresh() }
            .setNegativeButton("ยกเลิก", null)
            .show()
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
