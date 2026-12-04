package com.revaldi.donorku.ui.pendonor

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.databinding.FragmentTambahBinding
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.utils.UiMotion
import com.revaldi.donorku.viewmodel.PendonorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class FragmentTambah : Fragment() {

    private var _binding: FragmentTambahBinding? = null
    private val binding get() = _binding!!

    private val pendonorViewModel: PendonorViewModel by activityViewModels()
    private var selectedDateMillis: Long = 0L
    private var selectedPhotoUri: Uri? = null
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let(::saveCameraPhoto)
    }
    private val photoPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && _binding != null) {
            try {
                requireContext().contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // The picker may already have granted a durable read permission.
            }
            showSelectedPhoto(uri)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTambahBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        UiMotion.installPressScale(binding.btnBack)
        UiMotion.installPressScale(binding.btnSimpan)
        binding.llAddPhoto.setOnClickListener { showPhotoSourceOptions() }
        UiMotion.installPressScale(binding.llAddPhoto)
        setupDropdowns()
        setupDatePicker()
        setupListeners()
    }

    private fun showPhotoSourceOptions() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_change_photo)
            .setItems(arrayOf(getString(R.string.profile_camera), getString(R.string.profile_gallery))) { _, which ->
                if (which == 0) cameraLauncher.launch(null)
                else photoPicker.launch(arrayOf("image/*"))
            }
            .show()
    }

    private fun saveCameraPhoto(bitmap: Bitmap) {
        runCatching {
            val directory = File(requireContext().filesDir, "donor_photos")
            check(directory.exists() || directory.mkdirs()) { "Folder foto tidak dapat dibuat." }
            val file = File(directory, "donor_${UUID.randomUUID()}.jpg")
            FileOutputStream(file).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) {
                    "Foto tidak dapat disimpan."
                }
            }
            Uri.fromFile(file)
        }.onSuccess(::showSelectedPhoto)
            .onFailure {
                Toast.makeText(requireContext(), R.string.profile_photo_save_failed, Toast.LENGTH_LONG).show()
            }
    }

    private fun showSelectedPhoto(uri: Uri) {
        selectedPhotoUri = uri
        binding.ivAddPhoto.setImageURI(uri)
        binding.ivAddPhoto.setPadding(0, 0, 0, 0)
        binding.ivAddPhoto.imageTintList = null
        UiMotion.animatePhoto(binding.ivAddPhoto)
    }

    private fun setupDropdowns() {
        val listGolDarah = arrayOf("A", "B", "AB", "O")
        val adapterGolDarah = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, listGolDarah)
        binding.actvGolDarah.setAdapter(adapterGolDarah)

        val listRhesus = arrayOf("Positif (+)", "Negatif (-)")
        val adapterRhesus = ArrayAdapter(requireContext(), android.R.layout.simple_dropdown_item_1line, listRhesus)
        binding.actvRhesus.setAdapter(adapterRhesus)
    }

    private fun setupDatePicker() {
        val calendar = Calendar.getInstance()

        binding.etTanggal.setOnClickListener {
            val datePicker = DatePickerDialog(
                requireContext(),
                { _, year, month, dayOfMonth ->
                    calendar.set(year, month, dayOfMonth)
                    selectedDateMillis = calendar.timeInMillis
                    val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                    binding.etTanggal.setText(sdf.format(Date(selectedDateMillis)))
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
            )
            datePicker.datePicker.maxDate = System.currentTimeMillis()
            datePicker.show()
        }
    }

    private fun setupListeners() {
        binding.btnSimpan.setOnClickListener {
            savePendonor()
        }
    }

    private fun savePendonor() {
        val nama = binding.etNama.text.toString().trim()
        val golDarah = binding.actvGolDarah.text.toString().trim()
        val rhesusRaw = binding.actvRhesus.text.toString().trim()
        val rhesus = if (rhesusRaw.contains("Positif") || rhesusRaw == "+") "+" else if (rhesusRaw.contains("Negatif") || rhesusRaw == "-") "-" else rhesusRaw
        val noHp = binding.etNoHp.text.toString().trim()
        val kecamatan = binding.etKecamatan.text.toString().trim()

        if (!validateInput(nama, golDarah, rhesus, noHp, kecamatan)) return

        val pendonor = Pendonor(
            nama = nama,
            golonganDarah = golDarah,
            rhesus = rhesus,
            noHp = noHp,
            kecamatan = kecamatan,
            tanggalDonorTerakhir = selectedDateMillis,
            fotoUri = selectedPhotoUri?.toString().orEmpty()
        )

        pendonorViewModel.tambahPendonor(pendonor).observe(viewLifecycleOwner) { result ->
            when (result) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    showLoading(false)
                    Toast.makeText(requireContext(), "Data Pendonor Berhasil Disimpan!", Toast.LENGTH_SHORT).show()
                    clearForm()
                }
                is Resource.Error -> {
                    showLoading(false)
                    Toast.makeText(requireContext(), result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun validateInput(
        nama: String,
        golDarah: String,
        rhesus: String,
        noHp: String,
        kecamatan: String
    ): Boolean {
        var isValid = true

        if (nama.isEmpty()) {
            binding.tilNama.error = getString(R.string.err_nama_kosong)
            UiMotion.shake(binding.tilNama)
            isValid = false
        } else {
            binding.tilNama.error = null
        }

        if (golDarah.isEmpty()) {
            binding.tilGolDarah.error = getString(R.string.err_gol_darah_kosong)
            UiMotion.shake(binding.tilGolDarah)
            isValid = false
        } else {
            binding.tilGolDarah.error = null
        }

        if (rhesus.isEmpty()) {
            binding.tilRhesus.error = getString(R.string.err_rhesus_kosong)
            UiMotion.shake(binding.tilRhesus)
            isValid = false
        } else {
            binding.tilRhesus.error = null
        }

        if (noHp.isEmpty()) {
            binding.tilNoHp.error = getString(R.string.err_no_hp_invalid)
            UiMotion.shake(binding.tilNoHp)
            isValid = false
        } else {
            binding.tilNoHp.error = null
        }

        if (kecamatan.isEmpty()) {
            binding.tilKecamatan.error = getString(R.string.err_kecamatan_kosong)
            UiMotion.shake(binding.tilKecamatan)
            isValid = false
        } else {
            binding.tilKecamatan.error = null
        }

        if (selectedDateMillis == 0L) {
            binding.tilTanggal.error = getString(R.string.err_tanggal_kosong)
            UiMotion.shake(binding.tilTanggal)
            isValid = false
        } else {
            binding.tilTanggal.error = null
        }

        return isValid
    }

    private fun clearForm() {
        binding.etNama.text?.clear()
        binding.actvGolDarah.text?.clear()
        binding.actvRhesus.text?.clear()
        binding.etNoHp.text?.clear()
        binding.etKecamatan.text?.clear()
        binding.etTanggal.text?.clear()
        selectedPhotoUri = null
        binding.ivAddPhoto.setImageResource(R.drawable.ic_camera)
        val iconPadding = (26 * resources.displayMetrics.density).toInt()
        binding.ivAddPhoto.setPadding(iconPadding, iconPadding, iconPadding, iconPadding)
        selectedDateMillis = 0L
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnSimpan.isEnabled = !isLoading
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}