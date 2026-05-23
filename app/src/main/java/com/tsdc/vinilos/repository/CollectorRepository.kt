package com.tsdc.vinilos.repository

import com.tsdc.vinilos.database.CollectorDao
import com.tsdc.vinilos.database.VinylsDatabase
import com.tsdc.vinilos.database.toCollector
import com.tsdc.vinilos.database.toEntity
import com.tsdc.vinilos.model.Collector
import com.tsdc.vinilos.network.NetworkModule
import com.tsdc.vinilos.network.VinylsApiService
import retrofit2.HttpException

class CollectorRepository(
    private val apiProvider: () -> VinylsApiService = { NetworkModule.api },
    private val collectorDao: CollectorDao? = VinylsDatabase.getOrNull()?.collectorDao()
) {
    /** Constructor secundario para tests: acepta solo el apiProvider, dao = null */
    constructor(apiProvider: () -> VinylsApiService) : this(apiProvider, null)

    suspend fun getCollectors(): List<Collector> {
        return try {
            val remote = apiProvider().getCollectors()
            collectorDao?.insertAll(remote.map { it.toEntity() })
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            collectorDao?.getAll()?.map { it.toCollector() }?.takeIf { it.isNotEmpty() }
                ?: throw e
        }
    }

    suspend fun getCollector(id: Int): Collector {
        return try {
            val remote = apiProvider().getCollector(id)
            collectorDao?.insert(remote.toEntity())
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            collectorDao?.getById(id)?.toCollector() ?: throw e
        }
    }

    fun clearCache() {
        // Room maneja la persistencia; este metodo se conserva para compatibilidad con tests
    }
}
