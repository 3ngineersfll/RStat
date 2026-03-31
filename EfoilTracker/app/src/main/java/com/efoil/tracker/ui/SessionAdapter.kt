package com.efoil.tracker.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.efoil.tracker.data.Session
import com.efoil.tracker.databinding.ItemSessionBinding
import java.text.SimpleDateFormat
import java.util.*

class SessionAdapter(
    private val onItemClick: (Session) -> Unit,
    private val onDeleteClick: (Session) -> Unit
) : ListAdapter<Session, SessionAdapter.ViewHolder>(DiffCallback) {

    inner class ViewHolder(private val binding: ItemSessionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(session: Session) {
            val sdf = SimpleDateFormat("MMM d, yyyy  HH:mm", Locale.getDefault())
            val durationMs = (session.endTime ?: session.startTime) - session.startTime
            val mins = durationMs / 60_000

            binding.tvSessionName.text = session.name
            binding.tvDate.text = sdf.format(Date(session.startTime))
            binding.tvStats.text =
                "%.1f km  •  %.1f km/h max  •  %d min".format(
                    session.totalDistanceMeters / 1000f,
                    session.maxSpeedKmh,
                    mins
                )

            binding.root.setOnClickListener { onItemClick(session) }
            binding.btnDelete.setOnClickListener { onDeleteClick(session) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemSessionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    companion object DiffCallback : DiffUtil.ItemCallback<Session>() {
        override fun areItemsTheSame(a: Session, b: Session) = a.id == b.id
        override fun areContentsTheSame(a: Session, b: Session) = a == b
    }
}
