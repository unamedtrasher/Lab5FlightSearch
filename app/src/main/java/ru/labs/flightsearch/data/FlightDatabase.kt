package ru.labs.flightsearch.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [Airport::class, Flight::class, FavoriteFlight::class],
    version = 1,
    exportSchema = true
)
abstract class FlightDatabase : RoomDatabase() {
    abstract fun flights(): FlightDao

    companion object {
        private const val FILE = "flight_search.db"

        fun create(context: Context, name: String = FILE): FlightDatabase =
            Room.databaseBuilder(context.applicationContext, FlightDatabase::class.java, name)
                .createFromAsset(FILE)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        db.execSQL(
                            """
                            INSERT INTO flight (departureAirportId, arrivalAirportId)
                            SELECT origin.id, destination.id
                            FROM airport AS origin CROSS JOIN airport AS destination
                            WHERE origin.id <> destination.id
                            """.trimIndent()
                        )
                    }
                })
                .build()
    }
}
