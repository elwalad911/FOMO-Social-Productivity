package com.fomo.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import coil.load
import com.fomo.app.data.model.UserProfile
import com.fomo.app.databinding.ActivityUserProfileBinding
import com.fomo.app.ui.profiledetail.ProfileDetailUiState
import com.fomo.app.ui.profiledetail.ProfileDetailViewModel
import kotlinx.coroutines.launch
import java.text.DateFormat

class UserProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityUserProfileBinding
    private val viewModel: ProfileDetailViewModel by viewModels()
    private lateinit var userId: String
    private lateinit var fallbackName: String
    private var fallbackAvatarUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        userId = intent.getStringExtra(EXTRA_USER_ID).orEmpty()
        if (userId.isBlank()) {
            finish()
            return
        }
        fallbackName = intent.getStringExtra(EXTRA_FALLBACK_NAME)
            .orEmpty()
            .ifBlank { getString(R.string.profile_fallback_name) }
        fallbackAvatarUrl = intent.getStringExtra(EXTRA_FALLBACK_AVATAR)

        binding = ActivityUserProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.profileDetailRoot) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(
                view.paddingLeft,
                systemBars.top,
                view.paddingRight,
                systemBars.bottom,
            )
            insets
        }

        binding.profileDetailBack.setOnClickListener { finish() }
        binding.profileDetailReturn.setOnClickListener { finish() }
        renderFallback()
        viewModel.load(userId)

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: ProfileDetailUiState) {
        binding.profileDetailProgress.isVisible = state == ProfileDetailUiState.Loading
        binding.profileDetailError.isVisible = state is ProfileDetailUiState.Error
        if (state is ProfileDetailUiState.Error) {
            binding.profileDetailError.setText(state.messageRes)
        }
        if (state is ProfileDetailUiState.Success) {
            renderProfile(state.profile)
        }
    }

    private fun renderFallback() {
        binding.profileDetailName.text = fallbackName
        binding.profileDetailHandle.text = getString(R.string.community_member)
        binding.profileDetailBio.setText(R.string.profile_detail_default_bio)
        binding.profileDetailAvatar.load(fallbackAvatarUrl) {
            crossfade(true)
            placeholder(R.drawable.bg_avatar_placeholder)
            fallback(R.drawable.bg_avatar_placeholder)
            error(R.drawable.bg_avatar_placeholder)
        }
    }

    private fun renderProfile(profile: UserProfile) {
        binding.profileDetailName.text = profile.displayName
        binding.profileDetailHandle.text = getString(
            R.string.author_handle_format,
            profile.handle,
        )
        binding.profileDetailBio.text = profile.bio ?: getString(R.string.profile_detail_default_bio)
        binding.profileDetailJoined.text = profile.joinedAt?.let { date ->
            getString(
                R.string.profile_detail_joined,
                DateFormat.getDateInstance(DateFormat.MEDIUM).format(date),
            )
        } ?: getString(R.string.profile_detail_member)
        binding.profileDetailAvatar.contentDescription = getString(
            R.string.avatar_content_description,
            profile.displayName,
        )
        binding.profileDetailAvatar.load(profile.avatarUrl) {
            crossfade(true)
            placeholder(R.drawable.bg_avatar_placeholder)
            fallback(R.drawable.bg_avatar_placeholder)
            error(R.drawable.bg_avatar_placeholder)
        }
    }

    companion object {
        private const val EXTRA_USER_ID = "com.fomo.app.extra.USER_ID"
        private const val EXTRA_FALLBACK_NAME = "com.fomo.app.extra.FALLBACK_NAME"
        private const val EXTRA_FALLBACK_AVATAR = "com.fomo.app.extra.FALLBACK_AVATAR"

        fun createIntent(
            context: Context,
            userId: String,
            fallbackName: String,
            fallbackAvatarUrl: String?,
        ): Intent {
            return Intent(context, UserProfileActivity::class.java).apply {
                putExtra(EXTRA_USER_ID, userId)
                putExtra(EXTRA_FALLBACK_NAME, fallbackName)
                putExtra(EXTRA_FALLBACK_AVATAR, fallbackAvatarUrl)
            }
        }
    }
}
