package com.example.appstoreclone

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rv = RecyclerView(this)
        rv.layoutManager = LinearLayoutManager(this)
        rv.setBackgroundColor(0xFF000000.toInt())
        val items = listOf(
            "EA SPORTS FC Mobile" to "Спорт",
            "8 Ball Pool" to "Спорт",
            "Township" to "Головоломка",
            "Microsoft Authenticator" to "Бизнес",
            "My Centra" to "Покупки"
        )
        rv.adapter = AppAdapter(items)
        setContentView(rv)
    }
}
