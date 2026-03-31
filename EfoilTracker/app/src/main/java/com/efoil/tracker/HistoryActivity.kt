package com.efoil.tracker

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.efoil.tracker.data.Repository
import com.efoil.tracker.data.Session
import com.efoil.tracker.databinding.ActivityHistoryBinding
import com.efoil.tracker.ui.SessionAdapter
import kotlinx.coroutines.launch

class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private lateinit var repo: Repository
    private lateinit var adapter: SessionAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        supportActionBar?.apply {
            title = "Session History"
            setDisplayHomeAsUpEnabled(true)
        }

        repo = Repository(this)
        adapter = SessionAdapter(
            onItemClick = { session -> openDetail(session) },
            onDeleteClick = { session -> deleteSession(session) }
        )
        binding.recyclerView.adapter = adapter

        repo.allSessions.observe(this) { sessions ->
            adapter.submitList(sessions)
            binding.tvEmpty.visibility =
                if (sessions.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    private fun openDetail(session: Session) {
        val intent = android.content.Intent(this, SessionDetailActivity::class.java).apply {
            putExtra(TrackingService.EXTRA_SESSION_ID, session.id)
        }
        startActivity(intent)
    }

    private fun deleteSession(session: Session) {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Delete Session")
            .setMessage("Delete \"${session.name}\"?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch { repo.deleteSession(session) }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }
}
