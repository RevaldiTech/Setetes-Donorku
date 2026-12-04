package com.revaldi.donorku.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentBerandaBinding
import com.revaldi.donorku.viewmodel.AuthViewModel

class FragmentBeranda : Fragment() {

    private var _binding: FragmentBerandaBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentBerandaBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val user = authViewModel.getCurrentUser()
        val name = user?.displayName ?: user?.email?.substringBefore("@") ?: "Pendonor"
        binding.tvGreeting.text = getString(R.string.greeting_user, name)
        binding.tvSubtitle.text = getString(R.string.dashboard_subtitle)

        binding.btnNotifications.setOnClickListener {
            findNavController().navigate(R.id.navigation_notifikasi)
        }
        binding.btnSetReminder.setOnClickListener {
            findNavController().navigate(R.id.navigation_profil)
        }
        binding.btnActionJadwal.setOnClickListener {
            findNavController().navigate(R.id.navigation_jadwal)
        }
        binding.btnActionStok.setOnClickListener {
            findNavController().navigate(R.id.navigation_stok)
        }
        binding.btnActionRiwayat.setOnClickListener {
            findNavController().navigate(R.id.navigation_riwayat)
        }
        binding.btnActionKartu.setOnClickListener {
            findNavController().navigate(R.id.navigation_kartu_digital)
        }
        binding.btnActionPendonor.setOnClickListener {
            findNavController().navigate(R.id.navigation_layanan)
        }
        binding.btnKelolaPendonor.setOnClickListener {
            findNavController().navigate(R.id.navigation_daftar)
        }
        binding.btnTambahPendonor.setOnClickListener {
            findNavController().navigate(R.id.navigation_tambah)
        }
    }


    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
