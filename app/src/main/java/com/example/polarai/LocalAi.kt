package com.example.polarai

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import java.io.File

/** Офлайн-ИИ. Модель кладётся в: /sdcard/Android/data/com.example.polarai/files/model.task */
class LocalAi(private val ctx: Context) {
    private var llm: LlmInference? = null

    val modelFile: File get() = File(ctx.getExternalFilesDir(null), "model.task")

    fun load(): Boolean {
        if (!modelFile.exists()) return false
        return try {
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelFile.absolutePath)
                .setMaxTokens(512)
                .build()
            llm = LlmInference.createFromOptions(ctx, options)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun ask(text: String): String {
        val m = llm ?: return "Модель не загружена. Положи model.task в ${modelFile.parent}. " +
            "Игры всё равно работают: напиши «тюлени», «пингвины» или секретное слово."
        return try {
            m.generateResponse(
                "Ты весёлый помощник в приложении с играми про тюленей и пингвинов. " +
                    "Отвечай коротко по-русски.\nПользователь: $text\nОтвет:"
            )
        } catch (e: Exception) {
            "Ошибка модели: ${e.message}"
        }
    }
}
