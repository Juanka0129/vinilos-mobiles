package com.tsdc.vinilos.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.Collector
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track
import com.tsdc.vinilos.model.TrackRequest
import com.tsdc.vinilos.network.VinylsApiService
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import com.tsdc.vinilos.network.dto.ArtistDto
import com.tsdc.vinilos.repository.AlbumRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModelTest {

    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // ── refresh ────────────────────────────────────────────────────────────

    @Test
    fun refresh_whenSucceeds_publishesAlbumList() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(albums = fakeAlbums()) },
                albumDao = null
            )
        )

        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(2, viewModel.albums.value?.size)
        assertEquals("Album 1", viewModel.albums.value?.first()?.name)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
        assertNull("No debe haber error en exito", viewModel.error.value)
    }

    @Test
    fun refresh_whenApiFails_publishesFallbackAlbums() = runTest(dispatcher) {
        // AlbumRepository nunca lanza error en getAlbums: si falla el API y no hay Room,
        // devuelve la lista de fallback hardcodeada (2 albums)
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
                albumDao = null
            )
        )

        viewModel.refresh()
        advanceUntilIdle()

        assertNotNull("Debe publicar la lista de fallback", viewModel.albums.value)
        assertTrue("La lista de fallback no debe estar vacía", (viewModel.albums.value?.size ?: 0) > 0)
        assertNull("No debe haber error porque el fallback cubre el fallo", viewModel.error.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun refresh_setsLoadingTrueDuringFetch() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(albums = fakeAlbums()) },
                albumDao = null
            )
        )

        val loadingStates = mutableListOf<Boolean>()
        viewModel.isLoading.observeForever { loadingStates.add(it) }

        viewModel.refresh()
        advanceUntilIdle()

        assertTrue("isLoading debe haber sido true durante la carga", loadingStates.contains(true))
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    // ── fetchAlbum ─────────────────────────────────────────────────────────

    @Test
    fun fetchAlbum_whenSucceeds_publishesAlbum() = runTest(dispatcher) {
        val expected = fakeAlbums().first()
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(albumById = expected) },
                albumDao = null
            )
        )

        viewModel.fetchAlbum(1)
        advanceUntilIdle()

        assertNotNull("Debe publicar el album", viewModel.album.value)
        assertEquals("Album 1", viewModel.album.value?.name)
        assertNull("No debe haber error en exito", viewModel.error.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun fetchAlbum_whenApiFails_publishesErrorMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(error = RuntimeException("no encontrado")) },
                albumDao = null
            )
        )

        viewModel.fetchAlbum(99)
        advanceUntilIdle()

        assertNotNull("Debe publicar un mensaje de error", viewModel.error.value)
        assertNull("No debe haber album en error", viewModel.album.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun fetchAlbum_setsLoadingTrueDuringFetch() = runTest(dispatcher) {
        val expected = fakeAlbums().first()
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(albumById = expected) },
                albumDao = null
            )
        )

        val loadingStates = mutableListOf<Boolean>()
        viewModel.isLoading.observeForever { loadingStates.add(it) }

        viewModel.fetchAlbum(1)
        advanceUntilIdle()

        assertTrue("isLoading debe haber sido true durante la carga", loadingStates.contains(true))
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun fetchAlbum_whenSocketTimeout_publishesTimeoutMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(error = SocketTimeoutException("timeout")) },
                albumDao = null
            )
        )

        viewModel.fetchAlbum(1)
        advanceUntilIdle()

        assertNotNull("Debe publicar mensaje de timeout", viewModel.error.value)
        assertTrue(
            "El mensaje debe mencionar reintentar",
            viewModel.error.value!!.contains("intenta", ignoreCase = true)
        )
        assertFalse(viewModel.isLoading.value ?: true)
    }

    @Test
    fun fetchAlbum_whenNoInternet_publishesNoConnectionMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(error = UnknownHostException("no host")) },
                albumDao = null
            )
        )

        viewModel.fetchAlbum(1)
        advanceUntilIdle()

        assertNotNull("Debe publicar mensaje de sin conexion", viewModel.error.value)
        assertTrue(
            "El mensaje debe mencionar conexion",
            viewModel.error.value!!.contains("conexión", ignoreCase = true)
        )
        assertFalse(viewModel.isLoading.value ?: true)
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun fakeAlbums() = listOf(
        Album(1, "Album 1", "https://example.com/1.jpg", "2000-01-01", "Desc 1",
            "Rock", "EMI", listOf(Performer(1, "Artista 1")), emptyList()),
        Album(2, "Album 2", "https://example.com/2.jpg", "2001-01-01", "Desc 2",
            "Pop", "Sony", listOf(Performer(2, "Artista 2")), emptyList())
    )

    private class FakeVinylsApiService(
        private val albums: List<Album> = emptyList(),
        private val albumById: Album? = null,
        private val error: Exception? = null
    ) : VinylsApiService {

        override suspend fun getAlbums(): List<Album> {
            error?.let { throw it }
            return albums
        }

        override suspend fun getAlbum(id: Int): Album {
            error?.let { throw it }
            return albumById ?: throw IllegalStateException("No album for id=$id")
        }

        override suspend fun createAlbum(album: AlbumRequest): Album =
            throw UnsupportedOperationException()

        override suspend fun addTrack(albumId: Int, track: TrackRequest): Track =
            throw UnsupportedOperationException()

        override suspend fun getArtists(): List<ArtistDto> =
            throw UnsupportedOperationException()

        override suspend fun getArtist(id: Int): ArtistDto =
            throw UnsupportedOperationException()

        override suspend fun getCollectors(): List<Collector> =
            throw UnsupportedOperationException()

        override suspend fun getCollector(id: Int): Collector =
            throw UnsupportedOperationException()
    }
}
