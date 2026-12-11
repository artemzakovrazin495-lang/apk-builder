package com.example.mtkrender

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.os.Process
import android.provider.Settings
import android.util.Log
import android.view.Choreographer
import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import com.example.mtkrender.ios.IosShellActivity

class MainActivity : Activity(), SurfaceHolder.Callback, Choreographer.FrameCallback {

    private lateinit var surfaceView: SurfaceView
    private lateinit var hint: PerfHint
    private var frameLoop = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hint = PerfHint(this)
        surfaceView = SurfaceView(this)

        val root = FrameLayout(this)
        root.addView(surfaceView, FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)
        val bar = android.widget.LinearLayout(this)
        bar.orientation = android.widget.LinearLayout.VERTICAL
        bar.addView(Button(this).apply {
            text = "iOS-скин"
            setOnClickListener { startActivity(Intent(this@MainActivity, IosShellActivity::class.java)) }
        })
        var vsyncOn = true
        bar.addView(Button(this).apply {
            text = "VSync: ON"
            setOnClickListener {
                vsyncOn = !vsyncOn
                Native.setSwapInterval(if (vsyncOn) 1 else 0)
                text = "VSync: " + (if (vsyncOn) "ON" else "OFF")
            }
        })
        var paceOn = false
        bar.addView(Button(this).apply {
            text = "Pacing: OFF"
            setOnClickListener {
                paceOn = !paceOn
                Native.setPacing(paceOn)
                text = "Pacing: " + (if (paceOn) "ON" else "OFF")
            }
        })
        bar.addView(Button(this).apply {
            text = "Песочница iOS 16/26"
            setOnClickListener { startActivity(Intent(this@MainActivity, SandboxActivity::class.java)) }
        })
        root.addView(bar, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT))
        setContentView(root)

        surfaceView.holder.addCallback(this)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)

        startForegroundService(Intent(this, KeepAliveService::class.java))
        requestBatteryWhitelist()
        Log.i("mtkrender", "CPU:\n" + Native.cpuInfo())
    }

    private fun requestBatteryWhitelist() {
        val pm = getSystemService(PowerManager::class.java)
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            )
        }
    }

    // --- Surface ---
    override fun surfaceCreated(holder: SurfaceHolder) {
        holder.surface.setFrameRate(120f, Surface.FRAME_RATE_COMPATIBILITY_DEFAULT)
        Native.start(holder.surface, 1)
        Native.setFrameRate(120f)
        val tid = Native.renderTid()
        if (tid > 0) {
            Process.setThreadPriority(tid, Process.THREAD_PRIORITY_URGENT_DISPLAY)
            Log.i("mtkrender", "render tid=$tid cpus=${Native.affinityMask(tid)}")
            hint.start(intArrayOf(tid, Process.myTid()), 8_333_333L)   // цель 120 Гц
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        hint.stop()
        Native.stop()
    }

    // --- Отчёты ADPF каждый кадр ---
    override fun doFrame(frameTimeNanos: Long) {
        if (!frameLoop) return
        hint.report(Native.lastFrameNs())
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onResume() {
        super.onResume()
        frameLoop = true
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onPause() {
        frameLoop = false
        Choreographer.getInstance().removeFrameCallback(this)
        super.onPause()
    }
}
