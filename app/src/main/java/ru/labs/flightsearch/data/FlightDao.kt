package ru.labs.flightsearch.data

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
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

    @Query("""
        SELECT origin.iata_code AS departureCode, origin.name AS departureName,
               destination.iata_code AS arrivalCode, destination.name AS arrivalName,
               1 AS isFavorite
        FROM favorite
        JOIN airport AS origin ON origin.iata_code = favorite.departure_code
        JOIN airport AS destination ON destination.iata_code = favorite.destination_code
        ORDER BY favorite.id DESC
    """)
    fun favorites(): Flow<List<Route>>

    @Query("""
        DELETE FROM favorite
        WHERE departure_code = :origin AND destination_code = :destination
    """)
    suspend fun removeFavorite(origin: String, destination: String): Int

    @Query("""
        INSERT INTO favorite (departure_code, destination_code)
        SELECT a.iata_code, b.iata_code FROM flight
        JOIN airport AS a ON flight.departureAirportId = a.id
        JOIN airport AS b ON flight.arrivalAirportId = b.id
        WHERE a.iata_code = :origin AND b.iata_code = :destination
    """)
    suspend fun insertFavorite(origin: String, destination: String)

    @Transaction
    suspend fun toggleFavorite(origin: String, destination: String) {
        if (removeFavorite(origin, destination) == 0) insertFavorite(origin, destination)
    }
}
