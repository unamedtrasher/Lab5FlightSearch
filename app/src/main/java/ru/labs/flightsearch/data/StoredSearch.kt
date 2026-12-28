package ru.labs.flightsearch.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import ru.labs.flightsearch.domain.SearchHistory

private val Context.searchStore by preferencesDataStore("search")

class StoredSearch(context: Context) : SearchHistory {
    private val store = context.applicationContext.searchStore
    private val key = stringPreferencesKey("departure_iata")

    override suspend fun read() = store.data.first()[key]

    override suspend fun save(code: String?) {
        store.edit { preferences ->
            if (code == null) preferences.remove(key) else preferences[key] = code
        }
    }
}
