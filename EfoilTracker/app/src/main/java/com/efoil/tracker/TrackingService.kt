package com.efoil.tracker

import android.app.*
import android.content.Intent
import android.os.Binder
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import com.efoil.tracker.data.Repository
import com.efoil.tracker.data.TrackPoint
import com.google.android.gms.location.*
import kotlinx.coroutines.launch

class TrackingService : LifecycleService() {

    companion object {
        const val ACTION_START = "action_start"
        const val ACTION_STOP  = "action_stop"
        const val EXTRA_SESSION_ID = "session_id"
        const val CHANNEL_ID = "efoil_tracking"
        const val NOTIF_ID = 1001

        // Broadcast action for live updates
        const val ACTION_LOCATION_UPDATE = "com.efoil.tracker.LOCATION_UPDATE"
        const val EXTRA_SPEED_KMH = "speed_kmh"
        const val EXTRA_DISTANCE_M = "distance_m"
        const val EXTRA_LAT = "lat"
        const val EXTRA_LON = "lon"
    }

    inner class LocalBinder : Binder() {
        fun getService() = this@TrackingService
    }

    private val binder = LocalBinder()
    private lateinit var repo: Repository
    private lateinit var fusedLocation: FusedLocationProviderClient

    var sessionId: Long = -1L
        private set
    var isTracking = false
        private set

    private var totalDistanceMeters = 0f
    private var lastLat = Double.NaN
    private var lastLon = Double.NaN

    private val locationCallback = object : LocationCallback() {
        override fun onLocationResult(result: LocationResult) {
            val loc = result.lastLocation ?: return
            if (!isTracking || sessionId < 0) return

            val point = TrackPoint(
                sessionId = sessionId,
                latitude = loc.latitude,
                longitude = loc.longitude,
                altitude = loc.altitude,
                speedMs = if (loc.hasSpeed()) loc.speed else 0f,
                bearing = if (loc.hasBearing()) loc.bearing else 0f,
                accuracy = if (loc.hasAccuracy()) loc.accuracy else 0f,
                timestamp = loc.time
            )

            lifecycleScope.launch { repo.addTrackPoint(point) }

            // Accumulate distance
            if (!lastLat.isNaN()) {
                totalDistanceMeters += haversine(lastLat, lastLon, loc.latitude, loc.longitude)
            }
            lastLat = loc.latitude
            lastLon = loc.longitude

            // Broadcast live update
            val intent = Intent(ACTION_LOCATION_UPDATE).apply {
                putExtra(EXTRA_SPEED_KMH, point.speedKmh)
                putExtra(EXTRA_DISTANCE_M, totalDistanceMeters)
                putExtra(EXTRA_LAT, loc.latitude)
                putExtra(EXTRA_LON, loc.longitude)
            }
            sendBroadcast(intent)

            updateNotification(point.speedKmh, totalDistanceMeters)
        }
    }

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this)
        fusedLocation = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        when (intent?.action) {
            ACTION_START -> {
                sessionId = intent.getLongExtra(EXTRA_SESSION_ID, -1L)
                startTracking()
            }
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY
    }

    private fun startTracking() {
        isTracking = true
        totalDistanceMeters = 0f
        lastLat = Double.NaN
        lastLon = Double.NaN

        val req = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1_000L)
            .setMinUpdateIntervalMillis(500L)
            .setMaxUpdateDelayMillis(2_000L)
            .build()

        try {
            fusedLocation.requestLocationUpdates(req, locationCallback, Looper.getMainLooper())
        } catch (e: SecurityException) {
            stopSelf()
            return
        }

        startForeground(NOTIF_ID, buildNotification(0f, 0f))
    }

    private fun stopTracking() {
        isTracking = false
        fusedLocation.removeLocationUpdates(locationCallback)
        if (sessionId >= 0) {
            lifecycleScope.launch { repo.finishSession(sessionId) }
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return binder
    }

    // ── Notification ─────────────────────────────────────────────────────────

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Efoil Session Tracking",
            NotificationManager.IMPORTANCE_LOW
        ).apply { description = "GPS tracking during efoil sessions" }
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun buildNotification(speedKmh: Float, distanceM: Float): Notification {
        val tapIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, SessionMapActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_SESSION_ID, sessionId)
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val km = distanceM / 1000f
        val knots = speedKmh / 1.852f
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Efoil session in progress")
            .setContentText("%.1f km/h (%.1f kts)  •  %.2f km".format(speedKmh, knots, km))
            .setSmallIcon(R.drawable.ic_wave)
            .setContentIntent(tapIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
    }

    private fun updateNotification(speedKmh: Float, distanceM: Float) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIF_ID, buildNotification(speedKmh, distanceM))
    }

    // ── Haversine ────────────────────────────────────────────────────────────

    private fun haversine(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Float {
        val r = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = Math.sin(dLat / 2).let { it * it } +
                Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                Math.sin(dLon / 2).let { it * it }
        return (r * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a))).toFloat()
    }
}
