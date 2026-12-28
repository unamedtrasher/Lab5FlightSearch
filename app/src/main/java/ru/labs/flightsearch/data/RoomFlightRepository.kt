package ru.labs.flightsearch.data

import ru.labs.flightsearch.domain.FlightRepository

class RoomFlightRepository(private val dao: FlightDao) : FlightRepository {
    override fun statistics() = dao.statistics()

    override fun departures(code: String) = dao.departures(code.trim().uppercase())
}
