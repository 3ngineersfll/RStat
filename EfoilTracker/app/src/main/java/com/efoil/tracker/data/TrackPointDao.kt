package com.efoil.tracker.data

import androidx.room.*

@Dao
interface TrackPointDao {

    @Insert
    suspend fun insert(point: TrackPoint): Long

    @Query("SELECT * FROM track_points WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getPointsForSession(sessionId: Long): List<TrackPoint>

    @Query("SELECT COUNT(*) FROM track_points WHERE sessionId = :sessionId")
    suspend fun countForSession(sessionId: Long): Int

    @Query("SELECT MAX(speedMs) FROM track_points WHERE sessionId = :sessionId")
    suspend fun maxSpeedForSession(sessionId: Long): Float?

    @Query("SELECT AVG(speedMs) FROM track_points WHERE sessionId = :sessionId")
    suspend fun avgSpeedForSession(sessionId: Long): Float?

    @Query("DELETE FROM track_points WHERE sessionId = :sessionId")
    suspend fun deleteForSession(sessionId: Long)
}
