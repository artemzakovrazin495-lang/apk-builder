package com.example.appstore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

class StoreViewModel : ViewModel() {
    val sections = mutableStateMapOf<String, List<StoreApp>>()
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var query by mutableStateOf("")
    var suggestions by mutableStateOf<List<String>>(emptyList())
    var results by mutableStateOf<List<StoreApp>>(emptyList())
    var searched by mutableStateOf(false)

    private var suggestJob: Job? = null

    /** true — есть что скачать (Aptoide/F-Droid); если сети нет, считаем доступным, чтобы не прятать всё. */
    val avail = mutableStateMapOf<Long, Boolean>()
    var onlyAvailable by mutableStateOf(true)
    var lens by mutableStateOf(LensMaterial.GLASS)
    private val gate = Semaphore(4)

    fun checkAvailability(apps: List<StoreApp>) {
        apps.forEach { a ->
            if (avail.containsKey(a.id)) return@forEach
            viewModelScope.launch {
                gate.withPermit {
                    if (avail.containsKey(a.id)) return@withPermit
                    val r = try { Repo.resolve(a) } catch (e: Exception) { null }
                    avail[a.id] = r == null || !r.complete || r.local != null || r.fdroidPkg != null || r.aptoide != null
                }
            }
        }
    }

    fun visible(apps: List<StoreApp>): List<StoreApp> =
        if (!onlyAvailable) apps else apps.filter { avail[it.id] == true }

    fun pending(apps: List<StoreApp>): Boolean = onlyAvailable && apps.any { avail[it.id] == null }

    fun loadSections(list: List<Section>) {
        list.forEach { s ->
            if (!sections.containsKey(s.term)) {
                viewModelScope.launch {
                    try {
                        sections[s.term] = if (s.picks.isNotEmpty()) Repo.curated(s.picks) else Repo.search(s.term, 12)
                        if (!s.alwaysShow) checkAvailability(sections[s.term].orEmpty())
                    } catch (e: Exception) {
                        error = e.message ?: "Ошибка сети"
                    }
                }
            }
        }
    }

    fun onQueryChange(q: String) {
        query = q
        searched = false
        suggestJob?.cancel()
        if (q.isBlank()) {
            suggestions = emptyList()
            return
        }
        suggestJob = viewModelScope.launch {
            delay(250)
            suggestions = try {
                Repo.search(q.trim(), 10).map { it.name }.distinct().take(9)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    fun search(q: String) {
        viewModelScope.launch {
            loading = true
            error = null
            searched = true
            try {
                var iosErr: Exception? = null
                val ios = try { Repo.search(q, 25) } catch (e: Exception) { iosErr = e; emptyList() }
                val apt = Repo.searchAptoide(q, 20)
                iosErr?.let { if (ios.isEmpty() && apt.isEmpty()) throw it }
                val seenNames = ios.map { it.name.lowercase().substringBefore(":").trim() }.toSet()
                val seenPkgs = ios.map { it.bundleId.lowercase() }.toSet()
                // приложения, которых нет в каталоге App Store, добавляем из Aptoide
                results = ios + apt.filter {
                    it.bundleId.lowercase() !in seenPkgs && it.name.lowercase().substringBefore(":").trim() !in seenNames
                }
                checkAvailability(results)
            } catch (e: Exception) {
                results = emptyList()
                error = e.message ?: "Ошибка сети"
            }
            loading = false
        }
    }

    fun clearSearch() {
        suggestJob?.cancel()
        query = ""
        suggestions = emptyList()
        results = emptyList()
        searched = false
        error = null
    }
}
