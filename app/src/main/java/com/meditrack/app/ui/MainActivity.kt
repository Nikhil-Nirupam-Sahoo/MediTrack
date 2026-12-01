package com.meditrack.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.commit
import androidx.lifecycle.lifecycleScope
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.databinding.ActivityMainBinding
import com.meditrack.app.ui.auth.LoginActivity
import com.meditrack.app.ui.common.MainViewModel
import com.meditrack.app.ui.history.HistoryFragment
import com.meditrack.app.ui.home.HomeFragment
import com.meditrack.app.ui.medicines.MedicinesFragment
import com.meditrack.app.ui.profile.ProfileFragment
import com.meditrack.app.ui.schedule.ScheduleFragment
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val app: MediTrackApp by lazy { application as MediTrackApp }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                app.notificationHelper.createChannels()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!app.session.isLoggedIn) {
            goToLogin()
            return
        }
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }

        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_home
        } else {
            showTab(binding.bottomNav.selectedItemId)
        }

        handleIntentTab(intent)
        requestNotificationPermission()
        refreshReminders()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntentTab(intent)
    }

    override fun onResume() {
        super.onResume()
        if (!app.session.isLoggedIn) {
            goToLogin()
            return
        }
        refreshReminders()
    }

    fun selectTab(itemId: Int) {
        binding.bottomNav.selectedItemId = itemId
    }

    private fun showTab(itemId: Int) {
        val tag = itemId.toString()
        supportFragmentManager.commit {
            setReorderingAllowed(true)
            supportFragmentManager.fragments.forEach { hide(it) }
            val existing = supportFragmentManager.findFragmentByTag(tag)
            if (existing != null) {
                show(existing)
            } else {
                add(R.id.fragmentContainer, createFragment(itemId), tag)
            }
        }
    }

    private fun createFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_medicines -> MedicinesFragment()
        R.id.nav_schedule -> ScheduleFragment()
        R.id.nav_history -> HistoryFragment()
        R.id.nav_profile -> ProfileFragment()
        else -> HomeFragment()
    }

    private fun handleIntentTab(intent: Intent?) {
        when (intent?.getStringExtra(EXTRA_TAB)) {
            TAB_MEDICINES -> selectTab(R.id.nav_medicines)
            TAB_SCHEDULE -> selectTab(R.id.nav_schedule)
            TAB_HISTORY -> selectTab(R.id.nav_history)
            TAB_PROFILE -> selectTab(R.id.nav_profile)
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < 33) return
        val prefs = getSharedPreferences("onboarding", MODE_PRIVATE)
        if (prefs.getBoolean("notification_asked", false)) return
        prefs.edit().putBoolean("notification_asked", true).apply()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshReminders() {
        lifecycleScope.launch {
            app.repository.generateLogsForDate()
            app.repository.rescheduleAllAlarms()
        }
    }

    private fun goToLogin() {
        startActivity(
            Intent(this, LoginActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        )
        finish()
    }

    companion object {
        const val EXTRA_TAB = "extra_tab"
        const val TAB_MEDICINES = "medicines"
        const val TAB_SCHEDULE = "schedule"
        const val TAB_HISTORY = "history"
        const val TAB_PROFILE = "profile"
    }
}
