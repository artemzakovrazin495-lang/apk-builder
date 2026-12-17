package com.example.appstore

import com.google.android.gms.tasks.Task
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
}

/** Перевод на устройстве (ML Kit). Модель языка скачивается при первом использовании. */
object Translator {
    suspend fun translate(text: String, targetTag: String): String {
        val target = TranslateLanguage.fromLanguageTag(targetTag)
            ?: throw IllegalStateException("Язык не поддерживается")
        val detected = LanguageIdentification.getClient().identifyLanguage(text).await()
        val source = if (detected == "und") TranslateLanguage.ENGLISH
        else TranslateLanguage.fromLanguageTag(detected)
            ?: throw IllegalStateException("Исходный язык не поддерживается")
        if (source == target) return text
        val tr = Translation.getClient(
            TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build()
        )
        try {
            tr.downloadModelIfNeeded().await()
            return tr.translate(text).await()
        } finally {
            tr.close()
        }
    }
}
