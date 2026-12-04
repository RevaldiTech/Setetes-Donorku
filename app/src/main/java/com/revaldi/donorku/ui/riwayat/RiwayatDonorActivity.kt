package com.revaldi.donorku.ui.riwayat

import android.os.Bundle
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.revaldi.donorku.databinding.ActivityRiwayatDonorBinding
import com.revaldi.donorku.ui.adapter.RiwayatAdapter
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.viewmodel.PendonorViewModel

class RiwayatDonorActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRiwayatDonorBinding
    private val pendonorViewModel: PendonorViewModel by viewModels()
    private lateinit var adapter: RiwayatAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRiwayatDonorBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
        observeData()
    }

    private fun setupRecyclerView() {
        adapter = RiwayatAdapter()
        binding.rvRiwayat.adapter = adapter
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }
    }

    private fun observeData() {
        // Gunakan filteredDaftarPendonor yang sudah ada,
        // tampilkan hanya yang punya tanggal donor (pernah donor)
        pendonorViewModel.filteredDaftarPendonor.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.llEmptyState.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    // Filter hanya yang pernah donor (tanggal > 0) dan urutkan terbaru
                    val riwayat = resource.data
                        .filter { it.tanggalDonorTerakhir > 0L }
                        .sortedByDescending { it.tanggalDonorTerakhir }

                    adapter.submitList(riwayat)
                    if (riwayat.isEmpty()) {
                        binding.llEmptyState.visibility = View.VISIBLE
                        binding.rvRiwayat.visibility = View.GONE
                    } else {
                        binding.llEmptyState.visibility = View.GONE
                        binding.rvRiwayat.visibility = View.VISIBLE
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.llEmptyState.visibility = View.VISIBLE
                    binding.rvRiwayat.visibility = View.GONE
                }
            }
        }
    }
}
