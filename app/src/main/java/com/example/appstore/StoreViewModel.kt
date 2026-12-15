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

class StoreViewModel : ViewModel() {
    val sections = mutableStateMapOf<String, List<StoreApp>>()
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var query by mutableStateOf("")
    var suggestions by mutableStateOf<List<String>>(emptyList())
    var results by mutableStateOf<List<StoreApp>>(emptyList())
    var searched by mutableStateOf(false)

    private var suggestJob: Job? = null

    fun loadSections(list: List<Section>) {
        list.forEach { s ->
            if (!sections.containsKey(s.term)) {
                viewModelScope.launch {
                    try {
                        sections[s.term] = Repo.search(s.term, 12)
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
                results = Repo.search(q, 25)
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
