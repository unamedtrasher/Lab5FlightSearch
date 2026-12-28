package ru.labs.flightsearch.data

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import ru.labs.flightsearch.domain.AirportOption
import ru.labs.flightsearch.domain.CatalogStats
import ru.labs.flightsearch.domain.Route

@Dao
interface FlightDao {
    @Query("""
        SELECT iata_code AS code, name FROM airport
        WHERE iata_code LIKE :pattern ESCAPE '!'
           OR name LIKE :pattern ESCAPE '!'
           OR iata_code IN (:cityCodes)
        ORDER BY passengers DESC, iata_code
        LIMIT :limit
    """)
    fun suggestions(pattern: String, cityCodes: List<String>, limit: Int): Flow<List<AirportOption>>

    @Query("""
        SELECT (SELECT COUNT(*) FROM airport) AS airports,
               (SELECT COUNT(*) FROM flight) AS routes,
               (SELECT COUNT(*) FROM favorite) AS favorites
    """)
    fun statistics(): Flow<CatalogStats>

    @Query("""
        SELECT origin.iata_code AS departureCode, origin.name AS departureName,
               destination.iata_code AS arrivalCode, destination.name AS arrivalName,
               EXISTS(
                   SELECT 1 FROM favorite
                   WHERE departure_code = origin.iata_code
                     AND destination_code = destination.iata_code
               ) AS isFavorite
        FROM flight
        JOIN airport AS origin ON origin.id = flight.departureAirportId
        JOIN airport AS destination ON destination.id = flight.arrivalAirportId
        WHERE origin.iata_code = :code
        ORDER BY destination.passengers DESC, destination.iata_code
    """)
    fun departures(code: String): Flow<List<Route>>
}
