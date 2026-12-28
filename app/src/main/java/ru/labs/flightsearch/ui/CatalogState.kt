package ru.labs.flightsearch.ui

import ru.labs.flightsearch.domain.AirportOption
import ru.labs.flightsearch.domain.Route

sealed interface CatalogState {
    data object Loading : CatalogState
    data object Error : CatalogState
    data class Suggestions(val query: String, val airports: List<AirportOption>) : CatalogState
    data class Favorites(val routes: List<Route>) : CatalogState
    data class Departures(val code: String, val routes: List<Route>) : CatalogState
}
