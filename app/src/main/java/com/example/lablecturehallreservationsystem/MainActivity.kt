package com.example.lablecturehallreservationsystem

import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavController
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.AppBarConfiguration
import androidx.navigation.ui.navigateUp
import androidx.navigation.ui.setupActionBarWithNavController
import com.example.lablecturehallreservationsystem.data.SessionManager
import com.example.lablecturehallreservationsystem.databinding.ActivityMainBinding
import com.example.lablecturehallreservationsystem.notifications.NotificationHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/**
 * Single-activity host managing Jetpack Navigation, MaterialToolbar, theme switching, and logout.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var appBarConfiguration: AppBarConfiguration
    private lateinit var binding: ActivityMainBinding
    private lateinit var sessionManager: SessionManager
    private lateinit var navController: NavController
    private var showLogoutAction = false

    override fun onCreate(savedInstanceState: Bundle?) {
        sessionManager = SessionManager(this)
        sessionManager.applySavedTheme()

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        setSupportActionBar(binding.toolbar)
        NotificationHelper.ensureChannel(this)

        val navHostFragment =
            supportFragmentManager.findFragmentById(R.id.nav_host_fragment_content_main) as NavHostFragment
        navController = navHostFragment.navController

        appBarConfiguration = AppBarConfiguration(
            setOf(R.id.welcomeFragment, R.id.dashboardFragment)
        )
        setupActionBarWithNavController(navController, appBarConfiguration)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            showLogoutAction = destination.id in setOf(
                R.id.dashboardFragment,
                R.id.reservationDetailFragment,
                R.id.createReservationFragment
            )
            invalidateOptionsMenu()
        }
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_main, menu)
        menu.findItem(R.id.action_logout)?.isVisible = showLogoutAction
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_toggle_theme -> {
                sessionManager.toggleDarkMode()
                true
            }
            R.id.action_logout -> {
                confirmLogout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Sign Out")
            .setMessage("Do you want to sign out of CampusSpace?")
            .setPositiveButton("Sign Out") { _, _ ->
                sessionManager.logout()
                navController.navigate(R.id.action_dashboard_to_welcome)
            }
            .setNegativeButton("Stay", null)
            .show()
    }

    override fun onSupportNavigateUp(): Boolean {
        return navController.navigateUp(appBarConfiguration) || super.onSupportNavigateUp()
    }
}
