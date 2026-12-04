package com.revaldi.donorku.ui.riwayat

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.DefaultItemAnimator
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentRiwayatBinding
import com.revaldi.donorku.ui.adapter.RiwayatAdapter
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.utils.UiMotion
import com.revaldi.donorku.viewmodel.PendonorViewModel

class FragmentRiwayat : Fragment() {

    private var _binding: FragmentRiwayatBinding? = null
    private val binding get() = _binding!!
    private val pendonorViewModel: PendonorViewModel by activityViewModels()
    private val adapter by lazy {
        RiwayatAdapter(::confirmDeleteHistory)
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentRiwayatBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener {
            findNavController().navigate(R.id.navigation_beranda)
        }
        binding.rvRiwayat.layoutManager = LinearLayoutManager(requireContext())
        binding.rvRiwayat.itemAnimator = DefaultItemAnimator().apply {
            addDuration = 0L
            removeDuration = 190L
            moveDuration = 210L
            changeDuration = 0L
        }
        binding.rvRiwayat.adapter = adapter

        pendonorViewModel.filteredDaftarPendonor.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.shimmerLoading.visibility = View.VISIBLE
                    binding.tvEmptyState.visibility = View.GONE
                    binding.ivEmptyState.visibility = View.GONE
                    UiMotion.setPulse(binding.ivEmptyState, false)
                    binding.rvRiwayat.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.shimmerLoading.visibility = View.GONE
                    val records = resource.data
                        .filter { it.tanggalDonorTerakhir > 0L }
                        .sortedByDescending { it.tanggalDonorTerakhir }
                    adapter.submitList(records)
                    val hasRecords = records.isNotEmpty()
                    binding.tvEmptyState.visibility = if (hasRecords) View.GONE else View.VISIBLE
                    binding.ivEmptyState.visibility = if (hasRecords) View.GONE else View.VISIBLE
                    UiMotion.setPulse(binding.ivEmptyState, !hasRecords)
                    binding.rvRiwayat.visibility = if (hasRecords) View.VISIBLE else View.GONE
                }
                is Resource.Error -> {
                    binding.shimmerLoading.visibility = View.GONE
                    binding.rvRiwayat.visibility = View.GONE
                    binding.ivEmptyState.visibility = View.GONE
                    UiMotion.setPulse(binding.ivEmptyState, false)
                    binding.tvEmptyState.visibility = View.VISIBLE
                    binding.tvEmptyState.text = resource.message
                }
            }
        }
    }

    private fun confirmDeleteHistory(pendonor: com.revaldi.donorku.data.model.Pendonor) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.history_delete_title)
            .setMessage(R.string.history_delete_message)
            .setNegativeButton(R.string.batal, null)
            .setPositiveButton(R.string.ya_hapus) { _, _ ->
                pendonorViewModel.hapusRiwayatDonor(pendonor.id)
                    .observe(viewLifecycleOwner) { result ->
                        when (result) {
                            is Resource.Loading -> Unit
                            is Resource.Success -> Snackbar.make(
                                binding.root,
                                R.string.history_deleted,
                                Snackbar.LENGTH_SHORT
                            ).show()
                            is Resource.Error -> Snackbar.make(
                                binding.root,
                                result.message,
                                Snackbar.LENGTH_LONG
                            ).show()
                        }
                    }
            }
            .show()
    }

    override fun onDestroyView() {
        UiMotion.setPulse(binding.ivEmptyState, false)
        binding.rvRiwayat.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
