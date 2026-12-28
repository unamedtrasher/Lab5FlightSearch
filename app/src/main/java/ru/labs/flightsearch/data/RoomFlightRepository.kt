package ru.labs.flightsearch.data

import ru.labs.flightsearch.domain.FlightRepository
import ru.labs.flightsearch.domain.Route

class RoomFlightRepository(
    private val dao: FlightDao,
    private val cities: CityDirectory
) : FlightRepository {
    override fun favorites() = dao.favorites()

    override suspend fun toggleFavorite(route: Route) {
        dao.toggleFavorite(route.departureCode, route.arrivalCode)
    }

    override fun suggestions(query: String) = query.trim().let { text ->
        val escaped = text.replace("!", "!!").replace("%", "!%").replace("_", "!_")
        dao.suggestions("%$escaped%", cities.matchingCodes(text), if (text.isEmpty()) 5 else -1)
    }

    override fun statistics() = dao.statistics()

    override fun departures(code: String) = dao.departures(code.trim().uppercase())
}
