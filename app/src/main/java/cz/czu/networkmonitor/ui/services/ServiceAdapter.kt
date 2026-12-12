package cz.czu.networkmonitor.ui.services

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.data.local.TargetWithChecks
import cz.czu.networkmonitor.monitoring.MonitorTargetType

class ServiceAdapter(private val onServiceClick: (Long ) -> Unit) :
    ListAdapter<TargetWithChecks, ServiceAdapter.ServiceViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ServiceViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_service, parent, false)
        return ServiceViewHolder(view)
    }

    override fun onBindViewHolder(holder: ServiceViewHolder, position: Int) {
        holder.bind(getItem(position), onServiceClick)
    }


    class ServiceViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val status: TextView = itemView.findViewById(R.id.serviceStatus)
        private val name: TextView = itemView.findViewById(R.id.serviceName)
        private val address: TextView = itemView.findViewById(R.id.serviceAddress)
        private val latency: TextView = itemView.findViewById(R.id.serviceLatency)
        private val checks: TextView = itemView.findViewById(R.id.serviceChecks)

        fun bind(item: TargetWithChecks, onServiceClick: (Long) -> Unit) {
            val enabledChecks = item.checks.filter { it.enabled }
            val displayedChecks = enabledChecks.ifEmpty { item.checks }
            val context = itemView.context

            name.text = item.target.name
            address.text = displayedChecks
                .map { it.address }
                .distinct()
                .joinToString(" · ")
                .ifEmpty { context.getString(R.string.service_no_address) }
            checks.text = if (enabledChecks.isEmpty()) {
                context.getString(R.string.service_checks_disabled)
            } else {
                enabledChecks
                    .map { check -> check.type.toDisplayName(context) }
                    .distinct()
                    .joinToString("  ·  ")
            }

            status.text = "●"
            status.contentDescription = context.getString(R.string.service_status_unknown)
            latency.text = context.getString(R.string.response_time_missing)

            itemView.setOnClickListener {
                onServiceClick(item.target.id)
            }
        }

        private fun MonitorTargetType.toDisplayName(context: android.content.Context): String =
            context.getString(
                when (this) {
                    MonitorTargetType.HTTP -> R.string.http_check
                    MonitorTargetType.PING -> R.string.ping_check
                    MonitorTargetType.DNS -> R.string.dns_check
                }
            )
    }

    private companion object {
        val DIFF_CALLBACK = object : DiffUtil.ItemCallback<TargetWithChecks>() {
            override fun areItemsTheSame(
                oldItem: TargetWithChecks,
                newItem: TargetWithChecks
            ): Boolean = oldItem.target.id == newItem.target.id

            override fun areContentsTheSame(
                oldItem: TargetWithChecks,
                newItem: TargetWithChecks
            ): Boolean = oldItem == newItem
        }
    }
}
