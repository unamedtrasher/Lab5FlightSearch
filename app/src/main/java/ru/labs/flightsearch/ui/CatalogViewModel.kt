package ru.labs.flightsearch.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import ru.labs.flightsearch.domain.FlightRepository

class CatalogViewModel(repository: FlightRepository) : ViewModel() {
    private val sampleCode = "SVO"

    val state = combine(repository.statistics(), repository.departures(sampleCode)) { stats, routes ->
        val result: CatalogState = CatalogState.Ready(stats, sampleCode, routes)
        result
    }.catch {
        emit(CatalogState.Error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CatalogState.Loading)
}
