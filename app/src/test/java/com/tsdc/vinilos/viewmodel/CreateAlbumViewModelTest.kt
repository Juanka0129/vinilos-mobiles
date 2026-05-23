package com.tsdc.vinilos.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.Collector
import com.tsdc.vinilos.model.Performer
import com.tsdc.vinilos.model.Track
import com.tsdc.vinilos.model.TrackRequest
import com.tsdc.vinilos.network.VinylsApiService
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CreateAlbumViewModelTest {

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

    // ── createAlbum ────────────────────────────────────────────────────────

    @Test
    fun createAlbum_whenSucceeds_publishesSuccessMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(createdAlbum = fakeAlbum()) },
                albumDao = null
            )
        )

        viewModel.createAlbum(fakeRequest())
        advanceUntilIdle()

        assertNotNull("Debe publicar un mensaje de exito", viewModel.success.value)
        assertTrue(
            "El mensaje debe mencionar que el album fue creado",
            viewModel.success.value!!.contains("creado", ignoreCase = true)
        )
        assertNull("No debe haber error en exito", viewModel.error.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun createAlbum_whenApiFails_publishesErrorMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) },
                albumDao = null
            )
        )

        viewModel.createAlbum(fakeRequest())
        advanceUntilIdle()

        assertNotNull("Debe publicar un mensaje de error", viewModel.error.value)
        assertNull("No debe haber success en error", viewModel.success.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun createAlbum_setsLoadingTrueDuringOperation() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(createdAlbum = fakeAlbum()) },
                albumDao = null
            )
        )

        val loadingStates = mutableListOf<Boolean>()
        viewModel.isLoading.observeForever { loadingStates.add(it) }

        viewModel.createAlbum(fakeRequest())
        advanceUntilIdle()

        assertTrue("isLoading debe haber sido true durante la creacion", loadingStates.contains(true))
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun createAlbum_clearsErrorBeforeNewRequest() = runTest(dispatcher) {
        // Primera llamada falla
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(createdAlbum = fakeAlbum()) },
                albumDao = null
            )
        )

        viewModel.createAlbum(fakeRequest())
        advanceUntilIdle()

        // Al iniciar la segunda llamada, error debe limpiarse
        viewModel.createAlbum(fakeRequest())
        advanceUntilIdle()

        assertNull("El error previo debe haberse limpiado", viewModel.error.value)
        assertNotNull("La segunda llamada debe ser exitosa", viewModel.success.value)
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun fakeAlbum() = Album(
        id = 1, name = "Album Test", cover = "https://example.com/cover.jpg",
        releaseDate = "1984-01-01", description = "Album de prueba",
        genre = "Salsa", recordLabel = "Fania",
        performers = listOf(Performer(1, "Ruben Blades")),
        tracks = emptyList()
    )

    private fun fakeRequest() = AlbumRequest(
        name = "Album Test",
        cover = "https://example.com/cover.jpg",
        releaseDate = "1984-01-01T00:00:00.000Z",
        genre = "Salsa",
        recordLabel = "Fania",
        description = "Album de prueba"
    )

    private class FakeVinylsApiService(
        private val createdAlbum: Album? = null,
        private val error: Exception? = null
    ) : VinylsApiService {

        override suspend fun getAlbums(): List<Album> = emptyList()

        override suspend fun getAlbum(id: Int): Album =
            throw UnsupportedOperationException()

        override suspend fun createAlbum(album: AlbumRequest): Album {
            error?.let { throw it }
            return createdAlbum ?: throw IllegalStateException("No createdAlbum configured")
        }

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
