package com.example.polarai

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Онлайн-режим: Claude через Anthropic API (нужен интернет и API-ключ с console.anthropic.com) */
object OnlineAi {
    fun ask(key: String, text: String): String = try {
        val body = JSONObject()
            .put("model", "claude-sonnet-5-5")
            .put("max_tokens", 500)
            .put("system", "Ты весёлый помощник в приложении с играми про тюленей и пингвинов. Отвечай коротко по-русски.")
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", text)))
        val c = URL("https://api.anthropic.com/v1/messages").openConnection() as HttpURLConnection
        c.requestMethod = "POST"
        c.setRequestProperty("content-type", "application/json")
        c.setRequestProperty("x-api-key", key)
        c.setRequestProperty("anthropic-version", "2023-06-01")
        c.doOutput = true
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val stream = if (c.responseCode in 200..299) c.inputStream else c.errorStream
        val resp = stream.bufferedReader().readText()
        if (c.responseCode in 200..299)
            JSONObject(resp).getJSONArray("content").getJSONObject(0).getString("text")
        else "Ошибка ${c.responseCode}: $resp"
    } catch (e: Exception) {
        "Нет связи: ${e.message}"
    }
}
