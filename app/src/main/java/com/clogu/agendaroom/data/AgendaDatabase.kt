package com.clogu.agendaroom.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Delivery::class], version = 1, exportSchema = false)
abstract class AgendaDatabase : RoomDatabase() {
    abstract fun deliveries(): DeliveryDao

    companion object {
        @Volatile
        private var database: AgendaDatabase? = null

        fun get(context: Context): AgendaDatabase = database ?: synchronized(this) {
            database ?: Room.databaseBuilder(
                context.applicationContext,
                AgendaDatabase::class.java,
                "agenda.db",
            ).build().also { database = it }
        }
    }
}
