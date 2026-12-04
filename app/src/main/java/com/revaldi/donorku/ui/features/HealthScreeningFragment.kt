package com.revaldi.donorku.ui.features

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentScreeningBinding

class HealthScreeningFragment : Fragment() {

    private var _binding: FragmentScreeningBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentScreeningBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnBack.setOnClickListener { findNavController().navigateUp() }
        binding.btnCheck.setOnClickListener {
            if (binding.rgQuestionOne.checkedRadioButtonId == -1 ||
                binding.rgQuestionTwo.checkedRadioButtonId == -1
            ) {
                Toast.makeText(requireContext(), R.string.feature_screening_select_all, Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            binding.tvResult.text = getString(R.string.feature_screening_result)
            binding.tvResult.visibility = View.VISIBLE
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
