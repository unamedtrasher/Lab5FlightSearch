package ru.labs.flightsearch

import android.app.Application
import ru.labs.flightsearch.data.CityDirectory
import ru.labs.flightsearch.data.FlightDatabase
import ru.labs.flightsearch.data.RoomFlightRepository
import ru.labs.flightsearch.data.StoredSearch
import ru.labs.flightsearch.domain.FlightRepository

class FlightApplication : Application() {
    val history by lazy { StoredSearch(this) }
    val cities by lazy { CityDirectory(resources.getStringArray(R.array.airport_cities)) }

    val repository: FlightRepository by lazy {
        RoomFlightRepository(FlightDatabase.create(this).flights(), cities)
    }
}
