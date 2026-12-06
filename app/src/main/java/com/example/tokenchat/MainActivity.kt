package com.example.tokenchat

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {

    private val defaultUrl = "https://openrouter.ai/api/v1"
    private val defaultModel = "nvidia/nemotron-3-ultra-550b-a55b:free"
    private val history = JSONArray()
    private lateinit var box: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var send: Button

    private val prefs by lazy { getSharedPreferences("cfg", Context.MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        box = findViewById(R.id.messages)
        scroll = findViewById(R.id.scroll)
        input = findViewById(R.id.input)
        send = findViewById(R.id.btnSend)

        send.setOnClickListener { sendMessage() }
        findViewById<Button>(R.id.btnSettings).setOnClickListener { showSettings() }
        findViewById<Button>(R.id.btnClear).setOnClickListener {
            box.removeAllViews()
            while (history.length() > 0) history.remove(0)
        }
        if (prefs.getString("key", "").isNullOrEmpty()) showSettings()
    }

    private fun showSettings() {
        val pad = (16 * resources.displayMetrics.density).toInt()
        val lay = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(pad, pad, pad, 0) }
        val url = EditText(this).apply {
            hint = "Base URL (например https://.../v1)"
            setText(prefs.getString("url", defaultUrl))
        }
        val key = EditText(this).apply {
            hint = "API-ключ"
            setText(prefs.getString("key", ""))
        }
        val mdl = EditText(this).apply {
            hint = "Модель"
            setText(prefs.getString("model", defaultModel))
        }
        lay.addView(url); lay.addView(key); lay.addView(mdl)
        AlertDialog.Builder(this).setTitle("Настройки API").setView(lay)
            .setPositiveButton("Сохранить") { _, _ ->
                prefs.edit().putString("url", url.text.toString().trim())
                    .putString("key", key.text.toString().trim())
                    .putString("model", mdl.text.toString().trim()).apply()
            }.setNegativeButton("Отмена", null).show()
    }

    private fun addBubble(text: String, mine: Boolean): TextView {
        val d = resources.displayMetrics.density
        val tv = TextView(this).apply {
            this.text = text
            textSize = 16f
            setTextIsSelectable(true)
            setPadding((12 * d).toInt(), (8 * d).toInt(), (12 * d).toInt(), (8 * d).toInt())
            setBackgroundColor(if (mine) Color.parseColor("#CFE8FF") else Color.parseColor("#EDEDED"))
            setTextColor(Color.BLACK)
        }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, (4 * d).toInt(), 0, (4 * d).toInt())
        lp.gravity = if (mine) Gravity.END else Gravity.START
        box.addView(tv, lp)
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
        return tv
    }

    private fun sendMessage() {
        val text = input.text.toString().trim()
        if (text.isEmpty()) return
        val base = prefs.getString("url", defaultUrl)!!.trimEnd('/')
        val key = prefs.getString("key", "")!!
        val model = prefs.getString("model", defaultModel)!!
        if (base.isEmpty() || key.isEmpty()) { showSettings(); return }

        input.setText("")
        send.isEnabled = false
        addBubble(text, true)
        history.put(JSONObject().put("role", "user").put("content", text))
        val pending = addBubble("…", false)

        thread {
            val result = try {
                val endpoint = if (base.endsWith("/chat/completions")) base else "$base/chat/completions"
                val conn = URL(endpoint).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 20000
                conn.readTimeout = 180000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", "Bearer $key")
                val body = JSONObject().put("model", model).put("messages", history)
                conn.outputStream.use { it.write(body.toString().toByteArray()) }
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else conn.errorStream
                val raw = stream.bufferedReader().use { it.readText() }
                if (code in 200..299) {
                    val answer = JSONObject(raw).getJSONArray("choices").getJSONObject(0)
                        .getJSONObject("message").getString("content")
                    history.put(JSONObject().put("role", "assistant").put("content", answer))
                    answer
                } else "Ошибка $code: $raw"
            } catch (e: Exception) {
                "Ошибка: ${e.message}"
            }
            runOnUiThread {
                pending.text = result
                send.isEnabled = true
                scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
            }
        }
    }
}
