package com.efoil.tracker.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "track_points",
    foreignKeys = [ForeignKey(
        entity = Session::class,
        parentColumns = ["id"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("sessionId")]
)
data class TrackPoint(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double,       // metres
    val speedMs: Float,         // m/s from GPS
    val bearing: Float,         // degrees
    val accuracy: Float,        // metres
    val timestamp: Long         // epoch ms
) {
    val speedKmh: Float get() = speedMs * 3.6f
    val speedKnots: Float get() = speedMs * 1.94384f
}
