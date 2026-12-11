package com.example.mtkrender

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import java.io.File
import android.view.inputmethod.EditorInfo
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Терминал виртуальной среды: выбор профиля iOS 16 / iOS 26, команды идут в C++ VKernel. */
class SandboxActivity : Activity() {
    private lateinit var out: TextView
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(16, 48, 16, 16)
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(16, 26).forEach { v ->
            row.addView(Button(this).apply {
                text = "iOS $v"
                setOnClickListener { bootProfile(v) }
            })
        }
        out = TextView(this).apply {
            setTextColor(Color.GREEN); typeface = Typeface.MONOSPACE; textSize = 13f
        }
        scroll = ScrollView(this).apply { addView(out) }
        input = EditText(this).apply {
            setTextColor(Color.WHITE); typeface = Typeface.MONOSPACE
            isSingleLine = true; imeOptions = EditorInfo.IME_ACTION_SEND
            hint = "команда (help)"; setHintTextColor(Color.GRAY)
            setOnEditorActionListener { _, _, _ -> submit(); true }
        }
        root.addView(row)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(input)
        setContentView(root)
        restoreOrBoot()
    }

    private fun bootProfile(v: Int) {
        BackgroundPool.executor.execute {
            VKernel.boot(v)
            val p = VKernel.prompt()
            runOnUiThread { out.text = "Профиль iOS $v загружен (песочница).\n$p"; scrollDown() }
        }
    }

    private fun submit() {
        val line = input.text.toString().trim()
        input.setText("")
        if (line.isEmpty()) return
        BackgroundPool.executor.execute {
            val res = VKernel.exec(line)
            val p = VKernel.prompt()
            runOnUiThread { out.append("$line\n$res$p"); scrollDown() }
        }
    }

    private val snap by lazy { File(filesDir, "vkernel.snap") }

    private fun restoreOrBoot() {
        BackgroundPool.executor.execute {
            val ok = snap.exists() && runCatching { VKernel.restore(snap.readText()) }.getOrDefault(false)
            if (!ok) VKernel.boot(16)
            val p = VKernel.prompt()
            runOnUiThread { out.text = "Сессия ${if (ok) "восстановлена" else "создана (iOS 16)"}.\n$p"; scrollDown() }
        }
    }

    override fun onStop() {
        super.onStop()
        BackgroundPool.executor.execute { runCatching { snap.writeText(VKernel.snapshot()) } }
    }

    private fun scrollDown() = scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
}
