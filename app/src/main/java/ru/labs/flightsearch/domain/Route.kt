package ru.labs.flightsearch.domain

data class Route(
    val departureCode: String,
    val departureName: String,
    val arrivalCode: String,
    val arrivalName: String,
    val isFavorite: Boolean
) {
    val id: String get() = "$departureCode-$arrivalCode"
}
