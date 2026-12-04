package com.revaldi.donorku.ui.features

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.revaldi.donorku.data.model.VerifiedUddLocation
import com.revaldi.donorku.databinding.FragmentLokasiBinding
import com.revaldi.donorku.ui.adapter.UddLocationAdapter
import com.revaldi.donorku.viewmodel.UddLocationViewModel

class NearbyLocationsFragment : Fragment() {

    private var _binding: FragmentLokasiBinding? = null
    private val binding get() = _binding!!
    private val viewModel: UddLocationViewModel by viewModels()
    private lateinit var adapter: UddLocationAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLokasiBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        setupRecyclerView()
        observeViewModel()
    }

    private fun setupRecyclerView() {
        adapter = UddLocationAdapter { location ->
            openMapsDirections(location)
        }
        binding.rvUddLocations.layoutManager = LinearLayoutManager(requireContext())
        binding.rvUddLocations.adapter = adapter
    }

    private fun observeViewModel() {
        viewModel.uddLocations.observe(viewLifecycleOwner) { locations ->
            if (locations.isNullOrEmpty()) {
                binding.rvUddLocations.visibility = View.GONE
                binding.tvEmpty.visibility = View.VISIBLE
            } else {
                binding.rvUddLocations.visibility = View.VISIBLE
                binding.tvEmpty.visibility = View.GONE
                adapter.submitList(locations)
            }
        }
    }

    private fun openMapsDirections(location: VerifiedUddLocation) {
        val geoUri = Uri.parse("geo:${location.latitude},${location.longitude}?q=${Uri.encode(location.name)}")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri)
        mapIntent.setPackage("com.google.android.apps.maps")

        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=${location.latitude},${location.longitude}")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri)

        try {
            startActivity(mapIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Aplikasi peta tidak ditemukan.", Toast.LENGTH_SHORT).show()
            }
        } catch (_: Exception) {
            try {
                startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(requireContext(), "Aplikasi peta tidak ditemukan.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
