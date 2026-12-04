package com.revaldi.donorku.ui.pendonor

import android.app.DatePickerDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.databinding.ActivityEditPendonorBinding
import com.revaldi.donorku.utils.Constants
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.viewmodel.PendonorViewModel
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class EditPendonorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditPendonorBinding
    private val pendonorViewModel: PendonorViewModel by viewModels()

    private var currentPendonor: Pendonor? = null
    private var selectedDateMillis: Long = 0L
    private var selectedPhotoUri: Uri? = null

    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let(::saveCameraPhoto)
    }
    private val photoPicker = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(::copyGalleryPhotoToAppStorage)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditPendonorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        extractIntentData()
        setupDropdowns()
        populateData()
        setupDatePicker()
        setupListeners()
    }

    private fun extractIntentData() {
        currentPendonor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Constants.EXTRA_PENDONOR_DATA, Pendonor::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Constants.EXTRA_PENDONOR_DATA)
        }

        if (currentPendonor == null) {
            Toast.makeText(this, "Data pendonor tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun setupDropdowns() {
        val listGolDarah = arrayOf("A", "B", "AB", "O")
        val adapterGolDarah = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listGolDarah)
        binding.actvGolDarah.setAdapter(adapterGolDarah)

        val listRhesus = arrayOf("Positif (+)", "Negatif (-)")
        val adapterRhesus = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, listRhesus)
        binding.actvRhesus.setAdapter(adapterRhesus)
    }

    private fun populateData() {
        val pendonor = currentPendonor ?: return

        binding.etNama.setText(pendonor.nama)
        binding.actvGolDarah.setText(pendonor.golonganDarah, false)

        val rhesusDisplay = if (pendonor.rhesus == "+" || pendonor.rhesus.contains("Positif")) "Positif (+)" else if (pendonor.rhesus == "-" || pendonor.rhesus.contains("Negatif")) "Negatif (-)" else pendonor.rhesus
        binding.actvRhesus.setText(rhesusDisplay, false)

        binding.etNoHp.setText(pendonor.noHp)
        binding.etKecamatan.setText(pendonor.kecamatan)

        selectedDateMillis = pendonor.tanggalDonorTerakhir
        if (selectedDateMillis > 0L) {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
            binding.etTanggal.setText(sdf.format(Date(selectedDateMillis)))
        }
        if (pendonor.fotoUri.isNotBlank()) {
            runCatching { Uri.parse(pendonor.fotoUri) }
                .onSuccess { uri ->
                    runCatching { binding.ivEditPhoto.setImageURI(uri) }
                        .onSuccess {
                            binding.ivEditPhoto.setPadding(0, 0, 0, 0)
                            selectedPhotoUri = uri
                        }
                }
        }
    }

    private fun setupDatePicker() {
        val calendar = Calendar.getInstance()
        if (selectedDateMillis > 0L) {
            calendar.timeInMillis = selectedDateMillis
        }

        binding.etTanggal.setOnClickListener {
            val datePicker = DatePickerDialog(
                this,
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
        binding.btnBack.setOnClickListener {
            finish()
        }
        binding.llAddPhoto.setOnClickListener { showPhotoSourceOptions() }

        binding.btnUpdate.setOnClickListener {
            updatePendonor()
        }
    }

    private fun showPhotoSourceOptions() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.profile_change_photo)
            .setItems(arrayOf(getString(R.string.profile_camera), getString(R.string.profile_gallery))) { _, which ->
                if (which == 0) cameraLauncher.launch(null) else photoPicker.launch(arrayOf("image/*"))
            }
            .show()
    }

    private fun saveCameraPhoto(bitmap: Bitmap) {
        runCatching {
            val directory = File(filesDir, "donor_photos")
            check(directory.exists() || directory.mkdirs()) { "Folder foto tidak dapat dibuat." }
            val id = currentPendonor?.id ?: UUID.randomUUID().toString()
            val file = File(directory, "donor_$id.jpg")
            FileOutputStream(file).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output)) { "Foto tidak dapat disimpan." }
            }
            Uri.fromFile(file)
        }.onSuccess(::showSelectedPhoto)
            .onFailure { Toast.makeText(this, R.string.profile_photo_save_failed, Toast.LENGTH_LONG).show() }
    }

    private fun copyGalleryPhotoToAppStorage(source: Uri) {
        lifecycleScope.launch {
            val copiedUri = withContext(Dispatchers.IO) {
                runCatching {
                    val id = currentPendonor?.id ?: UUID.randomUUID().toString()
                    val directory = File(filesDir, "donor_photos")
                    check(directory.exists() || directory.mkdirs()) { "Folder foto tidak dapat dibuat." }
                    val file = File(directory, "donor_$id.jpg")
                    contentResolver.openInputStream(source)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    } ?: error("Foto tidak dapat dibaca.")
                    Uri.fromFile(file)
                }
            }
            copiedUri.onSuccess(::showSelectedPhoto)
                .onFailure { Toast.makeText(this@EditPendonorActivity, R.string.profile_photo_save_failed, Toast.LENGTH_LONG).show() }
        }
    }

    private fun showSelectedPhoto(uri: Uri) {
        selectedPhotoUri = uri
        binding.ivEditPhoto.setImageURI(uri)
        binding.ivEditPhoto.setPadding(0, 0, 0, 0)
    }

    private fun updatePendonor() {
        val oldPendonor = currentPendonor ?: return

        val nama = binding.etNama.text.toString().trim()
        val golDarah = binding.actvGolDarah.text.toString().trim()
        val rhesusRaw = binding.actvRhesus.text.toString().trim()
        val rhesus = if (rhesusRaw.contains("Positif") || rhesusRaw == "+") "+" else if (rhesusRaw.contains("Negatif") || rhesusRaw == "-") "-" else rhesusRaw
        val noHp = binding.etNoHp.text.toString().trim()
        val kecamatan = binding.etKecamatan.text.toString().trim()

        if (!validateInput(nama, golDarah, rhesus, noHp, kecamatan)) return

        val updatedPendonor = oldPendonor.copy(
            nama = nama,
            golonganDarah = golDarah,
            rhesus = rhesus,
            noHp = noHp,
            kecamatan = kecamatan,
            tanggalDonorTerakhir = selectedDateMillis,
            fotoUri = selectedPhotoUri?.toString() ?: oldPendonor.fotoUri
        )

        pendonorViewModel.updatePendonor(updatedPendonor).observe(this) { result ->
            when (result) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    showLoading(false)
                    Toast.makeText(this, "Data Pendonor Berhasil Diperbarui!", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK, Intent().putExtra(Constants.EXTRA_PENDONOR_DATA, updatedPendonor))
                    finish()
                }
                is Resource.Error -> {
                    showLoading(false)
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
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
            isValid = false
        } else {
            binding.tilNama.error = null
        }

        if (golDarah.isEmpty()) {
            binding.tilGolDarah.error = getString(R.string.err_gol_darah_kosong)
            isValid = false
        } else {
            binding.tilGolDarah.error = null
        }

        if (rhesus.isEmpty()) {
            binding.tilRhesus.error = getString(R.string.err_rhesus_kosong)
            isValid = false
        } else {
            binding.tilRhesus.error = null
        }

        if (noHp.isEmpty()) {
            binding.tilNoHp.error = getString(R.string.err_no_hp_invalid)
            isValid = false
        } else {
            binding.tilNoHp.error = null
        }

        if (kecamatan.isEmpty()) {
            binding.tilKecamatan.error = getString(R.string.err_kecamatan_kosong)
            isValid = false
        } else {
            binding.tilKecamatan.error = null
        }

        if (selectedDateMillis == 0L) {
            binding.tilTanggal.error = getString(R.string.err_tanggal_kosong)
            isValid = false
        } else {
            binding.tilTanggal.error = null
        }

        return isValid
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnUpdate.isEnabled = !isLoading
    }
}