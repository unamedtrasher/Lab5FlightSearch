package ru.labs.flightsearch.ui

import ru.labs.flightsearch.domain.CatalogStats
import ru.labs.flightsearch.domain.Route

sealed interface CatalogState {
    data object Loading : CatalogState
    data object Error : CatalogState
    data class Ready(
        val stats: CatalogStats,
        val code: String,
        val routes: List<Route>
    ) : CatalogState
}
