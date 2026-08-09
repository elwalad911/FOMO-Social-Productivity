package com.fomo.app

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.fomo.app.data.repository.UserRepository
import com.fomo.app.databinding.ActivityMainBinding
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (FomoApplication.firebaseAuthOrNull()?.currentUser == null) {
            startActivity(
                Intent(this, LoginActivity::class.java).apply {
                    flags =
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                                Intent.FLAG_ACTIVITY_CLEAR_TASK
                },
            )
            finish()
            return
        }

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val navHostFragment = supportFragmentManager.findFragmentById(
            R.id.main_nav_host,
        ) as NavHostFragment

        val navController = navHostFragment.navController
        binding.mainBottomNavigation.setupWithNavController(navController)
        navController.addOnDestinationChangedListener { _, destination, _ ->
            binding.mainBottomNavigation.isVisible = destination.id in TOP_LEVEL_DESTINATIONS
        }

        ensureCurrentUserProfile()
    }

    private fun ensureCurrentUserProfile() {
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser ?: return
        val firestore = FomoApplication.firestoreOrNull() ?: return
        lifecycleScope.launch {
            UserRepository(firestore).ensureCurrentUserProfile(user)
        }
    }

    private companion object {
        val TOP_LEVEL_DESTINATIONS = setOf(
            R.id.homeFeedFragment,
            R.id.circleDiscussionFragment,
            R.id.createPostFragment,
            R.id.trackerFragment,
            R.id.profileFragment,
        )
    }
}
