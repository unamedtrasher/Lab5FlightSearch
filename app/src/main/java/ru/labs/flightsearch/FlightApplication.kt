package ru.labs.flightsearch

import android.app.Application
import ru.labs.flightsearch.data.FlightDatabase
import ru.labs.flightsearch.data.RoomFlightRepository
import ru.labs.flightsearch.domain.FlightRepository

class FlightApplication : Application() {
    val repository: FlightRepository by lazy {
        RoomFlightRepository(FlightDatabase.create(this).flights())
    }
}
