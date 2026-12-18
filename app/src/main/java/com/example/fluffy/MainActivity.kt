package com.example.fluffy

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity(), Net.Callback {

    private lateinit var net: Net
    private var game: Game? = null
    private var gameView: GameView? = null
    private var statusView: TextView? = null
    private var roomsBox: LinearLayout? = null
    private var pending = 0
    private val myName: String get() = Build.MODEL

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        net = Net(this, this)
        showMenu()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun showMenu() {
        net.stopAll()
        gameView = null
        game = null
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(dp(24), dp(16), dp(24), dp(16))
        root.setBackgroundColor(Color.rgb(30, 40, 70))

        val title = TextView(this)
        title.text = "Пушистики: охота за кристаллами"
        title.textSize = 24f
        title.setTextColor(Color.WHITE)
        root.addView(title)

        val hostBtn = Button(this)
        hostBtn.text = "Создать комнату"
        hostBtn.setOnClickListener { pending = 1; ensurePermissions() }
        root.addView(hostBtn)

        val joinBtn = Button(this)
        joinBtn.text = "Найти комнату рядом"
        joinBtn.setOnClickListener { pending = 2; ensurePermissions() }
        root.addView(joinBtn)

        val st = TextView(this)
        st.setTextColor(Color.WHITE)
        st.text = "Bluetooth и Wi-Fi должны быть включены. Интернет не нужен."
        root.addView(st)
        statusView = st

        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        root.addView(box)
        roomsBox = box

        val sv = ScrollView(this)
        sv.addView(root)
        setContentView(sv)
    }

    private fun needed(): List<String> {
        val l = ArrayList<String>()
        if (Build.VERSION.SDK_INT >= 31) {
            l.add(Manifest.permission.BLUETOOTH_ADVERTISE)
            l.add(Manifest.permission.BLUETOOTH_CONNECT)
            l.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT <= 32) {
            l.add(Manifest.permission.ACCESS_FINE_LOCATION)
            l.add(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            l.add(Manifest.permission.NEARBY_WIFI_DEVICES)
        }
        return l
    }

    private fun ensurePermissions() {
        val missing = needed().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) proceed() else requestPermissions(missing.toTypedArray(), 1)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (grantResults.isNotEmpty() && grantResults.all { it == PackageManager.PERMISSION_GRANTED }) {
            proceed()
        } else {
            Toast.makeText(this, "Нужны все разрешения для игры по Bluetooth", Toast.LENGTH_LONG).show()
        }
    }

    private fun proceed() {
        if (pending == 1) startHost() else if (pending == 2) startJoin()
    }

    private fun startHost() {
        val g = Game()
        g.mySlot = g.addPlayer("host")
        game = g
        net.startHost("Комната: $myName")
        val v = GameView(this, g, net, true, null)
        gameView = v
        setContentView(v)
    }

    private fun startJoin() {
        roomsBox?.removeAllViews()
        statusView?.text = "Ищем комнаты рядом…"
        net.startJoin()
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onBackPressed() {
        if (gameView != null) showMenu() else super.onBackPressed()
    }

    override fun onDestroy() {
        net.stopAll()
        super.onDestroy()
    }

    // ---- Net.Callback ----
    override fun onStatus(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
        statusView?.text = text
    }

    override fun onRoomFound(id: String, name: String) {
        val box = roomsBox ?: return
        if (box.findViewWithTag<Button>(id) != null) return
        val b = Button(this)
        b.tag = id
        b.text = "Войти: $name"
        b.setOnClickListener {
            statusView?.text = "Подключаемся…"
            net.connectTo(id, myName)
        }
        box.addView(b)
    }

    override fun onRoomLost(id: String) {
        val box = roomsBox ?: return
        val v = box.findViewWithTag<Button>(id)
        if (v != null) box.removeView(v)
    }

    override fun onClientJoined(id: String) {
        val g = game ?: return
        val slot = g.addPlayer(id)
        net.send(id, "W;$slot")
    }

    override fun onClientLeft(id: String) {
        game?.removePlayer(id)
    }

    override fun onConnectedToHost(hostId: String) {
        val g = Game()
        game = g
        val v = GameView(this, g, net, false, hostId)
        gameView = v
        setContentView(v)
    }

    override fun onDisconnectedFromHost() {
        Toast.makeText(this, "Связь с хостом потеряна", Toast.LENGTH_LONG).show()
        showMenu()
    }

    override fun onMessage(from: String, msg: String) {
        val g = game ?: return
        val f = msg.split(";")
        when (f[0]) {
            "I" -> if (f.size >= 4) g.setInput(from, f[1] == "1", f[2] == "1", f[3] == "1")
            "W" -> if (f.size >= 2) g.mySlot = f[1].toIntOrNull() ?: -1
            "S" -> g.applyState(msg)
        }
    }
}
