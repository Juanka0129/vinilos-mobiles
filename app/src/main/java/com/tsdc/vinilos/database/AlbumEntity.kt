package com.tsdc.vinilos.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track

@Entity(tableName = "albums")
data class AlbumEntity(
    @PrimaryKey val id: Int,
    val name: String,
    val cover: String,
    val releaseDate: String,
    val description: String,
    val genre: String,
    val recordLabel: String,
    val performersJson: String = "[]",
    val tracksJson: String = "[]"
)

fun Album.toEntity(): AlbumEntity = AlbumEntity(
    id = id,
    name = name,
    cover = cover,
    releaseDate = releaseDate,
    description = description,
    genre = genre,
    recordLabel = recordLabel,
    performersJson = Converters.fromPerformerList(performers),
    tracksJson = Converters.fromTrackList(tracks)
)

fun AlbumEntity.toAlbum(): Album = Album(
    id = id,
    name = name,
    cover = cover,
    releaseDate = releaseDate,
    description = description,
    genre = genre,
    recordLabel = recordLabel,
    performers = Converters.toPerformerList(performersJson),
    tracks = Converters.toTrackList(tracksJson)
)
