package ru.labs.flightsearch.domain

import kotlinx.coroutines.flow.Flow

interface FlightRepository {
    fun favorites(): Flow<List<Route>>
    suspend fun toggleFavorite(route: Route)
    fun suggestions(query: String): Flow<List<AirportOption>>
    fun statistics(): Flow<CatalogStats>
    fun departures(code: String): Flow<List<Route>>
}
