package ru.labs.flightsearch

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.labs.flightsearch.data.FlightDatabase
import ru.labs.flightsearch.data.RoomFlightRepository
import ru.labs.flightsearch.domain.CatalogStats

@RunWith(AndroidJUnit4::class)
class FlightDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val testFile = "flight_search_test.db"
    private lateinit var db: FlightDatabase

    @Before
    fun open() {
        context.deleteDatabase(testFile)
        db = FlightDatabase.create(context, testFile)
    }

    @After
    fun close() {
        db.close()
        context.deleteDatabase(testFile)
    }

    @Test
    fun assetCreatesCompleteCatalog() = runBlocking {
        assertEquals(CatalogStats(33, 1056, 0), db.flights().statistics().first())
    }

    @Test
    fun allAirportsHaveDistinctNonCircularRoutes() = runBlocking {
        val repository = RoomFlightRepository(db.flights())
        val codes = repository.departures("SVO").first().map { it.arrivalCode } + "SVO"
        assertEquals(33, codes.toSet().size)
        for (code in codes) {
            val routes = repository.departures(code).first()
            assertEquals(32, routes.size)
            assertEquals(codes.toSet() - code, routes.map { it.arrivalCode }.toSet())
            assertTrue(routes.all { it.departureCode == code && !it.isFavorite })
        }
    }

    @Test
    fun normalizedCodeReturnsMostPopularDestinationFirst() = runBlocking {
        val repository = RoomFlightRepository(db.flights())
        assertEquals("SVO-MUC", repository.departures(" svo ").first().first().id)
        assertTrue(repository.departures("ZZZ").first().isEmpty())
    }

    @Test
    fun reopeningKeepsRoutesAndFavorites() = runBlocking {
        db.flights().statistics().first()
        db.openHelper.writableDatabase.execSQL(
            "INSERT INTO favorite (departure_code, destination_code) VALUES ('SVO', 'MUC')"
        )
        db.close()
        db = FlightDatabase.create(context, testFile)
        assertEquals(CatalogStats(33, 1056, 1), db.flights().statistics().first())
        assertTrue(db.flights().departures("SVO").first().first().isFavorite)
    }
}
