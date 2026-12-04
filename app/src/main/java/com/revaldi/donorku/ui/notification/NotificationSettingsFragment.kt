package com.revaldi.donorku.ui.notification

import android.Manifest
import android.app.AlarmManager
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentNotificationSettingsBinding
import com.revaldi.donorku.notification.NotificationHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class NotificationSettingsFragment : Fragment() {
    private var _binding: FragmentNotificationSettingsBinding? = null
    private val binding get() = _binding!!
    private val auth by lazy { FirebaseAuth.getInstance() }
    private var reminderDate: Calendar? = null
    private var reminderTimeChosen = false
    private var pendingAfterExactAlarmSettings: (() -> Unit)? = null

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) enableReminders()
        else {
            binding.switchReminderEnabled.isChecked = false
            Toast.makeText(requireContext(), R.string.reminder_permission_required, Toast.LENGTH_LONG).show()
        }
    }

    private val exactAlarmSettingsLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        pendingAfterExactAlarmSettings?.also { action ->
            pendingAfterExactAlarmSettings = null
            action()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentNotificationSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        val userId = auth.currentUser?.uid
        if (userId != null) {
            NotificationHelper.cancelLegacyDonationReminders(requireContext(), userId)
        }
        val enabled = userId?.let { NotificationHelper.isDonorReminderEnabled(requireContext(), it) } == true
        binding.switchReminderEnabled.isChecked = enabled
        if (enabled && userId != null) NotificationHelper.scheduleSavedReminders(requireContext(), userId)

        binding.switchReminderEnabled.setOnCheckedChangeListener { _, checked ->
            if (checked) requestNotificationPermissionOrEnable()
            else userId?.let {
                NotificationHelper.setDonorReminderEnabled(requireContext(), it, false)
                Toast.makeText(requireContext(), R.string.reminder_disabled, Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnReminderDate.setOnClickListener { chooseDate() }
        binding.btnReminderTime.setOnClickListener { chooseTime() }
        binding.btnSaveReminder.setOnClickListener { saveCustomReminder() }
    }

    private fun requestNotificationPermissionOrEnable() {
        if (auth.currentUser == null) {
            binding.switchReminderEnabled.isChecked = false
            Toast.makeText(requireContext(), R.string.reminder_login_required, Toast.LENGTH_LONG).show()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else enableReminders()
    }

    private fun enableReminders() {
        val userId = auth.currentUser?.uid ?: return
        NotificationHelper.createNotificationChannel(requireContext())
        NotificationHelper.setDonorReminderEnabled(requireContext(), userId, true)
        Toast.makeText(requireContext(), R.string.reminder_enabled_toast, Toast.LENGTH_SHORT).show()
    }

    private fun chooseDate() {
        val current = reminderDate?.clone() as? Calendar ?: Calendar.getInstance()
        DatePickerDialog(
            requireContext(),
            { _, year, month, day ->
                reminderTimeChosen = false
                binding.btnReminderTime.setText(R.string.reminder_choose_time)
                reminderDate = Calendar.getInstance().apply {
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, month)
                    set(Calendar.DAY_OF_MONTH, day)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                binding.btnReminderDate.text = getString(
                    R.string.reminder_selected_date,
                    formatDate(reminderDate!!.time)
                )
            },
            current.get(Calendar.YEAR),
            current.get(Calendar.MONTH),
            current.get(Calendar.DAY_OF_MONTH)
        ).apply {
            datePicker.minDate = System.currentTimeMillis()
        }.show()
    }

    private fun chooseTime() {
        val selectedDate = reminderDate ?: run {
            Toast.makeText(requireContext(), R.string.reminder_choose_date_first, Toast.LENGTH_SHORT).show()
            return
        }
        TimePickerDialog(
            requireContext(),
            { _, hour, minute ->
                selectedDate.set(Calendar.HOUR_OF_DAY, hour)
                selectedDate.set(Calendar.MINUTE, minute)
                selectedDate.set(Calendar.SECOND, 0)
                selectedDate.set(Calendar.MILLISECOND, 0)
                reminderTimeChosen = true
                binding.btnReminderTime.text = getString(
                    R.string.reminder_selected_time,
                    String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
                )
            },
            selectedDate.get(Calendar.HOUR_OF_DAY),
            selectedDate.get(Calendar.MINUTE),
            true
        ).show()
    }

    private fun saveCustomReminder() {
        val userId = auth.currentUser?.uid ?: run {
            Toast.makeText(requireContext(), R.string.reminder_login_required, Toast.LENGTH_LONG).show()
            return
        }
        if (!binding.switchReminderEnabled.isChecked) {
            Toast.makeText(requireContext(), R.string.reminder_enable_before_save, Toast.LENGTH_LONG).show()
            return
        }
        val title = binding.etReminderTitle.text?.toString()?.trim().orEmpty()
        val time = reminderDate?.timeInMillis
        if (title.isBlank() || time == null || !reminderTimeChosen) {
            if (title.isBlank()) binding.tilReminderTitle.error = getString(R.string.reminder_title_required)
            Toast.makeText(requireContext(), R.string.reminder_complete_fields, Toast.LENGTH_LONG).show()
            return
        }
        binding.tilReminderTitle.error = null
        if (time <= System.currentTimeMillis()) {
            Toast.makeText(requireContext(), R.string.reminder_time_must_future, Toast.LENGTH_LONG).show()
            return
        }
        withExactAlarmAccess {
            NotificationHelper.scheduleCustomReminder(requireContext(), userId, time, title)
            Toast.makeText(requireContext(), R.string.reminder_saved, Toast.LENGTH_SHORT).show()
        }
    }

    private fun withExactAlarmAccess(action: () -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (requireContext().getSystemService(android.content.Context.ALARM_SERVICE) as AlarmManager).canScheduleExactAlarms()
        ) {
            action()
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.reminder_exact_alarm_title)
            .setMessage(R.string.reminder_exact_alarm_message)
            .setPositiveButton(R.string.reminder_open_settings) { _, _ ->
                val intent = Intent(
                    Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:${requireContext().packageName}")
                )
                pendingAfterExactAlarmSettings = action
                exactAlarmSettingsLauncher.launch(intent)
            }
            .setNegativeButton(R.string.reminder_continue_flexible) { _, _ -> action() }
            .show()
    }

    private fun formatDate(date: Date): String =
        SimpleDateFormat("EEE, d MMM yyyy", Locale("id", "ID")).format(date)

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
