package com.example.mtkrender.ios

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/** Оболочка-скин "в стиле iOS" поверх Android. Полностью самостоятельная Activity. */
class IosShellActivity : Activity() {

    private lateinit var springboard: IosSpringboardView
    private lateinit var statusText: TextView
    private lateinit var jailbreakButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = FrameLayout(this)
        springboard = IosSpringboardView(this)
        root.addView(springboard, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(160, 0, 0, 0))
            setPadding(24, 24, 24, 24)
        }

        val versionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        IosVersion.entries.forEach { v ->
            versionRow.addView(Button(this).apply {
                text = v.label
                textSize = 11f
                setOnClickListener { selectVersion(v) }
            })
        }

        jailbreakButton = Button(this).apply {
            text = "Jailbreak (симуляция)"
            setOnClickListener { runJailbreak() }
        }

        statusText = TextView(this).apply {
            setTextColor(Color.WHITE)
            text = "Выберите версию темы сверху"
        }

        controls.addView(versionRow)
        controls.addView(jailbreakButton)
        controls.addView(statusText)
        root.addView(
            controls,
            FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
                .apply { gravity = Gravity.TOP }
        )

        setContentView(root)
        selectVersion(IosVersion.V18)
    }

    private fun selectVersion(v: IosVersion) {
        springboard.version = v
        springboard.jailbroken = v.supportsJailbreak && JailbreakManager.isJailbroken(this)
        jailbreakButton.visibility = if (v.supportsJailbreak) android.view.View.VISIBLE else android.view.View.GONE
        statusText.text = "Тема: ${v.label}" +
            if (v.supportsJailbreak && springboard.jailbroken) " · статус: Jailbroken" else ""
    }

    private fun runJailbreak() {
        if (springboard.version != IosVersion.V16) return
        if (JailbreakManager.isJailbroken(this)) {
            Toast.makeText(this, "Уже разблокировано. Сброс.", Toast.LENGTH_SHORT).show()
            JailbreakManager.reset(this)
            selectVersion(IosVersion.V16)
            return
        }
        jailbreakButton.isEnabled = false
        JailbreakManager.performSimulatedJailbreak(
            this,
            onStep = { text, progress -> statusText.text = "$text ($progress%)" },
            onDone = {
                jailbreakButton.isEnabled = true
                selectVersion(IosVersion.V16)
                Toast.makeText(this, "Готово: это косметическая симуляция, системные права не менялись.", Toast.LENGTH_LONG).show()
            }
        )
    }
}
