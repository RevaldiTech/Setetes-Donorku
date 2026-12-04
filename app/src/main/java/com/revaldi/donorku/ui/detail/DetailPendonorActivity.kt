package com.revaldi.donorku.ui.detail

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.revaldi.donorku.R
import com.revaldi.donorku.data.model.Pendonor
import com.revaldi.donorku.databinding.ActivityDetailPendonorBinding
import com.revaldi.donorku.ui.pendonor.EditPendonorActivity
import com.revaldi.donorku.utils.Constants
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.viewmodel.PendonorViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DetailPendonorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDetailPendonorBinding
    private val pendonorViewModel: PendonorViewModel by viewModels()

    private var currentPendonor: Pendonor? = null

    private val editPendonorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val updated = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(Constants.EXTRA_PENDONOR_DATA, Pendonor::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(Constants.EXTRA_PENDONOR_DATA)
            }
            updated?.let {
                currentPendonor = it
                populateUI(it)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDetailPendonorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        extractIntentData()
        setupListeners()
    }

    private fun extractIntentData() {
        currentPendonor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Constants.EXTRA_PENDONOR_DATA, Pendonor::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(Constants.EXTRA_PENDONOR_DATA)
        }

        if (currentPendonor != null) {
            populateUI(currentPendonor!!)
        } else {
            Toast.makeText(this, "Data pendonor tidak ditemukan", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun populateUI(item: Pendonor) {
        binding.tvNama.text = item.nama

        val rhesusFormatted = if (item.rhesus == "Positif" || item.rhesus == "+") "+" else if (item.rhesus == "Negatif" || item.rhesus == "-") "-" else item.rhesus
        binding.tvGolDarah.text = "${item.golonganDarah}$rhesusFormatted"
        binding.tvRhesus.text = rhesusFormatted
        binding.tvNoHp.text = item.noHp

        val kecamatanFormatted = if (item.kecamatan.startsWith("Kec", ignoreCase = true)) item.kecamatan else "Kec. ${item.kecamatan}"
        binding.tvKecamatan.text = kecamatanFormatted

        val dateStr = if (item.tanggalDonorTerakhir > 0L) {
            val sdf = SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
            sdf.format(Date(item.tanggalDonorTerakhir))
        } else {
            "-"
        }
        binding.tvTanggalTerakhir.text = dateStr

        // Status Siap Donor check
        val isSiap = pendonorViewModel.isSiapDonor(item.tanggalDonorTerakhir)
        if (isSiap) {
            binding.tvStatusDonor.text = getString(R.string.status_siap_donor)
            binding.tvStatusDonor.setBackgroundResource(R.drawable.bg_status_ready)
            binding.tvStatusDonor.setTextColor(ContextCompat.getColor(this, R.color.success_green))
        } else {
            binding.tvStatusDonor.text = getString(R.string.status_belum_siap)
            binding.tvStatusDonor.setBackgroundResource(R.drawable.bg_status_not_ready)
            binding.tvStatusDonor.setTextColor(ContextCompat.getColor(this, R.color.primary_red))
        }
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnOptions.setOnClickListener { view ->
            showPopupMenu(view)
        }

        binding.btnTelepon.setOnClickListener {
            dialPhone()
        }

        binding.btnWhatsApp.setOnClickListener {
            openWhatsApp()
        }
    }

    private fun showPopupMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, getString(R.string.edit))
        popup.menu.add(0, 2, 1, getString(R.string.hapus))

        popup.setOnMenuItemClickListener { menuItem ->
            when (menuItem.itemId) {
                1 -> {
                    navigateToEdit()
                    true
                }
                2 -> {
                    showDeleteConfirmationDialog()
                    true
                }
                else -> false
            }
        }
        popup.show()
    }

    private fun dialPhone() {
        val noHp = currentPendonor?.noHp ?: return
        if (noHp.isEmpty()) return

        val intent = Intent(Intent.ACTION_DIAL).apply {
            data = Uri.parse("tel:$noHp")
        }
        startActivity(intent)
    }

    private fun openWhatsApp() {
        val rawNoHp = currentPendonor?.noHp ?: return
        if (rawNoHp.isEmpty()) return

        // Format phone number to international format (replace 08xx with 628xx)
        var formattedNumber = rawNoHp.replace("[^0-9]".toRegex(), "")
        if (formattedNumber.startsWith("0")) {
            formattedNumber = "62" + formattedNumber.substring(1)
        }

        val url = "https://api.whatsapp.com/send?phone=$formattedNumber"
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(url)
            }
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Aplikasi WhatsApp tidak ditemukan di perangkat ini.", Toast.LENGTH_LONG).show()
        }
    }

    private fun navigateToEdit() {
        val item = currentPendonor ?: return
        val intent = Intent(this, EditPendonorActivity::class.java).apply {
            putExtra(Constants.EXTRA_PENDONOR_DATA, item)
        }
        editPendonorLauncher.launch(intent)
    }

    private fun showDeleteConfirmationDialog() {
        val item = currentPendonor ?: return

        MaterialAlertDialogBuilder(this)
            .setTitle(getString(R.string.title_dialog_hapus))
            .setMessage(getString(R.string.msg_dialog_hapus))
            .setNegativeButton(getString(R.string.batal)) { dialog, _ ->
                dialog.dismiss()
            }
            .setPositiveButton(getString(R.string.ya_hapus)) { dialog, _ ->
                dialog.dismiss()
                performDelete(item.id)
            }
            .show()
    }

    private fun performDelete(pendonorId: String) {
        pendonorViewModel.hapusPendonor(pendonorId).observe(this) { result ->
            when (result) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    showLoading(false)
                    Toast.makeText(this, "Data pendonor berhasil dihapus", Toast.LENGTH_SHORT).show()
                    finish()
                }
                is Resource.Error -> {
                    showLoading(false)
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
    }
}