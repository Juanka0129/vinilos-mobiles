package com.tsdc.vinilos.repository

import com.tsdc.vinilos.database.CollectorDao
import com.tsdc.vinilos.database.CollectorEntity
import com.tsdc.vinilos.database.toEntity
import com.tsdc.vinilos.model.Album
import com.tsdc.vinilos.model.AlbumRequest
import com.tsdc.vinilos.model.Collector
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

class CollectorRepositoryTest {

    // ── getCollectors ──────────────────────────────────────────────────────

    @Test
    fun getCollectors_returnsCollectorsFromApi() = runTest {
        val repository = CollectorRepository { FakeVinylsApiService(collectors = fakeCollectors()) }

        val result = repository.getCollectors()

        assertEquals(2, result.size)
        assertEquals("Coleccionista 1", result.first().name)
    }

    @Test
    fun getCollectors_secondCall_returnsCachedResult() = runTest {
        var callCount = 0
        val repository = CollectorRepository {
            FakeVinylsApiService(
                collectors = fakeCollectors(),
                onGetCollectors = { callCount++ }
            )
        }

        repository.getCollectors()
        repository.getCollectors()

        // La segunda llamada usa la cache en memoria — el API solo se invoca una vez
        assertEquals("La segunda llamada debe usar cache, el API solo se llama una vez", 1, callCount)
    }

    @Test
    fun getCollectors_afterClearCache_callsApiAgain() = runTest {
        var callCount = 0
        val repository = CollectorRepository {
            FakeVinylsApiService(
                collectors = fakeCollectors(),
                onGetCollectors = { callCount++ }
            )
        }

        repository.getCollectors()
        repository.clearCache()
        repository.getCollectors()

        assertEquals("Debe llamar a la API dos veces tras limpiar cache", 2, callCount)
    }

    @Test
    fun getCollectors_whenHttpException_rethrows() = runTest {
        val httpError = HttpException(Response.error<Any>(500, ResponseBody.create(null, "")))
        val repository = CollectorRepository { FakeVinylsApiService(error = httpError) }

        var thrown: HttpException? = null
        try { repository.getCollectors() } catch (e: HttpException) { thrown = e }

        assertNotNull("getCollectors debe re-lanzar HttpException", thrown)
    }

    // ── getCollector (detalle) ─────────────────────────────────────────────

    @Test
    fun getCollector_returnsCollectorFromApi() = runTest {
        // Con Room, ya no hay cache en memoria; getCollector llama al API directamente
        val repository = CollectorRepository {
            FakeVinylsApiService(
                collectorById = Collector(1, "Coleccionista 1", "3001111111", "col1@test.com")
            )
        }

        val result = repository.getCollector(1)

        assertEquals(1, result.id)
        assertEquals("Coleccionista 1", result.name)
    }

    @Test
    fun getCollector_whenNotInCache_fetchesFromApi() = runTest {
        val repository = CollectorRepository {
            FakeVinylsApiService(
                collectors = emptyList(),
                collectorById = Collector(99, "Directo", "123", "directo@test.com")
            )
        }

        val result = repository.getCollector(99)

        assertEquals(99, result.id)
        assertEquals("Directo", result.name)
    }

    @Test
    fun getCollector_whenHttpException_rethrows() = runTest {
        val httpError = HttpException(Response.error<Any>(404, ResponseBody.create(null, "")))
        val repository = CollectorRepository { FakeVinylsApiService(error = httpError) }

        var thrown: HttpException? = null
        try { repository.getCollector(1) } catch (e: HttpException) { thrown = e }

        assertNotNull("getCollector debe re-lanzar HttpException", thrown)
    }

    @Test
    fun getCollectors_whenApiReturnsEmpty_returnsEmptyList() = runTest {
        val repository = CollectorRepository { FakeVinylsApiService(collectors = emptyList()) }

        val result = repository.getCollectors()

        assertTrue(result.isEmpty())
    }

    // ── tests con FakeCollectorDao (cubre ramas DAO) ──────────────────────

    @Test
    fun getCollectors_whenApiSucceeds_insertsIntoDao() = runTest {
        val dao = FakeCollectorDao()
        val repository = CollectorRepository(
            collectorDao = dao,
            apiProvider = { FakeVinylsApiService(collectors = fakeCollectors()) }
        )

        val result = repository.getCollectors()

        assertEquals(2, result.size)
        assertEquals(2, dao.entities.size)
    }

    @Test
    fun getCollectors_whenApiFails_returnsRoomFallback() = runTest {
        val dao = FakeCollectorDao()
        fakeCollectors().forEach { dao.entities.add(it.toEntity()) }
        val repository = CollectorRepository(
            collectorDao = dao,
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) }
        )

        val result = repository.getCollectors()

        assertEquals(2, result.size)
        assertEquals("Coleccionista 1", result.first().name)
    }

    @Test
    fun getCollector_whenApiSucceeds_insertsIntoDao() = runTest {
        val dao = FakeCollectorDao()
        val collector = fakeCollectors().first()
        val repository = CollectorRepository(
            collectorDao = dao,
            apiProvider = { FakeVinylsApiService(collectorById = collector) }
        )

        val result = repository.getCollector(1)

        assertEquals(collector.id, result.id)
        assertEquals(1, dao.entities.size)
    }

    @Test
    fun getCollector_whenApiFails_returnsRoomFallback() = runTest {
        val dao = FakeCollectorDao()
        fakeCollectors().forEach { dao.entities.add(it.toEntity()) }
        val repository = CollectorRepository(
            collectorDao = dao,
            apiProvider = { FakeVinylsApiService(error = RuntimeException("sin red")) }
        )

        val result = repository.getCollector(1)

        assertEquals(1, result.id)
        assertEquals("Coleccionista 1", result.name)
    }

    // ── Helpers ────────────────────────────────────────────────────────────

    private fun fakeCollectors() = listOf(
        Collector(1, "Coleccionista 1", "3001111111", "col1@test.com"),
        Collector(2, "Coleccionista 2", "3002222222", "col2@test.com")
    )

    private class FakeCollectorDao : CollectorDao {
        val entities = mutableListOf<CollectorEntity>()
        override suspend fun getAll(): List<CollectorEntity> = entities.toList()
        override suspend fun getById(id: Int): CollectorEntity? = entities.find { it.id == id }
        override suspend fun insertAll(collectors: List<CollectorEntity>) { entities.addAll(collectors) }
        override suspend fun insert(collector: CollectorEntity) { entities.add(collector) }
        override suspend fun deleteAll() { entities.clear() }
    }

    private class FakeVinylsApiService(
        private val collectors: List<Collector> = emptyList(),
        private val collectorById: Collector? = null,
        private val error: Exception? = null,
        private val onGetCollectors: () -> Unit = {}
    ) : VinylsApiService {

        override suspend fun getAlbums(): List<Album> = emptyList()

        override suspend fun getAlbum(id: Int): Album =
            throw UnsupportedOperationException()

        override suspend fun createAlbum(album: AlbumRequest): Album =
            throw UnsupportedOperationException()

        override suspend fun addTrack(albumId: Int, track: TrackRequest): Track =
            throw UnsupportedOperationException()

        override suspend fun getArtists(): List<ArtistDto> =
            throw UnsupportedOperationException()

        override suspend fun getArtist(id: Int): ArtistDto =
            throw UnsupportedOperationException()

        override suspend fun getCollectors(): List<Collector> {
            error?.let { throw it }
            onGetCollectors()
            return collectors
        }

        override suspend fun getCollector(id: Int): Collector {
            error?.let { throw it }
            return collectorById ?: throw IllegalStateException("No collector for id=$id")
        }
    }
}
