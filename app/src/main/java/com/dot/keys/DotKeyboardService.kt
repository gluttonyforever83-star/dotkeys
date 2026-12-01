package com.dot.keys

import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.inputmethod.EditorInfo
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView

class DotKeyboardService : InputMethodService() {
    private val ru = listOf("йцукенгшщзх", "фывапролджэ", "ячсмитьбю")
    private val en = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
    private val sym = listOf("1234567890", "@#₽_&-+()/", "*\"':;!?,.")
    private val alts = mapOf(
        "й" to listOf("1"), "ц" to listOf("2"), "у" to listOf("у\u0301", "ў", "3"), "к" to listOf("4"),
        "е" to listOf("ё", "ѣ", "е\u0301", "5"), "н" to listOf("6"), "г" to listOf("ґ", "7"),
        "ш" to listOf("8"), "щ" to listOf("9"), "з" to listOf("0"), "х" to listOf("ъ"), "ь" to listOf("ъ"),
        "и" to listOf("і", "и\u0301"), "а" to listOf("а\u0301"), "о" to listOf("о\u0301"),
        "я" to listOf("я\u0301"), "ю" to listOf("ю\u0301"), "э" to listOf("э\u0301"), "ы" to listOf("ы\u0301"),
        "q" to listOf("1"), "w" to listOf("2"), "e" to listOf("é", "è", "ê", "ë", "3"), "r" to listOf("4"),
        "t" to listOf("5"), "y" to listOf("6", "ý"), "u" to listOf("ú", "ù", "û", "ü", "7"),
        "i" to listOf("í", "ì", "î", "ï", "8"), "o" to listOf("ó", "ò", "ô", "ö", "õ", "9"),
        "p" to listOf("0"), "a" to listOf("á", "à", "â", "ä", "ã", "å"), "s" to listOf("ß", "š"),
        "c" to listOf("ç", "č"), "n" to listOf("ñ"), "z" to listOf("ž")
    )
    private var lang = "ru"
    private var shift = 0
    private lateinit var root: LinearLayout
    private val h = Handler(Looper.getMainLooper())

    private fun pr() = getSharedPreferences("dk", MODE_PRIVATE)
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun accent() = pr().getInt("ac", 0xFFD71921.toInt())

    override fun onCreateInputView(): View {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFF111111.toInt())
            setPadding(dp(4), dp(8), dp(4), dp(10))
        }
        render()
        return root
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        if (::root.isInitialized) render()
    }

    private fun row() = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }

    private fun typed(t: String) {
        currentInputConnection?.commitText(t, 1)
        if (shift == 1) { shift = 0; render() }
    }

    private fun enter() {
        val a = (currentInputEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_MASK_ACTION
        val noAction = (currentInputEditorInfo?.imeOptions ?: 0) and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0
        if (!noAction && a != EditorInfo.IME_ACTION_NONE && a != EditorInfo.IME_ACTION_UNSPECIFIED)
            currentInputConnection?.performEditorAction(a)
        else sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
    }

    private fun render() {
        root.removeAllViews()
        val rows = when (lang) { "sym" -> sym; "en" -> en; else -> ru }
        rows.forEachIndexed { i, r ->
            val row = row()
            if (i == 2 && lang != "sym")
                row.addView(key(if (shift == 2) "⇪" else "⇧", 1.5f, on = shift > 0) { shift = (shift + 1) % 3; render() })
            r.forEach { c ->
                val s = c.toString()
                val up = shift > 0
                val al = (alts[s] ?: emptyList()).map { if (up) it.uppercase() else it }
                row.addView(key(if (up) s.uppercase() else s, 1f, al) { typed(it) })
            }
            if (i == 2) row.addView(key("⌫", 1.5f, rep = true) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) })
            root.addView(row)
        }
        val last = row()
        last.addView(key(if (lang == "sym") "ABC" else "?123", 1.5f) { lang = if (lang == "sym") "ru" else "sym"; render() })
        last.addView(key(",", 1f) { typed(",") })
        last.addView(key(if (lang == "en") "EN" else "RU", 1.5f) { lang = if (lang == "ru") "en" else "ru"; render() })
        last.addView(key(" ", 5f) { typed(" ") })
        last.addView(key(".", 1f, listOf("…", "!", "?", ":", ";", "-")) { typed(it) })
        last.addView(key("↵", 1.6f, isAccent = true) { enter() })
        root.addView(last)
    }

    private fun key(
        label: String, w: Float, al: List<String> = emptyList(), rep: Boolean = false,
        isAccent: Boolean = false, on: Boolean = false, act: (String) -> Unit
    ): TextView {
        val rad = pr().getInt("kr", 14)
        val kh = pr().getInt("kh", 48)
        val tv = TextView(this).apply {
            text = label; gravity = Gravity.CENTER; textSize = 18f; setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, dp(kh), w).apply { setMargins(dp(2), dp(3), dp(2), dp(3)) }
        }
        fun bg(pressed: Boolean) {
            tv.background = GradientDrawable().apply {
                cornerRadius = dp(rad).toFloat()
                setColor(when {
                    pressed || isAccent -> accent()
                    on -> 0xFF555555.toInt()
                    w > 1.4f && w < 2f -> 0xFF2A2A2A.toInt()
                    else -> 0xFF1B1B1B.toInt()
                })
            }
        }
        bg(false)
        var popup: PopupWindow? = null
        var open = false
        var sel = 0
        var rr: Runnable? = null
        val longRun = Runnable {
            if (al.isNotEmpty()) { open = true; popup = showAlts(tv, al); hl(popup!!, 0) }
        }
        tv.setOnTouchListener { v, e ->
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    bg(true)
                    if (pr().getBoolean("vib", true)) v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    sel = 0; open = false
                    if (rep) {
                        act("")
                        rr = object : Runnable { override fun run() { act(""); h.postDelayed(this, 55) } }
                        h.postDelayed(rr!!, 400)
                    } else h.postDelayed(longRun, 300)
                }
                MotionEvent.ACTION_MOVE -> {
                    val pw = popup
                    if (open && pw != null) {
                        val i = pick(pw, e.rawX, e.rawY)
                        if (i >= 0) { sel = i; hl(pw, i) }
                    }
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    bg(false)
                    h.removeCallbacks(longRun)
                    rr?.let { h.removeCallbacks(it) }
                    popup?.dismiss(); popup = null
                    if (e.actionMasked == MotionEvent.ACTION_UP && !rep) act(if (open) al[sel] else label)
                    open = false
                }
            }
            true
        }
        return tv
    }

    private fun showAlts(anchor: View, al: List<String>): PopupWindow {
        val box = LinearLayout(this).apply {
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat(); setColor(0xFF262626.toInt()); setStroke(dp(2), accent())
            }
        }
        al.forEach { a ->
            box.addView(TextView(this).apply {
                text = a; textSize = 22f; gravity = Gravity.CENTER; setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(dp(42), dp(46))
            })
        }
        val pw = PopupWindow(box, ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, false)
        pw.isTouchable = false
        pw.isClippingEnabled = false
        val loc = IntArray(2)
        anchor.getLocationOnScreen(loc)
        val width = dp(42) * al.size + dp(12)
        val x = (loc[0] + anchor.width / 2 - width / 2).coerceIn(0, resources.displayMetrics.widthPixels - width)
        pw.showAtLocation(anchor, Gravity.NO_GRAVITY, x, loc[1] - dp(66))
        return pw
    }

    private fun pick(pw: PopupWindow, x: Float, y: Float): Int {
        val box = pw.contentView as LinearLayout
        val loc = IntArray(2)
        for (i in 0 until box.childCount) {
            box.getChildAt(i).getLocationOnScreen(loc)
            if (x >= loc[0] && x <= loc[0] + dp(42) && y >= loc[1] - dp(40) && y <= loc[1] + dp(46)) return i
        }
        return -1
    }

    private fun hl(pw: PopupWindow, sel: Int) {
        val box = pw.contentView as LinearLayout
        for (i in 0 until box.childCount) {
            box.getChildAt(i).background = if (i == sel) GradientDrawable().apply {
                cornerRadius = dp(12).toFloat(); setColor(accent())
            } else null
        }
    }
}
