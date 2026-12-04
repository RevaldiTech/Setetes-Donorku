package com.revaldi.donorku.ui.pendonor

import android.content.Intent
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentDaftarBinding
import com.revaldi.donorku.ui.adapter.PendonorAdapter
import com.revaldi.donorku.ui.detail.DetailPendonorActivity
import com.revaldi.donorku.utils.Constants
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.viewmodel.AuthViewModel
import com.revaldi.donorku.viewmodel.PendonorViewModel

class FragmentDaftar : Fragment() {

    private var _binding: FragmentDaftarBinding? = null
    private val binding get() = _binding!!

    private val authViewModel: AuthViewModel by activityViewModels()
    private val pendonorViewModel: PendonorViewModel by activityViewModels()
    private lateinit var adapter: PendonorAdapter
    private lateinit var filterChips: List<Pair<TextView, String>>

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDaftarBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        setupUserHeader()
        setupRecyclerView()
        setupSearch()
        setupFilterChips()
        setupSeedButtons()
        observeData()
    }

    private fun setupUserHeader() {
        val user = authViewModel.getCurrentUser()
        val name = user?.displayName ?: user?.email?.substringBefore("@") ?: "Pengguna"
        binding.tvGreeting.text = getString(R.string.greeting_user, name)
    }

    private fun setupRecyclerView() {
        adapter = PendonorAdapter { pendonor ->
            val intent = Intent(requireContext(), DetailPendonorActivity::class.java)
            intent.putExtra(Constants.EXTRA_PENDONOR_DATA, pendonor)
            startActivity(intent)
        }
        binding.rvPendonor.adapter = adapter
    }

    private fun setupSearch() {
        val initialQuery = pendonorViewModel.searchQuery.value.orEmpty()
        if (binding.etSearch.text?.toString() != initialQuery) {
            binding.etSearch.setText(initialQuery)
        }
        binding.etSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                pendonorViewModel.setSearchQuery(s?.toString() ?: "")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
    }

    private fun setupFilterChips() {
        filterChips = listOf(
            binding.chipSemua to "Semua",
            binding.chipA to "A",
            binding.chipB to "B",
            binding.chipAB to "AB",
            binding.chipO to "O"
        )

        val currentFilter = pendonorViewModel.selectedGolonganDarah.value ?: "Semua"
        updateChipStyles(filterChips, currentFilter)

        filterChips.forEach { (view, golDarah) ->
            view.setOnClickListener {
                pendonorViewModel.setGolonganDarahFilter(golDarah)
                updateChipStyles(filterChips, golDarah)
            }
        }
    }

    private fun setupSeedButtons() {
        binding.btnSeedSampleData.setOnClickListener { confirmSeedSampleData() }
        binding.btnSeedSampleTop.setOnClickListener { confirmSeedSampleData() }
    }

    private fun confirmSeedSampleData() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.pendonor_seed_sample)
            .setMessage(R.string.pendonor_seed_sample_confirm)
            .setNegativeButton(R.string.batal, null)
            .setPositiveButton(R.string.lanjut) { _, _ -> seedSampleData() }
            .show()
    }

    private fun seedSampleData() {
        pendonorViewModel.addSampleDonors().observe(viewLifecycleOwner) { result ->
            when (result) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSeedSampleData.isEnabled = false
                    binding.btnSeedSampleTop.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSeedSampleData.isEnabled = true
                    binding.btnSeedSampleTop.isEnabled = true
                    if (result.data) {
                        binding.etSearch.setText("")
                        pendonorViewModel.setSearchQuery("")
                        pendonorViewModel.setGolonganDarahFilter("Semua")
                        updateChipStyles(filterChips, "Semua")
                        pendonorViewModel.fetchDaftarPendonor(forceRefresh = true)
                        Toast.makeText(requireContext(), R.string.pendonor_seed_sample_success, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(requireContext(), R.string.pendonor_seed_sample_already, Toast.LENGTH_SHORT).show()
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSeedSampleData.isEnabled = true
                    binding.btnSeedSampleTop.isEnabled = true
                    Toast.makeText(
                        requireContext(),
                        getString(R.string.pendonor_seed_sample_error, result.message),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun updateChipStyles(chips: List<Pair<TextView, String>>, selected: String) {
        chips.forEach { (view, golDarah) ->
            if (golDarah.equals(selected, ignoreCase = true)) {
                view.setBackgroundResource(R.drawable.bg_chip_selected)
                view.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
            } else {
                view.setBackgroundResource(R.drawable.bg_chip_unselected)
                view.setTextColor(ContextCompat.getColor(requireContext(), R.color.text_primary))
            }
        }
    }

    private fun observeData() {
        pendonorViewModel.filteredDaftarPendonor.observe(viewLifecycleOwner) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.llEmptyState.visibility = View.GONE
                    binding.btnSeedSampleTop.visibility = View.GONE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val list = resource.data
                    adapter.submitList(list)
                    val query = pendonorViewModel.searchQuery.value
                    val filter = pendonorViewModel.selectedGolonganDarah.value ?: "Semua"
                    val isFiltered = !query.isNullOrEmpty() || !filter.equals("Semua", ignoreCase = true)

                    if (list.isEmpty()) {
                        binding.llEmptyState.visibility = View.VISIBLE
                        binding.btnSeedSampleTop.visibility = View.GONE
                        if (isFiltered) {
                            binding.tvEmptyMessage.text = getString(R.string.pendonor_tidak_ditemukan)
                            binding.btnSeedSampleData.visibility = View.GONE
                        } else {
                            binding.tvEmptyMessage.text = getString(R.string.data_kosong)
                            binding.btnSeedSampleData.visibility = View.VISIBLE
                        }
                    } else {
                        binding.llEmptyState.visibility = View.GONE
                        binding.btnSeedSampleTop.visibility =
                            if (!pendonorViewModel.hasCompleteSampleData()) View.VISIBLE else View.GONE
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(requireContext(), resource.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        pendonorViewModel.fetchDaftarPendonor()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}