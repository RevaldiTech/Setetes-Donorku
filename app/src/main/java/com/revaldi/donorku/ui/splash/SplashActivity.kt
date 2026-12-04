package com.revaldi.donorku.ui.splash

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import com.google.firebase.auth.FirebaseAuth
import com.revaldi.donorku.MainActivity
import com.revaldi.donorku.databinding.ActivitySplashBinding
import com.revaldi.donorku.ui.auth.LoginActivity
import com.revaldi.donorku.ui.onboarding.OnboardingActivity

class SplashActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySplashBinding
    private val handler = Handler(Looper.getMainLooper())
    private val routeToApp = Runnable {
        val destination = when {
            FirebaseAuth.getInstance().currentUser != null -> MainActivity::class.java
            !getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
                .getBoolean(KEY_ONBOARDING_COMPLETED, false) -> OnboardingActivity::class.java
            else -> LoginActivity::class.java
        }
        startActivity(Intent(this, destination))
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val darkMode = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getBoolean(KEY_DARK_MODE_ENABLED, false)
        AppCompatDelegate.setDefaultNightMode(
            if (darkMode) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        handler.postDelayed(routeToApp, SPLASH_DELAY_MS)
    }

    override fun onDestroy() {
        handler.removeCallbacks(routeToApp)
        super.onDestroy()
    }

    companion object {
        const val PREFERENCES_NAME = "setetes_app_preferences"
        const val KEY_ONBOARDING_COMPLETED = "onboarding_completed"
        const val KEY_DARK_MODE_ENABLED = "dark_mode_enabled"
        private const val SPLASH_DELAY_MS = 800L
    }
}
