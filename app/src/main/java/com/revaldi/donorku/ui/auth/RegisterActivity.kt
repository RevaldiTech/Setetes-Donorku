package com.revaldi.donorku.ui.auth

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.revaldi.donorku.MainActivity
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.ActivityRegisterBinding
import com.revaldi.donorku.utils.Resource
import com.revaldi.donorku.viewmodel.AuthViewModel

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupListeners()
    }

    private fun setupListeners() {
        binding.btnBack.setOnClickListener {
            finish()
        }

        binding.btnDaftar.setOnClickListener {
            performRegister()
        }

        binding.tvToLogin.setOnClickListener {
            finish()
        }
    }

    private fun performRegister() {
        val nama = binding.etNama.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        val konfirmasiPassword = binding.etKonfirmasiPassword.text.toString().trim()

        if (!validateInput(nama, email, password, konfirmasiPassword)) return

        authViewModel.register(nama, email, password).observe(this) { result ->
            when (result) {
                is Resource.Loading -> showLoading(true)
                is Resource.Success -> {
                    showLoading(false)
                    Toast.makeText(this, "Pendaftaran Berhasil! Selamat bergabung.", Toast.LENGTH_SHORT).show()
                    navigateToMain()
                }
                is Resource.Error -> {
                    showLoading(false)
                    Toast.makeText(this, result.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun validateInput(nama: String, email: String, password: String, konfirmasi: String): Boolean {
        var isValid = true

        if (nama.isEmpty()) {
            binding.tilNama.error = getString(R.string.err_nama_kosong)
            isValid = false
        } else {
            binding.tilNama.error = null
        }

        if (email.isEmpty()) {
            binding.tilEmail.error = getString(R.string.err_email_invalid)
            isValid = false
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.err_email_invalid)
            isValid = false
        } else {
            binding.tilEmail.error = null
        }

        if (password.isEmpty() || password.length < 6) {
            binding.tilPassword.error = getString(R.string.err_password_kurang)
            isValid = false
        } else {
            binding.tilPassword.error = null
        }

        if (konfirmasi != password) {
            binding.tilKonfirmasiPassword.error = getString(R.string.err_password_tidak_cocok)
            isValid = false
        } else {
            binding.tilKonfirmasiPassword.error = null
        }

        return isValid
    }

    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnDaftar.isEnabled = !isLoading
    }

    private fun navigateToMain() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}