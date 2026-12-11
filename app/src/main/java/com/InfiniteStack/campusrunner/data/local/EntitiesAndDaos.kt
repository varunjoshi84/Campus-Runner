package com.InfiniteStack.campusrunner.data.local

import androidx.annotation.Keep

@Keep
data class RunEntity(
    val id: String,
    val runnerId: String?,
    val storeName: String,
    val lat: Double,
    val lng: Double,
    val expiresAt: String,
    val runnerName: String?
)

interface RunDao {
    suspend fun getAllRuns(): List<RunEntity>
    suspend fun insertRuns(runs: List<RunEntity>)
    suspend fun clearRuns()
}

class AppDatabase {
    private val runs = mutableListOf<RunEntity>()

    private val runDaoImpl = object : RunDao {
        override suspend fun getAllRuns(): List<RunEntity> = runs.toList()
        override suspend fun insertRuns(runs: List<RunEntity>) {
            this@AppDatabase.runs.clear()
            this@AppDatabase.runs.addAll(runs)
        }
        override suspend fun clearRuns() { this@AppDatabase.runs.clear() }
    }

    fun runDao(): RunDao = runDaoImpl
}
