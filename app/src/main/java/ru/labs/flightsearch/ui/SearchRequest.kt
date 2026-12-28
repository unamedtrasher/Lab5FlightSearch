package ru.labs.flightsearch.ui

data class SearchRequest(val text: String, val selected: Boolean = false, val attempt: Int = 0)
