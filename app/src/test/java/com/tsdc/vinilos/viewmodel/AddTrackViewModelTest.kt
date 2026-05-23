package com.tsdc.vinilos.viewmodel

import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.Collector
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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddTrackViewModelTest {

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

    // ── addTrack ───────────────────────────────────────────────────────────

    @Test
    fun addTrack_whenSucceeds_publishesSuccessMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(createdTrack = fakeTrack()) },
                albumDao = null
            )
        )

        viewModel.addTrack(1, TrackRequest("Decisiones", "4:30"))
        advanceUntilIdle()

        assertNotNull("Debe publicar un mensaje de exito", viewModel.success.value)
        assertTrue(
            "El mensaje debe mencionar que el track fue agregado",
            viewModel.success.value!!.contains("agregado", ignoreCase = true)
        )
        assertNull("No debe haber error en exito", viewModel.error.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun addTrack_whenApiFails_publishesErrorMessage() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(error = RuntimeException("error de red")) },
                albumDao = null
            )
        )

        viewModel.addTrack(1, TrackRequest("Decisiones", "4:30"))
        advanceUntilIdle()

        assertNotNull("Debe publicar un mensaje de error", viewModel.error.value)
        assertNull("No debe haber success en error", viewModel.success.value)
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun addTrack_setsLoadingTrueDuringOperation() = runTest(dispatcher) {
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = { FakeVinylsApiService(createdTrack = fakeTrack()) },
                albumDao = null
            )
        )

        val loadingStates = mutableListOf<Boolean>()
        viewModel.isLoading.observeForever { loadingStates.add(it) }

        viewModel.addTrack(1, TrackRequest("Decisiones", "4:30"))
        advanceUntilIdle()

        assertTrue("isLoading debe haber sido true durante addTrack", loadingStates.contains(true))
        assertFalse("isLoading debe ser false al terminar", viewModel.isLoading.value ?: true)
    }

    @Test
    fun addTrack_passesCorrectAlbumIdToRepository() = runTest(dispatcher) {
        var capturedAlbumId: Int? = null
        val viewModel = AlbumViewModel(
            AlbumRepository(
                apiProvider = {
                    FakeVinylsApiService(
                        createdTrack = fakeTrack(),
                        onAddTrack = { id -> capturedAlbumId = id }
                    )
                },
                albumDao = null
            )
        )

        viewModel.addTrack(42, TrackRequest("Test", "3:00"))
        advanceUntilIdle()

        assertEquals("Debe pasar el albumId correcto al repositorio", 42, capturedAlbumId)
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun fakeTrack() = Track(id = 1, name = "Decisiones", duration = "4:30")

    private class FakeVinylsApiService(
        private val createdTrack: Track? = null,
        private val error: Exception? = null,
        private val onAddTrack: (Int) -> Unit = {}
    ) : VinylsApiService {

        override suspend fun getAlbums(): List<Album> = emptyList()

        override suspend fun getAlbum(id: Int): Album =
            throw UnsupportedOperationException()

        override suspend fun createAlbum(album: AlbumRequest): Album =
            throw UnsupportedOperationException()

        override suspend fun addTrack(albumId: Int, track: TrackRequest): Track {
            error?.let { throw it }
            onAddTrack(albumId)
            return createdTrack ?: throw IllegalStateException("No createdTrack configured")
        }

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
