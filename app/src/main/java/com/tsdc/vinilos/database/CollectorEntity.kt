package com.tsdc.vinilos.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tsdc.vinilos.model.Collector

@Entity(tableName = "collectors")
data class CollectorEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val telephone: String,
    val email: String
)

fun Collector.toEntity(): CollectorEntity = CollectorEntity(
    id = id,
    name = name,
    telephone = telephone,
    email = email
)

fun CollectorEntity.toCollector(): Collector = Collector(
    id = id,
    name = name,
    telephone = telephone,
    email = email
)
