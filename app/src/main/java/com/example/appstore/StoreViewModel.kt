package com.example.appstore

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

class StoreViewModel : ViewModel() {
    val feeds = mutableStateMapOf<Tab, List<StoreApp>>()
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    var query by mutableStateOf("")
    var results by mutableStateOf<List<StoreApp>>(emptyList())
    var searched by mutableStateOf(false)

    private val cache = HashMap<String, List<StoreApp>>()

    private suspend fun cached(q: String): List<StoreApp> =
        cache[q] ?: Repo.search(q).also { cache[q] = it }

    fun loadFeed(tab: Tab) {
        val q = tab.query ?: return
        if (feeds.containsKey(tab)) return
        viewModelScope.launch {
            loading = true
            error = null
            try {
                feeds[tab] = cached(q)
            } catch (e: Exception) {
                error = e.message ?: "Ошибка сети"
            }
            loading = false
        }
    }

    fun search(q: String) {
        viewModelScope.launch {
            loading = true
            error = null
            searched = true
            try {
                results = cached(q)
            } catch (e: Exception) {
                results = emptyList()
                error = e.message ?: "Ошибка сети"
            }
            loading = false
        }
    }

    fun clearSearch() {
        query = ""
        results = emptyList()
        searched = false
        error = null
    }
}
