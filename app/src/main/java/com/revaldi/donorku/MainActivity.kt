package com.revaldi.donorku

import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavController
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.revaldi.donorku.databinding.ActivityMainBinding
import com.revaldi.donorku.notification.NotificationHelper
import com.revaldi.donorku.utils.UiMotion

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var navController: NavController
    private var previousDestinationId: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        NotificationHelper.createNotificationChannel(this)
        setupNavigation()
    }

    private fun setupNavigation() {
        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.navHostFragment) as NavHostFragment
        navController = navHostFragment.navController

        binding.bottomNavigationView.setOnItemSelectedListener { item ->
            val destinationId = item.itemId
            if (navController.currentDestination?.id == destinationId) {
                binding.bottomNavigationView.findViewById<View>(destinationId)?.let(UiMotion::animateSelection)
                true
            } else {
                navController.navigate(destinationId, null, bottomNavigationOptions())
                binding.bottomNavigationView.findViewById<View>(destinationId)?.let(UiMotion::animateSelection)
                true
            }
        }
        binding.bottomNavigationView.setOnItemReselectedListener {
            binding.bottomNavigationView.findViewById<View>(it.itemId)?.let(UiMotion::animateSelection)
        }
        installPressAnimations(binding.bottomNavigationView)

        navController.addOnDestinationChangedListener { _, destination, _ ->
            val hostView = navHostFragment.view
            if (hostView != null && previousDestinationId != destination.id) {
                val direction = if (destination.id == R.id.navigation_beranda) -1f else 1f
                hostView.animate().cancel()
                hostView.alpha = 0.88f
                hostView.translationX = direction * 14f * resources.displayMetrics.density
                hostView.animate()
                    .alpha(1f)
                    .translationX(0f)
                    .setDuration(220L)
                    .start()
            }
            previousDestinationId = destination.id
            binding.bottomNavigationView.menu.findItem(destination.id)?.isChecked = true
            navHostFragment.childFragmentManager.primaryNavigationFragment?.view?.let(::installPressAnimations)
        }
    }

    private fun bottomNavigationOptions(): NavOptions =
        NavOptions.Builder()
            .setLaunchSingleTop(true)
            .setRestoreState(true)
            .setPopUpTo(navController.graph.startDestinationId, false, true)
            .setEnterAnim(R.anim.nav_slide_fade_in)
            .setExitAnim(R.anim.nav_fade_slide_out)
            .setPopEnterAnim(R.anim.nav_pop_fade_slide_in)
            .setPopExitAnim(R.anim.nav_pop_slide_fade_out)
            .build()

    private fun installPressAnimations(view: View) {
        val shouldAnimate = view is MaterialButton ||
            view is ImageButton ||
            (view is MaterialCardView && view.isClickable) ||
            view.javaClass.simpleName == "BottomNavigationItemView"
        if (shouldAnimate) UiMotion.installPressScale(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                installPressAnimations(view.getChildAt(index))
            }
        }
    }
}
