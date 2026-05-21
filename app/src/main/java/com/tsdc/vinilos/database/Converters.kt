package com.tsdc.vinilos.database

import androidx.room.TypeConverter
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track

object Converters {

    private val gson = Gson()

    @TypeConverter
    @JvmStatic
    fun fromPerformerList(performers: List<Performer>): String =
        gson.toJson(performers)

    @TypeConverter
    @JvmStatic
    fun toPerformerList(json: String): List<Performer> =
        gson.fromJson(json, object : TypeToken<List<Performer>>() {}.type) ?: emptyList()

    @TypeConverter
    @JvmStatic
    fun fromTrackList(tracks: List<Track>): String =
        gson.toJson(tracks)

    @TypeConverter
    @JvmStatic
    fun toTrackList(json: String): List<Track> =
        gson.fromJson(json, object : TypeToken<List<Track>>() {}.type) ?: emptyList()
}
