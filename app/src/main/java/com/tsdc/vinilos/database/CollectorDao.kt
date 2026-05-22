package com.tsdc.vinilos.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface CollectorDao {

    @Query("SELECT * FROM collectors")
    suspend fun getAll(): List<CollectorEntity>

    @Query("SELECT * FROM collectors WHERE id = :id")
    suspend fun getById(id: Int): CollectorEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(collectors: List<CollectorEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(collector: CollectorEntity)

    @Query("DELETE FROM collectors")
    suspend fun deleteAll()
}
