package com.meditrack.app.ui.profile

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.meditrack.app.MediTrackApp
import com.meditrack.app.R
import com.meditrack.app.databinding.FragmentProfileBinding
import com.meditrack.app.ui.MainActivity
import com.meditrack.app.ui.auth.LoginActivity
import com.meditrack.app.ui.common.MainViewModel
import com.meditrack.app.ui.help.HelpActivity
import com.meditrack.app.util.ThemeManager
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!
    private val vm: MainViewModel by activityViewModels()
    private val app: MediTrackApp by lazy { requireActivity().application as MediTrackApp }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            applyNotificationSetting(granted, showToast = true)
            if (!granted) {
                Toast.makeText(
                    requireContext(),
                    R.string.notifications_disabled,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        binding.tvProfileName.text = vm.userName
        binding.tvProfileEmail.text = vm.userEmail
        binding.tvProfileInitial.text =
            vm.userName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"

        val memberSince = app.session.memberSince
        if (memberSince > 0) {
            val date = Instant.ofEpochMilli(memberSince)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(DateTimeFormatter.ofPattern("MMMM yyyy"))
            binding.tvMemberSince.text = getString(R.string.member_since, date)
        } else {
            binding.tvMemberSince.visibility = View.GONE
        }

        binding.tvVersion.text = getString(R.string.version, versionName())

        bindNotificationSwitch()
        binding.btnExactSettings.setOnClickListener { openExactAlarmSettings() }
        binding.btnLogout.setOnClickListener { confirmLogout() }
        binding.cardAppearance.setOnClickListener { showThemeDialog() }
        binding.cardHelp.setOnClickListener {
            startActivity(Intent(requireContext(), HelpActivity::class.java))
        }
        binding.cardHistory.setOnClickListener {
            (activity as? MainActivity)?.openHistory()
        }
        updateThemeSummary()

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    vm.medicines.collect { binding.tvMedicineCount.text = it.size.toString() }
                }
                launch {
                    vm.schedules.collect { binding.tvScheduleCount.text = it.size.toString() }
                }
                launch {
                    vm.logCount.collect { binding.tvLogCount.text = it.toString() }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        updateExactAlarmRow()
        updateThemeSummary()
    }

    private fun updateThemeSummary() {
        if (_binding == null) return
        binding.tvThemeSummary.setText(
            when (ThemeManager.currentMode(requireContext())) {
                ThemeManager.MODE_LIGHT -> R.string.theme_summary_light
                ThemeManager.MODE_DARK -> R.string.theme_summary_dark
                else -> R.string.theme_summary_system
            }
        )
    }

    private fun showThemeDialog() {
        val labels = arrayOf(
            getString(R.string.theme_system),
            getString(R.string.theme_light),
            getString(R.string.theme_dark)
        )
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.theme_dialog_title))
            .setSingleChoiceItems(
                labels,
                ThemeManager.currentMode(requireContext())
            ) { dialog, which ->
                // A night-mode change recreates the activity; ask it to return to Profile.
                requireContext()
                    .getSharedPreferences(MainActivity.PREFS_NAV, android.content.Context.MODE_PRIVATE)
                    .edit()
                    .putInt(MainActivity.KEY_RESTORE_TAB, R.id.nav_profile)
                    .apply()
                ThemeManager.setMode(requireContext(), which)
                updateThemeSummary()
                dialog.dismiss()
            }
            .setNegativeButton(getString(R.string.cancel), null)
            .show()
    }

    private fun bindNotificationSwitch() {
        binding.switchNotifications.setOnCheckedChangeListener(null)
        binding.switchNotifications.isChecked = app.session.notificationsEnabled
        binding.switchNotifications.setOnCheckedChangeListener { _, checked ->
            if (checked && Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                applyNotificationSetting(checked, showToast = true)
            }
        }
    }

    private fun applyNotificationSetting(enabled: Boolean, showToast: Boolean) {
        app.session.notificationsEnabled = enabled
        _binding?.let {
            it.switchNotifications.setOnCheckedChangeListener(null)
            it.switchNotifications.isChecked = enabled
            it.switchNotifications.setOnCheckedChangeListener { _, checked ->
                applyNotificationSetting(checked, showToast = true)
            }
        }
        if (!enabled) {
            app.notificationHelper.cancelAll()
        }
        if (showToast && _binding != null) {
            Toast.makeText(
                requireContext(),
                if (enabled) R.string.notifications_enabled else R.string.notifications_disabled,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private fun updateExactAlarmRow() {
        if (_binding == null) return
        val canExact = app.alarmScheduler.canScheduleExact()
        binding.tvExactAlarmStatus.text = getString(
            if (canExact) R.string.exact_alarms_on else R.string.exact_alarms_off
        )
        binding.btnExactSettings.visibility = if (canExact) View.GONE else View.VISIBLE
    }

    private fun openExactAlarmSettings() {
        try {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${requireContext().packageName}")
                )
            } else {
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${requireContext().packageName}")
                )
            }
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:${requireContext().packageName}")
                )
            )
        }
    }

    private fun confirmLogout() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.logout))
            .setMessage(getString(R.string.logout_confirm))
            .setNegativeButton(getString(R.string.cancel), null)
            .setPositiveButton(getString(R.string.logout)) { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    app.repository.logoutAndClear()
                    startActivity(
                        Intent(requireContext(), LoginActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    )
                    requireActivity().finish()
                }
            }
            .show()
    }

    private fun versionName(): String {
        return runCatching {
            requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0).versionName
        }.getOrNull() ?: "1.0"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
