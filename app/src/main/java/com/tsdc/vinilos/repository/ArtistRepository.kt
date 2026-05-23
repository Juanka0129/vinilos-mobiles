package com.tsdc.vinilos.repository

import com.tsdc.vinilos.database.ArtistDao
import com.tsdc.vinilos.database.VinylsDatabase
import com.tsdc.vinilos.database.toArtist
import com.tsdc.vinilos.database.toEntity
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.Artist
import com.tsdc.vinilos.network.NetworkModule
import com.tsdc.vinilos.network.VinylsApiService
import com.tsdc.vinilos.network.mapper.toArtist
import retrofit2.HttpException

class ArtistRepository(
    private val apiProvider: () -> VinylsApiService = { NetworkModule.api },
    private val artistDao: ArtistDao? = VinylsDatabase.getOrNull()?.artistDao()
) {
    /** Constructor secundario para tests: acepta solo el apiProvider, dao = null */
    constructor(apiProvider: () -> VinylsApiService) : this(apiProvider, null)

    private var cachedAlbums: List<Album>? = null

    suspend fun getArtists(): List<Artist> {
        return try {
            val remote = apiProvider().getArtists().map { it.toArtist() }
            artistDao?.insertAll(remote.map { it.toEntity() })
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            artistDao?.getAll()?.map { it.toArtist() }?.takeIf { it.isNotEmpty() }
                ?: throw e
        }
    }

    suspend fun getArtist(id: Int): Artist {
        return try {
            val remote = apiProvider().getArtist(id).toArtist()
            artistDao?.insert(remote.toEntity())
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            artistDao?.getById(id)?.toArtist() ?: throw e
        }
    }

    suspend fun getAlbumsByArtist(artistName: String): List<Album> {
        val albums = cachedAlbums ?: apiProvider().getAlbums().also { cachedAlbums = it }
        val normalizedName = artistName.trim().lowercase()
        return albums.filter { album ->
            album.performers.any { it.name.trim().lowercase() == normalizedName }
        }
    }

    fun clearCache() {
        cachedAlbums = null
    }
}
