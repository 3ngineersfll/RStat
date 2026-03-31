package com.efoil.tracker.data

import android.content.Context
import kotlin.math.*

class Repository(context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val sessionDao = db.sessionDao()
    private val trackPointDao = db.trackPointDao()

    val allSessions = sessionDao.getAllSessions()

    suspend fun startSession(name: String): Long {
        val session = Session(name = name, startTime = System.currentTimeMillis())
        return sessionDao.insert(session)
    }

    suspend fun addTrackPoint(point: TrackPoint) {
        trackPointDao.insert(point)
    }

    suspend fun finishSession(sessionId: Long) {
        val session = sessionDao.getSessionById(sessionId) ?: return
        val points = trackPointDao.getPointsForSession(sessionId)
        val maxSpeedMs = trackPointDao.maxSpeedForSession(sessionId) ?: 0f
        val avgSpeedMs = trackPointDao.avgSpeedForSession(sessionId) ?: 0f
        val distance = calculateDistance(points)
        sessionDao.update(
            session.copy(
                endTime = System.currentTimeMillis(),
                maxSpeedKmh = maxSpeedMs * 3.6f,
                avgSpeedKmh = avgSpeedMs * 3.6f,
                totalDistanceMeters = distance,
                pointCount = points.size
            )
        )
    }

    suspend fun getSession(id: Long) = sessionDao.getSessionById(id)

    suspend fun getTrackPoints(sessionId: Long) = trackPointDao.getPointsForSession(sessionId)

    suspend fun deleteSession(session: Session) {
        trackPointDao.deleteForSession(session.id)
        sessionDao.delete(session)
    }

    private fun calculateDistance(points: List<TrackPoint>): Float {
        if (points.size < 2) return 0f
        var total = 0.0
        for (i in 1 until points.size) {
            total += haversineMeters(
                points[i - 1].latitude, points[i - 1].longitude,
                points[i].latitude, points[i].longitude
            )
        }
        return total.toFloat()
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return r * 2 * atan2(sqrt(a), sqrt(1 - a))
    }
}
