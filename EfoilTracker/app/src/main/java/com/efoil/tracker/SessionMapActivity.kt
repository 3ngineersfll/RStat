package com.efoil.tracker

import android.content.*
import android.graphics.Color
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.widget.Chronometer
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.efoil.tracker.databinding.ActivitySessionMapBinding
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class SessionMapActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionMapBinding
    private var sessionId = -1L
    private var service: TrackingService? = null
    private var bound = false

    private lateinit var routeOverlay: Polyline
    private var locationOverlay: MyLocationNewOverlay? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = (binder as TrackingService.LocalBinder).getService()
            bound = true
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            bound = false
        }
    }

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val speedKmh = intent?.getFloatExtra(TrackingService.EXTRA_SPEED_KMH, 0f) ?: 0f
            val distM = intent?.getFloatExtra(TrackingService.EXTRA_DISTANCE_M, 0f) ?: 0f
            val lat = intent?.getDoubleExtra(TrackingService.EXTRA_LAT, 0.0) ?: 0.0
            val lon = intent?.getDoubleExtra(TrackingService.EXTRA_LON, 0.0) ?: 0.0
            onLocationUpdate(speedKmh, distM, lat, lon)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, getPreferences(MODE_PRIVATE))
        binding = ActivitySessionMapBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sessionId = intent.getLongExtra(TrackingService.EXTRA_SESSION_ID, -1L)

        setupMap()
        startTrackingService()
        bindTrackingService()

        binding.btnStop.setOnClickListener { confirmStop() }

        binding.chronometer.base = SystemClock.elapsedRealtime()
        binding.chronometer.start()
    }

    private fun setupMap() {
        val map = binding.mapView
        map.setTileSource(TileSourceFactory.MAPNIK)
        map.setMultiTouchControls(true)
        map.controller.setZoom(17.0)

        // Route line
        routeOverlay = Polyline(map).apply {
            outlinePaint.color = Color.parseColor("#FF5722")
            outlinePaint.strokeWidth = 8f
        }
        map.overlays.add(routeOverlay)

        // Current position dot
        locationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this), map).apply {
            enableMyLocation()
            enableFollowLocation()
        }
        map.overlays.add(locationOverlay)
    }

    private fun startTrackingService() {
        val intent = Intent(this, TrackingService::class.java).apply {
            action = TrackingService.ACTION_START
            putExtra(TrackingService.EXTRA_SESSION_ID, sessionId)
        }
        startForegroundService(intent)
    }

    private fun bindTrackingService() {
        val intent = Intent(this, TrackingService::class.java)
        bindService(intent, connection, BIND_AUTO_CREATE)
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
        registerReceiver(
            updateReceiver,
            IntentFilter(TrackingService.ACTION_LOCATION_UPDATE),
            RECEIVER_NOT_EXPORTED
        )
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
        unregisterReceiver(updateReceiver)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (bound) {
            unbindService(connection)
            bound = false
        }
    }

    override fun onBackPressed() {
        confirmStop()
    }

    private fun onLocationUpdate(speedKmh: Float, distM: Float, lat: Double, lon: Double) {
        val knots = speedKmh / 1.852f
        binding.tvSpeed.text     = "%.1f".format(speedKmh)
        binding.tvSpeedUnit.text = "km/h"
        binding.tvKnots.text     = "%.1f kts".format(knots)
        binding.tvDistance.text  = "%.2f km".format(distM / 1000f)

        // Append point to route
        val gp = GeoPoint(lat, lon)
        routeOverlay.addPoint(gp)
        binding.mapView.invalidate()
    }

    private fun confirmStop() {
        AlertDialog.Builder(this)
            .setTitle("Stop Session")
            .setMessage("End this efoil session?")
            .setPositiveButton("Stop") { _, _ -> stopSession() }
            .setNegativeButton("Keep Going", null)
            .show()
    }

    private fun stopSession() {
        binding.chronometer.stop()
        val stopIntent = Intent(this, TrackingService::class.java).apply {
            action = TrackingService.ACTION_STOP
        }
        startService(stopIntent)

        // Open summary
        val intent = Intent(this, SessionDetailActivity::class.java).apply {
            putExtra(TrackingService.EXTRA_SESSION_ID, sessionId)
        }
        startActivity(intent)
        finish()
    }
}
