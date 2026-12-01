package com.dot.keys

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.*

class MainActivity : Activity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        val sp = getSharedPreferences("dk", MODE_PRIVATE)
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(20), dp(40), dp(20), dp(20))
        }
        fun tv(t: String, s: Float = 15f) = TextView(this).apply {
            text = t; textSize = s; setTextColor(Color.WHITE); setPadding(0, dp(10), 0, dp(4))
        }
        fun btn(t: String, f: () -> Unit) = Button(this).apply { text = t; setOnClickListener { f() } }
        fun seek(label: String, key: String, min: Int, max: Int, def: Int) {
            root.addView(tv(label))
            root.addView(SeekBar(this).apply {
                this.max = max - min; progress = sp.getInt(key, def) - min
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { sp.edit().putInt(key, p + min).apply() }
                    override fun onStartTrackingTouch(s: SeekBar?) {}
                    override fun onStopTrackingTouch(s: SeekBar?) {}
                })
            })
        }
        root.addView(tv("DOT●KEYS", 30f))
        root.addView(btn("1. Включить клавиатуру") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) })
        root.addView(btn("2. Сделать основной") {
            (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        root.addView(tv("Цвет акцента"))
        val row = LinearLayout(this)
        listOf(0xFFD71921, 0xFF2F6BFF, 0xFF00C37A, 0xFFFFB800, 0xFFB050FF, 0xFFFFFFFF).forEach { c ->
            row.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams(dp(36), dp(36)).apply { setMargins(0, 0, dp(10), 0) }
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(c.toInt()) }
                setOnClickListener { sp.edit().putInt("ac", c.toInt()).apply() }
            })
        }
        root.addView(row)
        seek("Скругление клавиш", "kr", 0, 28, 14)
        seek("Высота клавиш", "kh", 40, 60, 48)
        root.addView(Switch(this).apply {
            text = "Вибрация"; setTextColor(Color.WHITE); isChecked = sp.getBoolean("vib", true)
            setOnCheckedChangeListener { _, v -> sp.edit().putBoolean("vib", v).apply() }
        })
        root.addView(tv("Проверка"))
        root.addView(EditText(this).apply { hint = "Печатай здесь…"; setTextColor(Color.WHITE); setHintTextColor(Color.GRAY) })
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.BLACK); addView(root) })
    }
}
