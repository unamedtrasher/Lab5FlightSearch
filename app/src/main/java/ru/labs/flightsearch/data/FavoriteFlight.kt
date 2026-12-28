package ru.labs.flightsearch.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorite")
data class FavoriteFlight(
    @ColumnInfo(name = "departure_code") val departure: String,
    @ColumnInfo(name = "destination_code") val destination: String,
    @PrimaryKey(autoGenerate = true) val id: Int = 0
)
