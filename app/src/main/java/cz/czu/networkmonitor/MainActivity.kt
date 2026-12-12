package cz.czu.networkmonitor

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import cz.czu.networkmonitor.data.local.MonitoringDatabase
import cz.czu.networkmonitor.ui.services.ServiceAdapter
import cz.czu.networkmonitor.ui.services.AddServiceFragment
import cz.czu.networkmonitor.ui.services.ServiceDetailFragment
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity(), AddServiceFragment.Listener {
    private lateinit var bottomNavigation: BottomNavigationView
    private var screenJob: Job? = null
    private val secondaryScreenBackCallback = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            showServicesScreen()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        bottomNavigation = findViewById(R.id.bottomNavigation)
        onBackPressedDispatcher.addCallback(this, secondaryScreenBackCallback)
        bottomNavigation.setOnItemSelectedListener { item ->
            showScreen(item.itemId, item.title)
            true
        }

        if (savedInstanceState == null) {
            bottomNavigation.selectedItemId = R.id.nav_overview
        } else {
            val selectedItem = bottomNavigation.menu.findItem(bottomNavigation.selectedItemId)
            showScreen(selectedItem.itemId, selectedItem.title)
        }
    }

    private fun showScreen(itemId: Int, title: CharSequence?) {
        secondaryScreenBackCallback.isEnabled = false
        screenJob?.cancel()

        supportFragmentManager.findFragmentById(R.id.screenContainer)?.let { fragment ->
            supportFragmentManager.beginTransaction()
                .remove(fragment)
                .commitNow()
        }

        val container = findViewById<FrameLayout>(R.id.screenContainer)
        container.removeAllViews()

        if (itemId == R.id.nav_services) {
            val servicesView = layoutInflater.inflate(R.layout.fragment_service, container, false)
            container.addView(servicesView)
            showServices(servicesView)
            return
        }

        val screen = TextView(this).apply {
            text = getString(R.string.screen_placeholder, title ?: "")
            textSize = 20f
            gravity = Gravity.CENTER
        }
        container.addView(screen)
    }

    private fun showServices(screen: View) {
        val adapter = ServiceAdapter(::showServiceDetail)
        val recyclerView = screen.findViewById<RecyclerView>(R.id.servicesRecyclerView)
        val emptyState = screen.findViewById<TextView>(R.id.emptyServicesText)

        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter
        screen.findViewById<View>(R.id.addServiceButton).setOnClickListener {
            showAddServiceScreen()
        }

        val dao = MonitoringDatabase.getInstance(applicationContext).monitoringDao()
        screenJob = lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.observeTargetsWithChecks().collect { targets ->
                    adapter.submitList(targets)
                    emptyState.visibility = if (targets.isEmpty()) View.VISIBLE else View.GONE
                }
            }
        }
    }

    private fun showAddServiceScreen() {
        screenJob?.cancel()

        val container = findViewById<FrameLayout>(R.id.screenContainer)
        container.removeAllViews()
        secondaryScreenBackCallback.isEnabled = true

        supportFragmentManager.beginTransaction()
            .replace(R.id.screenContainer, AddServiceFragment())
            .commitNow()
    }

    private fun showServiceDetail(targetId: Long) {
        screenJob?.cancel()
        findViewById<FrameLayout>(R.id.screenContainer).removeAllViews()
        secondaryScreenBackCallback.isEnabled = true

        supportFragmentManager.beginTransaction()
            .replace(R.id.screenContainer, ServiceDetailFragment.newInstance(targetId))
            .commitNow()
    }

    private fun showServicesScreen() {
        val servicesItem = bottomNavigation.menu.findItem(R.id.nav_services)
        showScreen(servicesItem.itemId, servicesItem.title)
    }

    override fun onAddServiceCancelled() {
        showServicesScreen()
    }

    override fun onAddServiceSaved() {
        showServicesScreen()
    }
}
