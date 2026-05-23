package com.tsdc.vinilos.repository

import com.tsdc.vinilos.database.ArtistDao
import com.tsdc.vinilos.database.ArtistEntity
import com.tsdc.vinilos.database.toEntity
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.ArtistDateType
import com.tsdc.vinilos.model.Collector
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track
import com.tsdc.vinilos.model.TrackRequest
import com.tsdc.vinilos.network.VinylsApiService
import com.tsdc.vinilos.network.dto.ArtistDto
import kotlinx.coroutines.test.runTest
import okhttp3.ResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class ArtistRepositoryTest {

    // ── getArtists ─────────────────────────────────────────────────────────

    @Test
    fun getArtists_returnsMappedArtistsFromApi() = runTest {
        val repository = ArtistRepository {
            FakeVinylsApiService(
                artists = listOf(
                    ArtistDto(
                        id = 1,
                        name = "Queen",
                        image = "https://example.com/queen.jpg",
                        description = "Banda britanica",
                        birthDate = null,
                        creationDate = "1970-01-01T00:00:00.000Z"
                    )
                )
            )
        }

        val artists = repository.getArtists()

        assertEquals(1, artists.size)
        assertEquals("Queen", artists.first().name)
        assertEquals("1970-01-01", artists.first().date)
        assertEquals(ArtistDateType.CREATION, artists.first().dateType)
    }

    @Test
    fun getArtists_secondCall_returnsCachedResult() = runTest {
        var callCount = 0
        val repository = ArtistRepository {
            FakeVinylsApiService(
                artists = listOf(
                    ArtistDto(1, "Queen", null, null, null, "1970-01-01")
                ),
                onGetArtists = { callCount++ }
            )
        }

        repository.getArtists()
        repository.getArtists()

        // La segunda llamada usa la cache en memoria — el API solo se invoca una vez
        assertEquals("La segunda llamada debe usar cache, el API solo se llama una vez", 1, callCount)
    }

    @Test
    fun getArtists_afterClearCache_callsApiAgain() = runTest {
        var callCount = 0
        val repository = ArtistRepository {
            FakeVinylsApiService(
                artists = listOf(ArtistDto(1, "Queen", null, null, null, "1970-01-01")),
                onGetArtists = { callCount++ }
            )
        }

        repository.getArtists()
        repository.clearCache()
        repository.getArtists()

        assertEquals("Debe llamar a la API dos veces tras limpiar cache", 2, callCount)
    }

    @Test
    fun getArtists_whenHttpException_rethrows() = runTest {
        val httpError = HttpException(Response.error<Any>(500, ResponseBody.create(null, "")))
        val repository = ArtistRepository { FakeVinylsApiService(error = httpError) }

        var thrown: HttpException? = null
        try { repository.getArtists() } catch (e: HttpException) { thrown = e }

        assertNotNull("getArtists debe re-lanzar HttpException", thrown)
    }

    // ── getArtist (detalle) ────────────────────────────────────────────────

    @Test
    fun getArtist_returnsMappedArtist() = runTest {
        val repository = ArtistRepository {
            FakeVinylsApiService(
                artistById = ArtistDto(
                    id = 5,
                    name = "Ruben Blades",
                    image = "https://example.com/ruben.jpg",
                    description = "Cantautor panameno",
                    birthDate = "1948-07-16T00:00:00.000Z",
                    creationDate = null
                )
            )
        }

        val artist = repository.getArtist(5)

        assertEquals(5, artist.id)
        assertEquals("Ruben Blades", artist.name)
        assertEquals(ArtistDateType.BIRTH, artist.dateType)
    }

    @Test
    fun getArtist_secondCallSameId_returnsCached() = runTest {
        var callCount = 0
        val repository = ArtistRepository {
            FakeVinylsApiService(
                artistById = ArtistDto(1, "Queen", null, null, null, "1970-01-01"),
                onGetArtist = { callCount++ }
            )
        }

        repository.getArtist(1)
        repository.getArtist(1)

        // La segunda llamada usa la cache en memoria — el API solo se invoca una vez
        assertEquals("La segunda llamada debe usar cache, el API solo se llama una vez", 1, callCount)
    }

    @Test
    fun getArtist_whenHttpException_rethrows() = runTest {
        val httpError = HttpException(Response.error<Any>(404, ResponseBody.create(null, "")))
        val repository = ArtistRepository { FakeVinylsApiService(error = httpError) }

        var thrown: HttpException? = null
        try { repository.getArtist(1) } catch (e: HttpException) { thrown = e }

        assertNotNull("getArtist debe re-lanzar HttpException", thrown)
    }

    // ── getAlbumsByArtist ──────────────────────────────────────────────────

    @Test
    fun getAlbumsByArtist_filtraAlbumsPorNombreDeArtista() = runTest {
        val repository = ArtistRepository {
            FakeVinylsApiService(
                albums = listOf(
                    albumWith(id = 1, performer = "Queen"),
                    albumWith(id = 2, performer = "Ruben Blades"),
                    albumWith(id = 3, performer = "Queen")
                )
            )
        }

        val result = repository.getAlbumsByArtist("Queen")

        assertEquals(2, result.size)
        assertTrue(result.all { album -> album.performers.any { it.name == "Queen" } })
    }

    @Test
    fun getAlbumsByArtist_segundaLlamada_reutilizaCacheDeAlbums() = runTest {
        var callCount = 0
        val repository = ArtistRepository {
            FakeVinylsApiService(
                albums = listOf(albumWith(id = 1, performer = "Queen")),
                onGetAlbums = { callCount++ }
            )
        }

        repository.getAlbumsByArtist("Queen")
        repository.getAlbumsByArtist("Queen")

        assertEquals("Albums deben descargarse solo una vez", 1, callCount)
    }

    @Test
    fun getAlbumsByArtist_devuelveListaVacia_cuandoNoHayCoincidencias() = runTest {
        val repository = ArtistRepository {
            FakeVinylsApiService(
                albums = listOf(albumWith(id = 1, performer = "Otro Artista"))
            )
        }

        val result = repository.getAlbumsByArtist("Queen")

        assertTrue(result.isEmpty())
    }

    // ── tests con FakeArtistDao (cubre ramas DAO) ─────────────────────────

    @Test
    fun getArtists_whenApiSucceeds_insertsIntoDao() = runTest {
        val dao = FakeArtistDao()
        val repository = ArtistRepository(
            apiProvider = {
                FakeVinylsApiService(
                    artists = listOf(ArtistDto(1, "Queen", null, null, null, "1970-01-01"))
                )
            },
            artistDao = dao
        )

        val result = repository.getArtists()

        assertEquals(1, result.size)
        assertEquals(1, dao.entities.size)
    }

    @Test
    fun getArtist_whenApiSucceeds_insertsIntoDao() = runTest {
        val dao = FakeArtistDao()
        val artistDto = ArtistDto(5, "Ruben Blades", null, "Cantautor", "1948-07-16", null)
        val repository = ArtistRepository(
            apiProvider = { FakeVinylsApiService(artistById = artistDto) },
            artistDao = dao
        )

        val result = repository.getArtist(5)

        assertEquals(5, result.id)
        assertEquals(1, dao.entities.size)
    }

    @Test
    fun getArtists_whenApiFails_returnsRoomFallback() = runTest {
        val dao = FakeArtistDao()
        dao.entities.add(ArtistEntity(1, "Queen", "", "", "1970-01-01", "CREATION"))
        val repository = ArtistRepository(
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
            artistDao = dao
        )

        val result = repository.getArtists()

        assertEquals(1, result.size)
        assertEquals("Queen", result.first().name)
    }

    @Test
    fun getArtist_whenApiFails_returnsRoomFallback() = runTest {
        val dao = FakeArtistDao()
        dao.entities.add(ArtistEntity(1, "Queen", "", "", "1970-01-01", "CREATION"))
        val repository = ArtistRepository(
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
            artistDao = dao
        )

        val result = repository.getArtist(1)

        assertEquals(1, result.id)
        assertEquals("Queen", result.name)
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun albumWith(id: Int, performer: String) = Album(
        id = id,
        name = "Album $id",
        cover = "",
        releaseDate = "2020-01-01",
        description = "",
        genre = "Rock",
        recordLabel = "EMI",
        performers = listOf(Performer(id, performer)),
        tracks = emptyList()
    )

    private class FakeArtistDao : ArtistDao {
        val entities = mutableListOf<ArtistEntity>()
        override suspend fun getAll(): List<ArtistEntity> = entities.toList()
        override suspend fun getById(id: Int): ArtistEntity? = entities.find { it.id == id }
        override suspend fun insertAll(artists: List<ArtistEntity>) { entities.addAll(artists) }
        override suspend fun insert(artist: ArtistEntity) { entities.add(artist) }
        override suspend fun deleteAll() { entities.clear() }
    }

    private class FakeVinylsApiService(
        private val artists: List<ArtistDto> = emptyList(),
        private val artistById: ArtistDto? = null,
        private val albums: List<Album> = emptyList(),
        private val error: Exception? = null,
        private val onGetArtists: () -> Unit = {},
        private val onGetArtist: () -> Unit = {},
        private val onGetAlbums: () -> Unit = {}
    ) : VinylsApiService {

        override suspend fun getAlbums(): List<Album> {
            onGetAlbums()
            return albums
        }

        override suspend fun getAlbum(id: Int): Album =
            throw UnsupportedOperationException()

        override suspend fun createAlbum(album: AlbumRequest): Album =
            throw UnsupportedOperationException()

        override suspend fun addTrack(albumId: Int, track: TrackRequest): Track =
            throw UnsupportedOperationException()

        override suspend fun getArtists(): List<ArtistDto> {
            error?.let { throw it }
            onGetArtists()
            return artists
        }

        override suspend fun getArtist(id: Int): ArtistDto {
            error?.let { throw it }
            onGetArtist()
            return artistById ?: throw IllegalStateException("No artist configured for id=$id")
        }

        override suspend fun getCollectors(): List<Collector> =
            throw UnsupportedOperationException()

        override suspend fun getCollector(id: Int): Collector =
            throw UnsupportedOperationException()
    }
}
