package com.revaldi.donorku.ui.onboarding

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.revaldi.donorku.R
import com.revaldi.donorku.databinding.ActivityOnboardingBinding
import com.revaldi.donorku.ui.auth.LoginActivity
import com.revaldi.donorku.ui.splash.SplashActivity

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private var currentPage = 0

    private val titles by lazy {
        listOf(
            getString(R.string.onboarding_title_1),
            getString(R.string.onboarding_title_2),
            getString(R.string.onboarding_title_3)
        )
    }
    private val descriptions by lazy {
        listOf(
            getString(R.string.onboarding_description_1),
            getString(R.string.onboarding_description_2),
            getString(R.string.onboarding_description_3)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        renderPage()
        binding.btnNext.setOnClickListener {
            if (currentPage < titles.lastIndex) {
                currentPage++
                renderPage()
            } else {
                finishOnboarding()
            }
        }
        binding.btnSkip.setOnClickListener { finishOnboarding() }
    }

    private fun renderPage() {
        binding.tvTitle.text = titles[currentPage]
        binding.tvDescription.text = descriptions[currentPage]
        binding.tvPageIndicator.text = when (currentPage) {
            0 -> "● ○ ○"
            1 -> "○ ● ○"
            else -> "○ ○ ●"
        }
        binding.btnNext.setText(
            if (currentPage == titles.lastIndex) R.string.mulai else R.string.lanjut
        )
        binding.btnSkip.visibility =
            if (currentPage == titles.lastIndex) android.view.View.INVISIBLE else android.view.View.VISIBLE
    }

    private fun finishOnboarding() {
        getSharedPreferences(SplashActivity.PREFERENCES_NAME, MODE_PRIVATE)
            .edit()
            .putBoolean(SplashActivity.KEY_ONBOARDING_COMPLETED, true)
            .apply()
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
