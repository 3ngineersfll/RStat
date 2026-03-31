package com.efoil.tracker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.efoil.tracker.data.Repository
import com.efoil.tracker.databinding.ActivityMainBinding
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var repo: Repository

    private val locationPermissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        if (grants.values.all { it }) {
            launchNewSession()
        } else {
            Toast.makeText(this, "Location permission is required to track sessions", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        repo = Repository(this)

        binding.btnStartSession.setOnClickListener {
            if (hasLocationPermission()) {
                launchNewSession()
            } else {
                permissionLauncher.launch(locationPermissions)
            }
        }

        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }

        loadLastSessionSummary()
    }

    override fun onResume() {
        super.onResume()
        loadLastSessionSummary()
    }

    private fun loadLastSessionSummary() {
        lifecycleScope.launch {
            val session = repo.getSession(0) ?: repo.allSessions.value?.firstOrNull()
            // Use LiveData observe instead
        }

        repo.allSessions.observe(this) { sessions ->
            val last = sessions.firstOrNull()
            if (last != null) {
                val sdf = SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.getDefault())
                val date = sdf.format(Date(last.startTime))
                val durationMs = (last.endTime ?: last.startTime) - last.startTime
                val mins = durationMs / 60_000
                binding.tvLastSession.text =
                    "Last: $date\n" +
                    "%.1f km  •  %.1f km/h max  •  ${mins} min".format(
                        last.totalDistanceMeters / 1000f,
                        last.maxSpeedKmh
                    )
                binding.tvSessionCount.text = "${sessions.size} sessions recorded"
            } else {
                binding.tvLastSession.text = "No sessions yet — get on the water!"
                binding.tvSessionCount.text = "0 sessions recorded"
            }
        }
    }

    private fun launchNewSession() {
        lifecycleScope.launch {
            val sessionName = "Session ${SimpleDateFormat("MMM d HH:mm", Locale.getDefault()).format(Date())}"
            val sessionId = repo.startSession(sessionName)
            val intent = Intent(this@MainActivity, SessionMapActivity::class.java).apply {
                putExtra(TrackingService.EXTRA_SESSION_ID, sessionId)
            }
            startActivity(intent)
        }
    }

    private fun hasLocationPermission() = locationPermissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }
}
