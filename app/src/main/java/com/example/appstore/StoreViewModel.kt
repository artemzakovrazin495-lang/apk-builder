package com.example.appstore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class StoreViewModel : ViewModel() {
    var query by mutableStateOf("")
    var results by mutableStateOf<List<StoreApp>>(emptyList())
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    private val cache = mutableMapOf<String, List<StoreApp>>()

    fun load(q: String) {
        if (q.isBlank()) { results = emptyList(); return }
        viewModelScope.launch {
            loading = true
            error = null
            try {
                results = cache.getOrPut(q) { FDroidApi.search(q) }
            } catch (e: Exception) {
                results = emptyList()
                error = e.message ?: "Ошибка сети"
            }
            loading = false
        }
    }
}
