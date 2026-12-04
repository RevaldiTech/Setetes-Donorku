package com.revaldi.donorku.ui.profile

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.FragmentProfilBinding
import com.revaldi.donorku.ui.auth.LoginActivity
import com.revaldi.donorku.ui.riwayat.RiwayatDonorActivity
import com.revaldi.donorku.ui.splash.SplashActivity
import com.revaldi.donorku.viewmodel.AuthViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class FragmentProfil : Fragment() {

    private var _binding: FragmentProfilBinding? = null
    private val binding get() = _binding!!
    private val authViewModel: AuthViewModel by activityViewModels()

    private val cameraPreviewLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap -> bitmap?.let(::saveProfilePhoto) }

    private val galleryPhotoLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let(::saveProfilePhoto) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProfilBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        setupUserProfile()
        setupThemePreference()
        setupListeners()
    }

    private fun setupUserProfile() {
        val user = authViewModel.getCurrentUser() ?: return
        binding.tvNamaUser.text = user.displayName ?: user.email?.substringBefore("@") ?: "Pengguna"
        binding.tvEmailUser.text = user.email ?: "-"
        loadProfilePhoto(user.uid)
    }

    private fun setupThemePreference() {
        val preferences = requireContext().getSharedPreferences(
            SplashActivity.PREFERENCES_NAME,
            android.content.Context.MODE_PRIVATE
        )
        binding.switchDarkMode.isChecked =
            preferences.getBoolean(SplashActivity.KEY_DARK_MODE_ENABLED, false)
        binding.switchDarkMode.setOnCheckedChangeListener { _, enabled ->
            preferences.edit()
                .putBoolean(SplashActivity.KEY_DARK_MODE_ENABLED, enabled)
                .apply()
            AppCompatDelegate.setDefaultNightMode(
                if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
            )
        }
    }

    private fun loadProfilePhoto(userId: String) {
        val photo = requireContext().getFileStreamPath("profile_${userId}.jpg")
        if (!photo.exists()) {
            binding.ivProfilePhoto.setImageDrawable(null)
            binding.ivProfilePhoto.visibility = View.GONE
            binding.ivProfilePlaceholder.visibility = View.VISIBLE
            return
        }
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                BitmapFactory.decodeFile(photo.absolutePath)
            }
            if (_binding != null && bitmap != null) {
                binding.ivProfilePhoto.setImageBitmap(bitmap)
                binding.ivProfilePhoto.visibility = View.VISIBLE
                binding.ivProfilePlaceholder.visibility = View.GONE
            }
        }
    }

    private fun saveProfilePhoto(bitmap: Bitmap) {
        val uid = authViewModel.getCurrentUser()?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val photo = requireContext().getFileStreamPath("profile_${uid}.jpg")
                    photo.outputStream().use { output ->
                        check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, output))
                    }
                }.isSuccess
            }
            if (_binding == null) return@launch
            if (saved) loadProfilePhoto(uid)
            else Toast.makeText(requireContext(), R.string.profile_photo_save_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun saveProfilePhoto(uri: Uri) {
        val uid = authViewModel.getCurrentUser()?.uid ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val input = requireContext().contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Tidak dapat membaca gambar")
                    input.use { source ->
                        requireContext().getFileStreamPath("profile_${uid}.jpg")
                            .outputStream().use { target -> source.copyTo(target) }
                    }
                }.isSuccess
            }
            if (_binding == null) return@launch
            if (saved) loadProfilePhoto(uid)
            else Toast.makeText(requireContext(), R.string.profile_photo_save_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun showPhotoSourceOptions() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_change_photo)
            .setItems(arrayOf(getString(R.string.profile_camera), getString(R.string.profile_gallery))) { _, which ->
                if (which == 0) cameraPreviewLauncher.launch(null)
                else galleryPhotoLauncher.launch("image/*")
            }
            .show()
    }

    private fun setupListeners() {
        binding.btnChangePhoto.setOnClickListener { showPhotoSourceOptions() }
        binding.btnRiwayat.setOnClickListener {
            startActivity(Intent(requireContext(), RiwayatDonorActivity::class.java))
        }
        binding.btnTentang.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_about_title)
                .setMessage(R.string.profile_about_message)
                .setPositiveButton(R.string.ok, null)
                .show()
        }
        binding.btnBantuan.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_help_title)
                .setMessage(R.string.profile_help_message)
                .setPositiveButton(R.string.ok, null)
                .show()
        }
        binding.btnLogout.setOnClickListener { showLogoutConfirmationDialog() }
    }

    private fun showLogoutConfirmationDialog() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_logout_title)
            .setMessage(R.string.profile_logout_message)
            .setNegativeButton(R.string.batal, null)
            .setPositiveButton(R.string.profile_logout, null)
            .create()
            .apply {
                setOnShowListener {
                    getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                        authViewModel.logout()
                        val intent = Intent(requireContext(), LoginActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                        requireActivity().finish()
                    }
                }
            }
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
