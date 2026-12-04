package com.revaldi.donorku.ui.features

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentFeatureInfoBinding

class FeatureInfoFragment : Fragment() {

    private var _binding: FragmentFeatureInfoBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentFeatureInfoBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        when (findNavController().currentDestination?.id) {
            R.id.navigation_stok -> {
                binding.tvTitle.setText(R.string.feature_stock_title)
                binding.tvMessage.setText(R.string.feature_stock_empty)
            }
            R.id.navigation_pendaftaran -> {
                binding.tvTitle.setText(R.string.feature_registration_title)
                binding.tvMessage.setText(R.string.feature_registration_empty)
                showPrimary(R.string.feature_schedule_title, R.id.navigation_jadwal)
                binding.btnSecondary.visibility = View.VISIBLE
                binding.btnSecondary.setText(R.string.feature_screening_title)
                binding.btnSecondary.setOnClickListener {
                    findNavController().navigate(R.id.navigation_skrining)
                }
            }
            R.id.navigation_edukasi -> {
                binding.tvTitle.setText(R.string.feature_education_title)
                binding.tvMessage.setText(R.string.feature_education_body)
            }
            R.id.navigation_admin -> {
                binding.tvTitle.setText(R.string.feature_admin_title)
                binding.tvMessage.setText(R.string.feature_admin_blocked)
            }
        }
    }

    private fun showPrimary(labelRes: Int, destination: Int) {
        binding.btnPrimary.visibility = View.VISIBLE
        binding.btnPrimary.setText(labelRes)
        binding.btnPrimary.setOnClickListener { findNavController().navigate(destination) }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
