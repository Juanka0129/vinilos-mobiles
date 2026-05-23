package com.tsdc.vinilos.repository

import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.Collector
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track
import com.tsdc.vinilos.model.TrackRequest
import com.tsdc.vinilos.network.VinylsApiService
import com.tsdc.vinilos.network.dto.ArtistDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AlbumRepositoryTest {

    // ── getAlbums ──────────────────────────────────────────────────────────

    @Test
    fun getAlbums_returnsAlbumsFromApi() = runTest {
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(albums = fakeAlbums()) },
            albumDao = null
        )

        val result = repository.getAlbums()

        assertEquals(2, result.size)
        assertEquals("Buscando America", result.first().name)
    }

    @Test
    fun getAlbums_whenApiThrowsNetworkError_returnsFallbackAlbums() = runTest {
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
            albumDao = null
        )

        // Con albumDao=null y sin red, AlbumRepository devuelve fallbackAlbums (datos de muestra)
        val result = repository.getAlbums()

        assertTrue("Debe retornar albums de fallback cuando no hay red ni Room", result.isNotEmpty())
    }

    @Test
    fun getAlbums_callsApiOnEveryInvocation() = runTest {
        var callCount = 0
        val repository = AlbumRepository(
            apiProvider = {
                FakeVinylsApiService(albums = fakeAlbums(), onGetAlbums = { callCount++ })
            },
            albumDao = null
        )

        repository.getAlbums()
        repository.getAlbums()

        // AlbumRepository no tiene cache en memoria — el cache persiste en Room (SQLite)
        assertEquals("Debe llamar a la API en cada invocacion; Room es quien cachea", 2, callCount)
    }

    // ── getAlbum (detalle) ────────────────────────────────────────────────

    @Test
    fun getAlbum_returnsAlbumFromApi() = runTest {
        val expected = fakeAlbums().first()
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(albumById = expected) },
            albumDao = null
        )

        val result = repository.getAlbum(1)

        assertEquals(expected.id, result.id)
        assertEquals(expected.name, result.name)
    }

    @Test
    fun getAlbum_whenApiThrowsNetworkError_throwsException() = runTest {
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
            albumDao = null
        )

        var thrown: Exception? = null
        try {
            repository.getAlbum(99)
        } catch (e: Exception) {
            thrown = e
        }

        assertNotNull("Debe propagar la excepcion cuando no hay red ni cache Room", thrown)
    }

    // ── createAlbum ───────────────────────────────────────────────────────

    @Test
    fun createAlbum_callsApiAndReturnsCreatedAlbum() = runTest {
        val created = fakeAlbums().first()
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(createdAlbum = created) },
            albumDao = null
        )

        val result = repository.createAlbum(
            AlbumRequest("Buscando America", "url", "1984-01-01T00:00:00.000Z", "Salsa", "Fania", "desc")
        )

        assertEquals(created.id, result.id)
        assertEquals(created.name, result.name)
    }

    @Test
    fun createAlbum_whenApiFails_propagatesException() = runTest {
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(error = RuntimeException("error de red")) },
            albumDao = null
        )

        var thrown: Exception? = null
        try {
            repository.createAlbum(
                AlbumRequest("Test", "url", "2024-01-01T00:00:00.000Z", "Rock", "EMI", "")
            )
        } catch (e: Exception) {
            thrown = e
        }

        assertNotNull("createAlbum debe propagar la excepcion de red", thrown)
    }

    // ── addTrack ──────────────────────────────────────────────────────────

    @Test
    fun addTrack_callsApiAndReturnsCreatedTrack() = runTest {
        val track = Track(1, "Decisiones", "4:30")
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(createdTrack = track) },
            albumDao = null
        )

        val result = repository.addTrack(1, TrackRequest("Decisiones", "4:30"))

        assertEquals(track.id, result.id)
        assertEquals(track.name, result.name)
        assertEquals(track.duration, result.duration)
    }

    @Test
    fun addTrack_whenApiFails_propagatesException() = runTest {
        val repository = AlbumRepository(
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
            albumDao = null
        )

        var thrown: Exception? = null
        try {
            repository.addTrack(1, TrackRequest("Test", "3:00"))
        } catch (e: Exception) {
            thrown = e
        }

        assertNotNull("addTrack debe propagar la excepcion de red", thrown)
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private fun fakeAlbums() = listOf(
        Album(
            id = 1, name = "Buscando America", cover = "url1",
            releaseDate = "1984-01-01", description = "desc1", genre = "Salsa", recordLabel = "Fania",
            performers = listOf(Performer(1, "Ruben Blades")), tracks = emptyList()
        ),
        Album(
            id = 2, name = "A Night at the Opera", cover = "url2",
            releaseDate = "1975-01-01", description = "desc2", genre = "Rock", recordLabel = "EMI",
            performers = listOf(Performer(2, "Queen")), tracks = emptyList()
        )
    )

    private class FakeVinylsApiService(
        private val albums: List<Album> = emptyList(),
        private val albumById: Album? = null,
        private val createdAlbum: Album? = null,
        private val createdTrack: Track? = null,
        private val error: Exception? = null,
        private val onGetAlbums: () -> Unit = {}
    ) : VinylsApiService {

        override suspend fun getAlbums(): List<Album> {
            error?.let { throw it }
            onGetAlbums()
            return albums
        }

        override suspend fun getAlbum(id: Int): Album {
            error?.let { throw it }
            return albumById ?: throw IllegalStateException("No album configured for id=$id")
        }

        override suspend fun createAlbum(album: AlbumRequest): Album {
            error?.let { throw it }
            return createdAlbum ?: throw IllegalStateException("No createdAlbum configured")
        }

        override suspend fun addTrack(albumId: Int, track: TrackRequest): Track {
            error?.let { throw it }
            return createdTrack ?: throw IllegalStateException("No createdTrack configured")
        }

        override suspend fun getArtists(): List<ArtistDto> = throw UnsupportedOperationException()
        override suspend fun getArtist(id: Int): ArtistDto = throw UnsupportedOperationException()
        override suspend fun getCollectors(): List<Collector> = throw UnsupportedOperationException()
        override suspend fun getCollector(id: Int): Collector = throw UnsupportedOperationException()
    }
}
