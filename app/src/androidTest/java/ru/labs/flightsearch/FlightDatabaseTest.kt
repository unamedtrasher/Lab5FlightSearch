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
import ru.labs.flightsearch.data.CityDirectory
import ru.labs.flightsearch.data.FlightDatabase
import ru.labs.flightsearch.data.RoomFlightRepository
import ru.labs.flightsearch.domain.CatalogStats

@RunWith(AndroidJUnit4::class)
class FlightDatabaseTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val cities = CityDirectory(context.resources.getStringArray(R.array.airport_cities))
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
        val repository = RoomFlightRepository(db.flights(), cities)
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
        val repository = RoomFlightRepository(db.flights(), cities)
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

    @Test
    fun suggestionsMatchCodesNamesAndCities() = runBlocking {
        val repo = RoomFlightRepository(db.flights(), cities)
        for (text in listOf(" svo ", "Sheremetyevo", "мОскВа", "Шереметьево", "Moscow")) {
            assertEquals("SVO", repo.suggestions(text).first().single().code)
        }
        assertEquals("MUC", repo.suggestions("munich").first().single().code)
        assertEquals("DUS", repo.suggestions("Dusseldorf").first().single().code)
    }

    @Test
    fun matchesAreOrderedByPassengerCount() = runBlocking {
        val repo = RoomFlightRepository(db.flights(), cities)
        assertEquals(listOf("AMS", "HAM", "BGY"), repo.suggestions("am").first().map { it.code })
        assertEquals(listOf("SVO", "MUC", "DUB", "LIS", "BRU"), repo.suggestions("").first().map { it.code })
    }

    @Test
    fun specialCharactersDoNotMatchEveryAirport() = runBlocking {
        val repo = RoomFlightRepository(db.flights(), cities)
        for (text in listOf("!%", "_", "%", "zzz")) {
            assertTrue(repo.suggestions(text).first().isEmpty())
        }
    }

    @Test
    fun allAirportCodesReturnTheirOwnCity() = runBlocking {
        val repo = RoomFlightRepository(db.flights(), cities)
        val codes = repo.departures("SVO").first().map { it.arrivalCode } + "SVO"
        for (code in codes) {
            assertTrue(cities.city(code).isNotBlank())
            assertTrue(repo.suggestions(code).first().any { it.code == code })
        }
    }

    @Test
    fun favoriteChangesAreReflectedInBothLists() = runBlocking {
        val repo = RoomFlightRepository(db.flights(), cities)
        val route = repo.departures("SVO").first().first()
        repo.toggleFavorite(route)
        val saved = repo.favorites().first().single()
        assertEquals(route.copy(isFavorite = true), saved)
        assertEquals(saved, repo.departures("SVO").first().first())
        repo.toggleFavorite(saved)
        assertTrue(repo.favorites().first().isEmpty())
        assertEquals(route, repo.departures("SVO").first().first())
    }

    @Test
    fun reverseDirectionsAreIndependent() = runBlocking {
        val dao = db.flights()
        dao.toggleFavorite("SVO", "MUC")
        dao.toggleFavorite("MUC", "SVO")
        assertEquals(listOf("MUC-SVO", "SVO-MUC"), dao.favorites().first().map { it.id })
        dao.toggleFavorite("SVO", "MUC")
        assertEquals("MUC-SVO", dao.favorites().first().single().id)
    }

    @Test
    fun invalidDirectionsCannotBeAdded() = runBlocking {
        val dao = db.flights()
        dao.toggleFavorite("SVO", "SVO")
        dao.toggleFavorite("SVO", "ZZZ")
        assertTrue(dao.favorites().first().isEmpty())
    }
}
