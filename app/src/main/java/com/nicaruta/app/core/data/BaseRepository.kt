package com.nicaruta.app.core.data

import kotlinx.coroutines.flow.Flow

/**
 * BaseRepository defines the standard interface for Single Source of Truth (SOT) pattern.
 * It exposes reactive Streams (Flow) from local cache (Room) and remote Firestore collections.
 */
interface BaseRepository<T> {
    /**
     * Exposes responsive data streams directly from the Room local database.
     */
    fun getLocalDataFlow(): Flow<List<T>>

    /**
     * Exposes remote-re-routed streams from Firestore emulator.
     */
    fun getRemoteDataFlow(): Flow<List<T>>

    /**
     * Exposes the single, united source of truth Flow.
     * SOT points to the Room local DB, which updates whenever remote sync takes place.
     */
    fun getSingleSourceOfTruthFlow(): Flow<List<T>>

    /**
     * Synchronizes local offline changes with the remote Firestore repository.
     */
    suspend fun synchronize(): Result<Unit>
}
