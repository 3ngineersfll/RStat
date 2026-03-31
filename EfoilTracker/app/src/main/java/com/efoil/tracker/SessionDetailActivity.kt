package com.efoil.tracker

import android.graphics.Color
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.efoil.tracker.data.Repository
import com.efoil.tracker.databinding.ActivitySessionDetailBinding
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.overlay.Polyline
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max
import kotlin.math.min

class SessionDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySessionDetailBinding
    private lateinit var repo: Repository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().load(this, getPreferences(MODE_PRIVATE))
        binding = ActivitySessionDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.apply {
            title = "Session Detail"
            setDisplayHomeAsUpEnabled(true)
        }

        repo = Repository(this)
        val sessionId = intent.getLongExtra(TrackingService.EXTRA_SESSION_ID, -1L)

        setupMap()
        loadSession(sessionId)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun setupMap() {
        binding.mapView.apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(15.0)
        }
    }

    private fun loadSession(sessionId: Long) {
        lifecycleScope.launch {
            val session = repo.getSession(sessionId) ?: return@launch
            val points = repo.getTrackPoints(sessionId)

            // Stats
            val sdf = SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.getDefault())
            val durationMs = (session.endTime ?: session.startTime) - session.startTime
            val mins = durationMs / 60_000
            val secs = (durationMs % 60_000) / 1000

            binding.tvSessionName.text = session.name
            binding.tvDate.text = sdf.format(Date(session.startTime))
            binding.tvDuration.text = "${mins}m ${secs}s"
            binding.tvDistance.text = "%.2f km".format(session.totalDistanceMeters / 1000f)
            binding.tvMaxSpeed.text = "%.1f km/h  (%.1f kts)".format(
                session.maxSpeedKmh, session.maxSpeedKmh / 1.852f
            )
            binding.tvAvgSpeed.text = "%.1f km/h".format(session.avgSpeedKmh)
            binding.tvPoints.text = "${session.pointCount} GPS points"

            // Draw route
            if (points.size >= 2) {
                val geoPoints = points.map { GeoPoint(it.latitude, it.longitude) }
                val polyline = Polyline(binding.mapView).apply {
                    setPoints(geoPoints)
                    outlinePaint.color = Color.parseColor("#FF5722")
                    outlinePaint.strokeWidth = 8f
                }
                binding.mapView.overlays.add(polyline)

                // Zoom to fit
                var minLat = Double.MAX_VALUE; var maxLat = -Double.MAX_VALUE
                var minLon = Double.MAX_VALUE; var maxLon = -Double.MAX_VALUE
                for (p in geoPoints) {
                    minLat = min(minLat, p.latitude); maxLat = max(maxLat, p.latitude)
                    minLon = min(minLon, p.longitude); maxLon = max(maxLon, p.longitude)
                }
                val box = BoundingBox(maxLat, maxLon, minLat, minLon)
                binding.mapView.post {
                    binding.mapView.zoomToBoundingBox(box, true, 80)
                }

                // Start/end markers
                addMarker(geoPoints.first(), "Start", Color.GREEN)
                addMarker(geoPoints.last(), "Finish", Color.RED)

                binding.mapView.invalidate()
            }
        }
    }

    private fun addMarker(point: GeoPoint, title: String, color: Int) {
        val marker = org.osmdroid.views.overlay.Marker(binding.mapView).apply {
            position = point
            setAnchor(org.osmdroid.views.overlay.Marker.ANCHOR_CENTER, org.osmdroid.views.overlay.Marker.ANCHOR_BOTTOM)
            this.title = title
        }
        binding.mapView.overlays.add(marker)
    }

    override fun onResume() {
        super.onResume()
        binding.mapView.onResume()
    }

    override fun onPause() {
        super.onPause()
        binding.mapView.onPause()
    }
}
