package ru.labs.flightsearch.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ru.labs.flightsearch.domain.FlightRepository
import ru.labs.flightsearch.domain.Route
import ru.labs.flightsearch.domain.SearchHistory

class CatalogViewModel(
    private val repository: FlightRepository,
    private val history: SearchHistory
) : ViewModel() {
    private val request = MutableStateFlow<SearchRequest?>(null)
    private val failures = Channel<Unit>(Channel.CONFLATED)
    val storageErrors = failures.receiveAsFlow()
    val text: String get() = request.value?.text.orEmpty()

    init {
        viewModelScope.launch {
            val code = try {
                history.read()
            } catch (error: java.io.IOException) {
                failures.trySend(Unit)
                null
            }
            request.compareAndSet(null, SearchRequest(code.orEmpty(), selected = !code.isNullOrBlank()))
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = request.filterNotNull().flatMapLatest { current ->
        flow { emitAll(results(current)) }.catch { emit(CatalogState.Error) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CatalogState.Loading)

    private fun results(current: SearchRequest): Flow<CatalogState> = when {
        current.text.isBlank() -> repository.favorites().map { CatalogState.Favorites(it) }
        current.selected -> repository.departures(current.text).map { CatalogState.Departures(current.text, it) }
        else -> repository.suggestions(current.text).map { CatalogState.Suggestions(current.text, it) }
    }

    fun retry() {
        val current = request.value ?: return
        request.value = current.copy(attempt = current.attempt + 1)
    }

    fun edit(text: String) {
        request.value = SearchRequest(text)
        if (text.isBlank()) persist { history.save(null) }
    }

    fun select(code: String) {
        request.value = SearchRequest(code, selected = true)
        persist { history.save(code) }
    }

    fun toggle(route: Route) = persist { repository.toggleFavorite(route) }

    private fun persist(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                failures.trySend(Unit)
            }
        }
    }
}
