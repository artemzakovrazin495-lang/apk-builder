package com.example.wifihelper

import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.URL
import kotlin.concurrent.thread

class MainActivity : AppCompatActivity() {
    private lateinit var info: TextView
    private lateinit var speed: TextView
    private lateinit var tips: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        info = findViewById(R.id.info)
        speed = findViewById(R.id.speed)
        tips = findViewById(R.id.tips)
        findViewById<Button>(R.id.refresh).setOnClickListener { refresh() }
        findViewById<Button>(R.id.test).setOnClickListener { speedTest() }
        findViewById<Button>(R.id.settings).setOnClickListener {
            startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    @Suppress("DEPRECATION")
    private fun refresh() {
        val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
        val w = wm.connectionInfo
        if (!wm.isWifiEnabled || w == null || w.networkId == -1) {
            info.text = "Wi-Fi не подключён"
            tips.text = ""
            return
        }
        val freq = w.frequency
        val band = if (freq > 4900) "5 ГГц" else "2.4 ГГц"
        val channel = if (freq > 4900) (freq - 5000) / 5 else (freq - 2407) / 5
        val level = WifiManager.calculateSignalLevel(w.rssi, 5)
        info.text = "Сигнал: ${w.rssi} dBm ($level/4)\n" +
                "Скорость линка: ${w.linkSpeed} Мбит/с\n" +
                "Диапазон: $band, канал $channel"

        val t = mutableListOf<String>()
        if (freq < 4900) t += "• Ты на 2.4 ГГц. Если роутер двухдиапазонный, подключись к сети 5 ГГц: она быстрее."
        if (w.rssi < -70) t += "• Сигнал слабый. Подойди ближе к роутеру или убери преграды (стены, зеркала)."
        if (w.linkSpeed in 1..50) t += "• Низкая скорость линка. Перезагрузи роутер и выбери менее загруженный канал в его настройках."
        if (t.isEmpty()) t += "• Соединение выглядит хорошо."
        tips.text = t.joinToString("\n")
    }

    private fun speedTest() {
        speed.text = "Тестирую..."
        thread {
            try {
                val c = URL("https://speed.cloudflare.com/__down?bytes=25000000").openConnection()
                c.connectTimeout = 5000
                c.readTimeout = 8000
                val buf = ByteArray(64 * 1024)
                var total = 0L
                val start = System.nanoTime()
                c.getInputStream().use { s ->
                    while (true) {
                        val n = s.read(buf)
                        if (n < 0) break
                        total += n
                        if (System.nanoTime() - start > 8_000_000_000L) break
                    }
                }
                val sec = (System.nanoTime() - start) / 1e9
                val mbps = total * 8 / 1e6 / sec
                runOnUiThread { speed.text = "Скачивание: %.1f Мбит/с".format(mbps) }
            } catch (e: Exception) {
                runOnUiThread { speed.text = "Ошибка теста: ${e.message}" }
            }
        }
    }
}
