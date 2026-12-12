package cz.czu.networkmonitor.ui.services

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.data.local.MonitorCheckEntity
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.TargetWithChecks
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import kotlinx.coroutines.launch

class ServiceDetailFragment : Fragment(R.layout.fragment_service_detail) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<MaterialToolbar>(R.id.detailToolbar)
            .setNavigationOnClickListener {
                requireActivity().onBackPressedDispatcher.onBackPressed()
            }

        val targetId = requireArguments().getLong(ARG_TARGET_ID)
        val dao = MonitoringDatabase.getInstance(requireContext().applicationContext)
            .monitoringDao()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeTargetWithChecks(targetId).collect { target ->
                    render(view, target)
                }
            }
        }
    }

    private fun render(view: View, target: TargetWithChecks?) {
        val serviceName = view.findViewById<TextView>(R.id.detailServiceName)
        val overallStatus = view.findViewById<TextView>(R.id.detailOverallStatus)
        val lastCheck = view.findViewById<TextView>(R.id.detailLastCheck)
        val checksContainer = view.findViewById<LinearLayout>(R.id.detailChecksContainer)
        val emptyChecks = view.findViewById<TextView>(R.id.detailChecksEmpty)

        overallStatus.setText(R.string.service_status_unknown)
        lastCheck.setText(R.string.service_detail_last_check_pending)
        checksContainer.removeAllViews()

        if (target == null) {
            serviceName.setText(R.string.service_detail_target_missing)
            emptyChecks.setText(R.string.service_detail_no_checks)
            checksContainer.addView(emptyChecks)
            return
        }

        serviceName.text = target.target.name
        val checks = target.checks
        if (checks.isEmpty()) {
            emptyChecks.setText(R.string.service_detail_no_checks)
            checksContainer.addView(emptyChecks)
            return
        }

        checks.forEachIndexed { index, check ->
            checksContainer.addView(createCheckRow(check))
            if (index < checks.lastIndex) {
                checksContainer.addView(createDivider())
            }
        }
    }

    private fun createCheckRow(check: MonitorCheckEntity): View {
        val context = requireContext()
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, context.dp(12), 0, context.dp(12))
        }
        val type = TextView(context).apply {
            setText(check.type.toDisplayName())
            setTextColor(context.getColor(R.color.detail_text_primary))
            textSize = 15f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
        val address = TextView(context).apply {
            text = check.address
            setTextColor(context.getColor(R.color.detail_text_secondary))
            textSize = 14f
            if (!check.enabled) {
                alpha = 0.6f
            }
        }
        row.addView(type)
        row.addView(address)
        return row
    }

    private fun createDivider(): View =
        View(requireContext()).apply {
            setBackgroundColor(requireContext().getColor(R.color.detail_divider))
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                requireContext().dp(1)
            )
        }

    private fun MonitorTargetType.toDisplayName(): Int =
        when (this) {
            MonitorTargetType.HTTP -> R.string.http_check
            MonitorTargetType.PING -> R.string.ping_check
            MonitorTargetType.DNS -> R.string.dns_check
        }

    private fun android.content.Context.dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val ARG_TARGET_ID = "target_id"

        fun newInstance(targetId: Long): ServiceDetailFragment =
            ServiceDetailFragment().apply {
                arguments = Bundle().apply {
                    putLong(ARG_TARGET_ID, targetId)
                }
            }
    }
}
