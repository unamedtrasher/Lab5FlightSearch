package ru.labs.flightsearch.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import ru.labs.flightsearch.domain.FlightRepository

class CatalogViewModel(private val repository: FlightRepository) : ViewModel() {
    private val request = MutableStateFlow(SearchRequest(""))
    val text: String get() = request.value.text

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = request.flatMapLatest { current ->
        results(current).catch { emit(CatalogState.Error) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CatalogState.Loading)

    private fun results(current: SearchRequest): Flow<CatalogState> =
        if (current.selected) {
            repository.departures(current.text).map { CatalogState.Departures(current.text, it) }
        } else {
            repository.suggestions(current.text).map { CatalogState.Suggestions(current.text, it) }
        }

    fun edit(text: String) {
        request.value = SearchRequest(text)
    }

    fun select(code: String) {
        request.value = SearchRequest(code, selected = true)
    }
}
