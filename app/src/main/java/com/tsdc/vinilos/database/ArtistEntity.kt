package com.tsdc.vinilos.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tsdc.vinilos.model.Artist
import com.tsdc.vinilos.model.ArtistDateType

@Entity(tableName = "artists")
data class ArtistEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val image: String,
    val description: String,
    val date: String,
    val dateType: String
)

fun Artist.toEntity(): ArtistEntity = ArtistEntity(
    id = id,
    name = name,
    image = image,
    description = description,
    date = date,
    dateType = dateType.name
)

fun ArtistEntity.toArtist(): Artist = Artist(
    id = id,
    name = name,
    image = image,
    description = description,
    date = date,
    dateType = runCatching { ArtistDateType.valueOf(dateType) }.getOrDefault(ArtistDateType.UNKNOWN)
)
