package ru.labs.flightsearch.domain

interface SearchHistory {
    suspend fun read(): String?
    suspend fun save(code: String?)
}
