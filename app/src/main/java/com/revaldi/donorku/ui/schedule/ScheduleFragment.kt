package com.revaldi.donorku.ui.schedule

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.JadwalDonor
import com.revaldi.donorku.databinding.DialogJadwalFormBinding
import com.revaldi.donorku.databinding.FragmentJadwalBinding
import com.revaldi.donorku.ui.adapter.JadwalDonorAdapter
import com.revaldi.donorku.utils.UiMotion
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ScheduleFragment : Fragment() {
    private var _binding: FragmentJadwalBinding? = null
    private val binding get() = _binding!!
    private val firestore by lazy { FirebaseFirestore.getInstance() }
    private val auth by lazy { FirebaseAuth.getInstance() }
    private lateinit var adapter: JadwalDonorAdapter
    private var schedules: List<JadwalDonor> = emptyList()
    private var showingHistory = false

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentJadwalBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        adapter = JadwalDonorAdapter(
            onEdit = ::editSchedule,
            onRegister = { findNavController().navigate(R.id.navigation_pendaftaran) },
            onDelete = ::deleteSchedule
        )
        binding.rvSchedules.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSchedules.itemAnimator = DefaultItemAnimator().apply {
            addDuration = 0L
            removeDuration = 190L
            moveDuration = 210L
            changeDuration = 0L
        }
        binding.rvSchedules.adapter = adapter
        UiMotion.installPressScale(binding.btnAddSchedule)
        binding.tabsSchedule.addOnTabSelectedListener(object : com.google.android.material.tabs.TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: com.google.android.material.tabs.TabLayout.Tab) {
                showingHistory = tab.position == 1
                render()
            }
            override fun onTabUnselected(tab: com.google.android.material.tabs.TabLayout.Tab) = Unit
            override fun onTabReselected(tab: com.google.android.material.tabs.TabLayout.Tab) = Unit
        })
        binding.btnAddSchedule.setOnClickListener {
            if (auth.currentUser == null) {
                Toast.makeText(requireContext(), R.string.schedule_login_required, Toast.LENGTH_LONG).show()
            } else showForm(null)
        }
        loadSchedules()
    }

    private fun loadSchedules() {
        binding.shimmerLoading.visibility = View.VISIBLE
        binding.rvSchedules.visibility = View.GONE
        binding.tvEmpty.visibility = View.GONE
        binding.ivEmptyState.visibility = View.GONE
        UiMotion.setPulse(binding.ivEmptyState, false)
        firestore.collection("jadwal_donor").whereEqualTo("verified", true).get()
            .addOnSuccessListener { publicResult ->
                if (_binding == null) return@addOnSuccessListener
                val publicSchedules = publicResult.documents.mapNotNull { JadwalDonor.from(it) }
                val uid = auth.currentUser?.uid
                if (uid == null) {
                    schedules = publicSchedules.sortedBy { it.mulai }
                    finishLoading()
                    return@addOnSuccessListener
                }
                firestore.collection("jadwal_pribadi").whereEqualTo("userId", uid).get()
                    .addOnSuccessListener { privateResult ->
                        if (_binding == null) return@addOnSuccessListener
                        val personalSchedules = privateResult.documents.mapNotNull { JadwalDonor.from(it, personal = true) }
                        schedules = (publicSchedules + personalSchedules).sortedBy { it.mulai }
                        finishLoading()
                    }
                    .addOnFailureListener { showLoadError(it) }
            }
            .addOnFailureListener { showLoadError(it) }
    }

    private fun finishLoading() {
        if (_binding == null) return
        binding.shimmerLoading.visibility = View.GONE
        render()
    }

    private fun showLoadError(error: Exception) {
        if (_binding == null) return
        binding.shimmerLoading.visibility = View.GONE
        binding.rvSchedules.visibility = View.GONE
        binding.tvEmpty.visibility = View.VISIBLE
        binding.ivEmptyState.visibility = View.GONE
        UiMotion.setPulse(binding.ivEmptyState, false)
        binding.tvEmpty.setText(R.string.schedule_load_error)
        Toast.makeText(requireContext(), error.localizedMessage ?: getString(R.string.schedule_load_error), Toast.LENGTH_LONG).show()
    }

    private fun render() {
        if (_binding == null) return
        val now = Date()
        val visible = schedules.filter { if (showingHistory) it.mulai.before(now) else !it.mulai.before(now) }
        adapter.submitList(visible.toList())
        binding.rvSchedules.visibility = if (visible.isEmpty()) View.GONE else View.VISIBLE
        binding.tvEmpty.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
        binding.ivEmptyState.visibility = if (visible.isEmpty()) View.VISIBLE else View.GONE
        UiMotion.setPulse(binding.ivEmptyState, visible.isEmpty())
        if (visible.isEmpty()) binding.tvEmpty.setText(if (showingHistory) R.string.schedule_history_empty else R.string.feature_schedule_empty)
    }

    private fun editSchedule(item: JadwalDonor) {
        if (!item.personal) {
            Toast.makeText(requireContext(), R.string.schedule_public_edit_blocked, Toast.LENGTH_LONG).show()
            return
        }
        if (auth.currentUser == null) {
            Toast.makeText(requireContext(), R.string.schedule_login_required, Toast.LENGTH_LONG).show()
            return
        }
        showForm(item)
    }

    private fun deleteSchedule(item: JadwalDonor) {
        if (!item.personal) {
            Toast.makeText(requireContext(), R.string.schedule_public_edit_blocked, Toast.LENGTH_LONG).show()
            return
        }
        val ownerUid = auth.currentUser?.uid
        if (ownerUid.isNullOrBlank()) {
            Toast.makeText(requireContext(), R.string.schedule_login_required, Toast.LENGTH_LONG).show()
            return
        }

        val jadwalToDelete = item
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.schedule_delete)
            .setMessage(R.string.schedule_delete_confirm)
            .setNegativeButton(R.string.batal, null)
            .setPositiveButton(R.string.hapus) { _, _ ->
                val documentId = jadwalToDelete.id.trim()
                if (documentId.isBlank()) {
                    Log.e("HAPUS_JADWAL", "ID jadwal kosong; penghapusan dibatalkan.")
                    Toast.makeText(requireContext(), R.string.schedule_delete_failed, Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                if (auth.currentUser?.uid != ownerUid) {
                    Log.w("HAPUS_JADWAL", "Sesi akun berubah sebelum penghapusan. ID: $documentId")
                    Toast.makeText(requireContext(), R.string.schedule_login_required, Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }

                Log.d("HAPUS_JADWAL", "Menghapus ID: $documentId")
                val ref = firestore.collection("jadwal_pribadi").document(documentId)
                // Firestore Rules must enforce that ownerUid is the document owner.
                ref.delete()
                    .addOnSuccessListener {
                        Log.d("HAPUS_JADWAL", "Berhasil menghapus ID: $documentId")
                        if (_binding != null) {
                            schedules = schedules.filterNot {
                                it.personal && it.id == documentId
                            }
                            render()
                            Toast.makeText(requireContext(), R.string.schedule_deleted, Toast.LENGTH_SHORT).show()
                            loadSchedules()
                        }
                    }
                    .addOnFailureListener { error ->
                        Log.e("HAPUS_JADWAL", "Gagal menghapus ID: $documentId", error)
                        if (_binding != null) {
                            val message = if (
                                error is com.google.firebase.firestore.FirebaseFirestoreException &&
                                error.code == com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                            ) getString(R.string.schedule_delete_permission_denied)
                            else error.localizedMessage ?: getString(R.string.schedule_delete_failed)
                            Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show()
                        }
                    }
            }
            .show()
    }

    private fun showForm(item: JadwalDonor?) {
        val form = DialogJadwalFormBinding.inflate(layoutInflater)
        form.etName.setText(item?.nama.orEmpty())
        form.etOrganizer.setText(item?.penyelenggara.orEmpty())
        form.etLocation.setText(item?.lokasi.orEmpty())
        form.etAddress.setText(item?.alamat.orEmpty())
        form.etSource.setText(item?.sumber.orEmpty())
        val calendar = Calendar.getInstance().apply { time = item?.mulai ?: Date() }
        form.etDate.setText(item?.let { formatDate(calendar) }.orEmpty())
        form.etStartTime.setText(item?.let { String.format(Locale.getDefault(), "%02d:%02d", calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE)) }.orEmpty())
        form.etEndTime.setText(item?.let {
            val end = Calendar.getInstance().apply { time = it.selesai }
            String.format(Locale.getDefault(), "%02d:%02d", end.get(Calendar.HOUR_OF_DAY), end.get(Calendar.MINUTE))
        }.orEmpty())
        form.etDate.setOnClickListener {
            DatePickerDialog(requireContext(), { _, year, month, day ->
                calendar.set(year, month, day)
                form.etDate.setText(formatDate(calendar))
            }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
        }
        setTimePicker(form.etStartTime, calendar)
        setTimePicker(form.etEndTime, calendar)

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(if (item == null) R.string.schedule_add else R.string.schedule_edit)
            .setView(form.root)
            .setNegativeButton(R.string.batal, null)
            .setPositiveButton(R.string.simpan, null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val title = form.etName.text?.toString()?.trim().orEmpty()
                val organizer = form.etOrganizer.text?.toString()?.trim().orEmpty()
                val location = form.etLocation.text?.toString()?.trim().orEmpty()
                val address = form.etAddress.text?.toString()?.trim().orEmpty()
                val source = form.etSource.text?.toString()?.trim().orEmpty()
                val dateParts = form.etDate.text?.toString()?.split("-")
                val startParts = form.etStartTime.text?.toString()?.split(":")
                val endParts = form.etEndTime.text?.toString()?.split(":")
                if (listOf(title, organizer, location, address, source).any(String::isBlank) ||
                    dateParts?.size != 3 || startParts?.size != 2 || endParts?.size != 2
                ) {
                    Toast.makeText(requireContext(), R.string.schedule_form_required, Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                try {
                    val eventDate = Calendar.getInstance().apply {
                        set(dateParts[2].toInt(), dateParts[1].toInt() - 1, dateParts[0].toInt(), startParts[0].toInt(), startParts[1].toInt(), 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    val endDate = eventDate.clone() as Calendar
                    endDate.set(Calendar.HOUR_OF_DAY, endParts[0].toInt())
                    endDate.set(Calendar.MINUTE, endParts[1].toInt())
                    if (!eventDate.time.after(Date()) || !endDate.time.after(eventDate.time)) {
                        Toast.makeText(requireContext(), R.string.schedule_time_invalid, Toast.LENGTH_SHORT).show()
                        return@setOnClickListener
                    }
                    saveSchedule(item, title, organizer, location, address, source, eventDate.time, endDate.time, dialog)
                } catch (_: Exception) {
                    Toast.makeText(requireContext(), R.string.schedule_form_required, Toast.LENGTH_SHORT).show()
                }
            }
        }
        dialog.show()
    }

    private fun formatDate(calendar: Calendar): String =
        String.format(Locale.getDefault(), "%02d-%02d-%04d", calendar.get(Calendar.DAY_OF_MONTH), calendar.get(Calendar.MONTH) + 1, calendar.get(Calendar.YEAR))

    private fun setTimePicker(field: com.google.android.material.textfield.TextInputEditText, calendar: Calendar) {
        field.setOnClickListener {
            TimePickerDialog(requireContext(), { _, hour, minute ->
                field.setText(String.format(Locale.getDefault(), "%02d:%02d", hour, minute))
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), true).show()
        }
    }

    private fun saveSchedule(
        item: JadwalDonor?, title: String, organizer: String, location: String,
        address: String, source: String, start: Date, end: Date, dialog: AlertDialog
    ) {
        val userId = auth.currentUser?.uid
        if (userId.isNullOrBlank()) {
            Toast.makeText(requireContext(), R.string.schedule_login_required, Toast.LENGTH_LONG).show()
            return
        }
        if (item != null && !item.personal) {
            Toast.makeText(requireContext(), R.string.schedule_public_edit_blocked, Toast.LENGTH_LONG).show()
            return
        }
        val collection = firestore.collection("jadwal_pribadi")
        val ref = item?.let { collection.document(it.id) } ?: collection.document()
        val payload = hashMapOf<String, Any>(
            "title" to title,
            "organizer" to organizer,
            "locationName" to location,
            "locationAddress" to address,
            "source" to source,
            "startAt" to Timestamp(start),
            "endAt" to Timestamp(end),
            "userId" to userId,
            "updatedAt" to Timestamp.now()
        )
        if (item == null) payload["createdAt"] = Timestamp.now()
        val writeTask = if (item == null) {
            ref.set(payload)
        } else {
            firestore.runTransaction { transaction ->
                val current = transaction.get(ref)
                if (!current.exists() || current.getString("userId") != userId) {
                    throw SecurityException("Jadwal ini bukan milik akun yang sedang login.")
                }
                transaction.set(ref, payload)
            }
        }
        writeTask
            .addOnSuccessListener {
                if (_binding != null) {
                    dialog.dismiss()
                    Toast.makeText(requireContext(), R.string.schedule_saved, Toast.LENGTH_SHORT).show()
                    loadSchedules()
                }
            }
            .addOnFailureListener { error ->
                if (_binding != null) Toast.makeText(requireContext(), error.localizedMessage ?: getString(R.string.schedule_save_failed), Toast.LENGTH_LONG).show()
            }
    }

    override fun onDestroyView() {
        _binding?.let { UiMotion.setPulse(it.ivEmptyState, false) }
        _binding = null
        super.onDestroyView()
    }
}
