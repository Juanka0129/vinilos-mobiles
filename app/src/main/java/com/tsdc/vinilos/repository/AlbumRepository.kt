package com.tsdc.vinilos.repository

import com.tsdc.vinilos.database.AlbumDao
import com.tsdc.vinilos.database.VinylsDatabase
import com.tsdc.vinilos.database.toAlbum
import com.tsdc.vinilos.database.toEntity
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track
import com.tsdc.vinilos.model.TrackRequest
import com.tsdc.vinilos.network.NetworkModule
import com.tsdc.vinilos.network.VinylsApiService
import retrofit2.HttpException

class AlbumRepository(
    private val apiProvider: () -> VinylsApiService = { NetworkModule.api },
    private val albumDao: AlbumDao? = VinylsDatabase.getOrNull()?.albumDao()
) {

    private val fallbackAlbums = listOf(
        Album(
            id = 1,
            name = "Buscando América",
            cover = "https://picsum.photos/600/400?random=1",
            releaseDate = "1984-01-01",
            description = "Álbum representativo de Rubén Blades con contenido social.",
            genre = "Salsa",
            recordLabel = "Fania",
            performers = listOf(Performer(1, "Rubén Blades")),
            tracks = listOf(
                Track(1, "Decisiones", "4:30"),
                Track(2, "El padre Antonio", "5:10"),
                Track(3, "Buscando América", "4:45")
            )
        ),
        Album(
            id = 2,
            name = "A Night at the Opera",
            cover = "https://picsum.photos/600/400?random=2",
            releaseDate = "1975-01-01",
            description = "Uno de los álbumes más emblemáticos de Queen.",
            genre = "Rock",
            recordLabel = "EMI",
            performers = listOf(Performer(2, "Queen")),
            tracks = listOf(
                Track(1, "Bohemian Rhapsody", "5:55"),
                Track(2, "Love of My Life", "3:38"),
                Track(3, "You're My Best Friend", "2:50")
            )
        )
    )

    suspend fun getAlbums(): List<Album> {
        return try {
            val remote = apiProvider().getAlbums()
            albumDao?.insertAll(remote.map { it.toEntity() })
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            albumDao?.getAll()?.map { it.toAlbum() }?.takeIf { it.isNotEmpty() }
                ?: fallbackAlbums
        }
    }

    suspend fun getAlbum(id: Int): Album {
        return try {
            val remote = apiProvider().getAlbum(id)
            albumDao?.insert(remote.toEntity())
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            albumDao?.getById(id)?.toAlbum() ?: throw e
        }
    }

    suspend fun createAlbum(req: AlbumRequest): Album {
        return apiProvider().createAlbum(req)
    }

    suspend fun addTrack(albumId: Int, req: TrackRequest): Track {
        return apiProvider().addTrack(albumId, req)
    }
}
