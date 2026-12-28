package ru.labs.flightsearch.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "flight",
    primaryKeys = ["departureAirportId", "arrivalAirportId"],
    indices = [Index("arrivalAirportId")],
    foreignKeys = [
        ForeignKey(
            entity = Airport::class,
            parentColumns = ["id"],
            childColumns = ["departureAirportId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Airport::class,
            parentColumns = ["id"],
            childColumns = ["arrivalAirportId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Flight(val departureAirportId: Int, val arrivalAirportId: Int)
