package cz.czu.networkmonitor

import android.os.Bundle
import android.view.Gravity
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    private lateinit var bottomNavigation: BottomNavigationView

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
        bottomNavigation.setOnItemSelectedListener { item ->
            showScreen(item.title)
            true
        }

        if (savedInstanceState == null) {
            bottomNavigation.selectedItemId = R.id.nav_overview
        } else {
            showScreen(bottomNavigation.menu.findItem(bottomNavigation.selectedItemId).title)
        }
    }

    private fun showScreen(title: CharSequence?) {
        val screen = TextView(this).apply {
            text = getString(R.string.screen_placeholder, title ?: "")
            textSize = 20f
            gravity = Gravity.CENTER
        }
        findViewById<android.widget.FrameLayout>(R.id.screenContainer).removeAllViews()
        findViewById<android.widget.FrameLayout>(R.id.screenContainer).addView(screen)
    }
}
