package com.revaldi.donorku.ui.features

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentFeatureHubBinding

class FeatureHubFragment : Fragment() {

    private var _binding: FragmentFeatureHubBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFeatureHubBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnPendaftaran.setOnClickListener { findNavController().navigate(R.id.navigation_pendaftaran) }
        binding.btnSkrining.setOnClickListener { findNavController().navigate(R.id.navigation_skrining) }
        binding.btnKode.setOnClickListener { findNavController().navigate(R.id.navigation_kode_pendaftaran) }
        binding.btnLokasi.setOnClickListener { findNavController().navigate(R.id.navigation_lokasi) }
        binding.btnEdukasi.setOnClickListener { findNavController().navigate(R.id.navigation_edukasi) }
        binding.btnPengaturanNotifikasi.setOnClickListener { findNavController().navigate(R.id.navigation_pengaturan_notifikasi) }
        binding.btnAdmin.setOnClickListener { findNavController().navigate(R.id.navigation_admin) }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
