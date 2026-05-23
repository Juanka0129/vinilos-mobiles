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
    private val collectorDao: CollectorDao? = VinylsDatabase.getOrNull()?.collectorDao(),
    private val apiProvider: () -> VinylsApiService = { NetworkModule.api }
) {
    /** Constructor secundario para tests: acepta solo el apiProvider, dao = null */
    constructor(apiProvider: () -> VinylsApiService) : this(apiProvider, null)

    private var cachedCollectors: List<Collector>? = null
    private val cachedCollectorDetails = mutableMapOf<Int, Collector>()

    suspend fun getCollectors(): List<Collector> {
        cachedCollectors?.let { return it }
        return try {
            val remote = apiProvider().getCollectors()
            collectorDao?.insertAll(remote.map { it.toEntity() })
            cachedCollectors = remote
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            val local = collectorDao?.getAll()?.map { it.toCollector() }?.takeIf { it.isNotEmpty() }
            if (local != null) {
                cachedCollectors = local
                local
            } else {
                throw e
            }
        }
    }

    suspend fun getCollector(id: Int): Collector {
        cachedCollectorDetails[id]?.let { return it }
        cachedCollectors?.firstOrNull { it.id == id }?.let { return it }
        return try {
            val remote = apiProvider().getCollector(id)
            collectorDao?.insert(remote.toEntity())
            cachedCollectorDetails[id] = remote
            remote
        } catch (e: HttpException) {
            throw e
        } catch (e: Exception) {
            val local = collectorDao?.getById(id)?.toCollector()
            if (local != null) {
                cachedCollectorDetails[id] = local
                local
            } else {
                throw e
            }
        }
    }

    fun clearCache() {
        cachedCollectors = null
        cachedCollectorDetails.clear()
    }
}
