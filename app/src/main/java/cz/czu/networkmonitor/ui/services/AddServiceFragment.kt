package cz.czu.networkmonitor.ui.services

import android.content.Context
import android.database.SQLException
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.checkbox.MaterialCheckBox
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import cz.czu.networkmonitor.R
import cz.czu.networkmonitor.data.local.MonitorCheckEntity
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.TargetEntity
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import kotlinx.coroutines.launch

class AddServiceFragment : Fragment(R.layout.fragment_add_service) {

    interface Listener {
        fun onAddServiceCancelled()
        fun onAddServiceSaved()
    }

    private var listener: Listener? = null

    override fun onAttach(context: Context){
        super.onAttach(context)
        listener = context as? Listener
            ?: throw IllegalStateException("Activity must implement AddServiceFragment.Listener")
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        view.findViewById<MaterialToolbar>(R.id.addServiceToolbar).setNavigationOnClickListener{
            listener?.onAddServiceCancelled()
        }

        view.findViewById<View>(R.id.cancelAddServiceButton).setOnClickListener{
            listener?.onAddServiceCancelled()
        }

        view.findViewById<View>(R.id.saveServiceButton).setOnClickListener{
            saveService(view)
        }

        val intervalInput = view.findViewById<MaterialAutoCompleteTextView>(R.id.serviceIntervalInput)
        val intervals = resources.getStringArray(R.array.monitoring_intervals)

        intervalInput.setSimpleItems(R.array.monitoring_intervals)
        intervalInput.setText(intervals.first(), false)
    }

    override fun onDetach() {
        super.onDetach()
        listener = null
    }

    private fun saveService(view: View){
        val nameInput = view.findViewById<TextInputEditText>(R.id.serviceNameInput)
        val addressInput = view.findViewById<TextInputEditText>(R.id.serviceAddressInput)
        val nameLayout = view.findViewById<TextInputLayout>(R.id.serviceNameLayout)
        val addressLayout = view.findViewById<TextInputLayout>(R.id.serviceAddressLayout)
        val intervalLayout = view.findViewById<TextInputLayout>(R.id.serviceIntervalLayout)

        val httpCheck = view.findViewById<MaterialCheckBox>(R.id.serviceCheckHttp)
        val pingCheck = view.findViewById<MaterialCheckBox>(R.id.serviceCheckPing)
        val dnsCheck = view.findViewById<MaterialCheckBox>(R.id.serviceCheckDns)

        val intervalInput = view.findViewById<MaterialAutoCompleteTextView>(R.id.serviceIntervalInput)
        val saveBtn = view.findViewById<View>(R.id.saveServiceButton)

        nameLayout.error = null
        addressLayout.error = null
        intervalLayout.error = null

        val name = nameInput.text?.toString()?.trim().orEmpty()
        val address = addressInput.text?.toString()?.trim().orEmpty()

        if(name.isEmpty()){
            nameLayout.error = getString(R.string.validation_name)
            return
        }
        if(address.isEmpty()){
            addressLayout.error = getString(R.string.validation_address)
            return
        }
        if(!httpCheck.isChecked && !pingCheck.isChecked && !dnsCheck.isChecked){
            Toast.makeText(requireContext(), R.string.validation_check_type, Toast.LENGTH_SHORT).show()
            return
        }

        val interval = intervalInput.text.toString().filter { it.isDigit() }.toIntOrNull()
        if(interval == null || interval <= 0){
            intervalLayout.error = getString(R.string.validation_interval)
            return
        }

        val httpScheme = address.startsWith("http://", ignoreCase = true) || address.startsWith("https://", ignoreCase = true)
        if(address.startsWith("://") && !httpScheme){
            addressLayout.error = getString(R.string.validation_host)
            return
        }

        if(address.contains("://") && !httpScheme){
            addressLayout.error = getString(R.string.validation_host)
            return
        }
        val webAddr = if(httpScheme) address else "https://$address"

        val host = Uri.parse(webAddr).host?.takeIf { it.isNotEmpty() }
        if(host == null){
            addressLayout.error = getString(R.string.validation_host)
            return
        }

        val checks = buildList{
            if(httpCheck.isChecked){
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.HTTP,
                        address = webAddr
                    )
                )
            }
            if(pingCheck.isChecked){
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.PING,
                        address = host
                    )
                )
            }
            if(dnsCheck.isChecked){
                add(
                    MonitorCheckEntity(
                        targetId = 0,
                        type = MonitorTargetType.DNS,
                        address = host
                    )
                )
            }
        }

        val target = TargetEntity(name = name, intervalMinutes = interval)
        saveBtn.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch{
            try{
                val database = MonitoringDatabase.getInstance(requireContext().applicationContext)
                val repo = MonitoringRepository(database)
                val targetId = repo.addTarget(target, checks)

                Toast.makeText(requireContext(), getString(R.string.target_saved, name, targetId), Toast.LENGTH_SHORT).show()

                listener?.onAddServiceSaved()
            }catch (exception: IllegalArgumentException){
                saveBtn.isEnabled = true
                Toast.makeText(requireContext(), exception.message, Toast.LENGTH_SHORT).show()
            }catch (exception: SQLException){
                saveBtn.isEnabled = true
                Toast.makeText(requireContext(), exception.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}