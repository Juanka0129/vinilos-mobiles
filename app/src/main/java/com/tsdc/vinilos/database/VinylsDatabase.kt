package com.tsdc.vinilos.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [AlbumEntity::class, ArtistEntity::class, CollectorEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class VinylsDatabase : RoomDatabase() {

    abstract fun albumDao(): AlbumDao
    abstract fun artistDao(): ArtistDao
    abstract fun collectorDao(): CollectorDao

    companion object {
        @Volatile
        private var INSTANCE: VinylsDatabase? = null

        fun getInstance(context: Context): VinylsDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    VinylsDatabase::class.java,
                    "vinyls.db"
                ).build().also { INSTANCE = it }
            }

        /** Retorna la instancia si ya fue inicializada, null si no (ej. tests unitarios JVM). */
        fun getOrNull(): VinylsDatabase? = INSTANCE
    }
}
