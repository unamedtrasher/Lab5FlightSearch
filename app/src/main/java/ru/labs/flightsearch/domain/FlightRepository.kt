package ru.labs.flightsearch.domain

import kotlinx.coroutines.flow.Flow

interface FlightRepository {
    fun statistics(): Flow<CatalogStats>
    fun departures(code: String): Flow<List<Route>>
}
