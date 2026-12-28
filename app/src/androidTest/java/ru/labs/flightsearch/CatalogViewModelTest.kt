package ru.labs.flightsearch

import android.database.sqlite.SQLiteException
import androidx.lifecycle.viewModelScope
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import ru.labs.flightsearch.data.CityDirectory
import ru.labs.flightsearch.data.FlightDatabase
import ru.labs.flightsearch.data.RoomFlightRepository
import ru.labs.flightsearch.domain.FlightRepository
import ru.labs.flightsearch.domain.Route
import ru.labs.flightsearch.domain.SearchHistory
import ru.labs.flightsearch.ui.CatalogState
import ru.labs.flightsearch.ui.CatalogViewModel

@RunWith(AndroidJUnit4::class)
class CatalogViewModelTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val file = "catalog_view_model_test.db"
    private lateinit var db: FlightDatabase
    private lateinit var repo: FlightRepository
    private lateinit var model: CatalogViewModel
    private val saved = CompletableDeferred<String?>()
    private val history = object : SearchHistory {
        override suspend fun read() = saved.await()
        override suspend fun save(code: String?) = Unit
    }

    @Before
    fun open() {
        context.deleteDatabase(file)
        db = FlightDatabase.create(context, file)
        repo = RoomFlightRepository(db.flights(), CityDirectory(context.resources.getStringArray(R.array.airport_cities)))
    }

    @After
    fun close() {
        model.viewModelScope.cancel()
        db.close()
        context.deleteDatabase(file)
    }

    @Test
    fun restoredCodeLoadsCurrentRoutes() = runBlocking {
        saved.complete("SVO")
        model = CatalogViewModel(repo, history)
        val state = withTimeout(20000) {
            model.state.first { it is CatalogState.Departures } as CatalogState.Departures
        }
        assertEquals("SVO", model.text)
        assertEquals(32, state.routes.size)
    }

    @Test
    fun typingWinsOverLateRestore() = runBlocking {
        model = CatalogViewModel(repo, history)
        model.edit("zzz")
        saved.complete("MUC")
        val state = withTimeout(20000) {
            model.state.first { it is CatalogState.Suggestions } as CatalogState.Suggestions
        }
        assertEquals("zzz", model.text)
        assertTrue(state.airports.isEmpty())
    }

    @Test
    fun retryRestoresFavoritesAfterReadFailure() = runBlocking {
        saved.complete(null)
        val failingOnce = object : FlightRepository by repo {
            private var failed = false
            override fun favorites() = if (failed) repo.favorites() else flow<List<Route>> {
                failed = true
                throw SQLiteException()
            }
        }
        model = CatalogViewModel(failingOnce, history)
        withTimeout(20000) {
            model.state.first { it is CatalogState.Error }
            model.retry()
            model.state.first { it is CatalogState.Favorites }
        }
        assertEquals("", model.text)
    }
}
