package com.fomo.app.ui.profile

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import coil.load
import com.fomo.app.LoginActivity
import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.FragmentProfileBinding
import com.fomo.app.ui.explore.ExplorePostAdapter
import com.fomo.app.util.ResponsiveGrid
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch

class ProfileFragment : Fragment(R.layout.fragment_profile) {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: ProfileViewModel by viewModels()
    private lateinit var postAdapter: ExplorePostAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentProfileBinding.bind(view)

        postAdapter = ExplorePostAdapter(::sharePost)
        val spanCount = ResponsiveGrid.spanCount(resources)
        binding.profilePostGrid.apply {
            layoutManager = GridLayoutManager(requireContext(), spanCount)
            adapter = postAdapter
            isNestedScrollingEnabled = false
        }
        binding.profileRetryButton.setOnClickListener { viewModel.retry() }
        binding.profileLogoutButton.setOnClickListener { confirmSignOut() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: ProfileUiState) {
        binding.profileProgress.isVisible = state is ProfileUiState.Loading
        binding.profileContent.isVisible = state is ProfileUiState.Content
        binding.profileErrorCard.isVisible = state is ProfileUiState.Error

        when (state) {
            ProfileUiState.Loading -> Unit
            is ProfileUiState.Error -> {
                binding.profileErrorMessage.setText(state.messageRes)
                postAdapter.submitList(emptyList())
            }
            is ProfileUiState.Content -> {
                binding.profileName.text = state.displayName
                binding.profileEmail.text = state.email
                binding.profileAvatar.load(state.photoUrl) {
                    crossfade(true)
                    placeholder(R.drawable.bg_avatar_placeholder)
                    fallback(R.drawable.bg_avatar_placeholder)
                    error(R.drawable.bg_avatar_placeholder)
                }
                binding.profilePostsValue.text = state.stats.totalPosts.toString()
                binding.profileTopicsValue.text = state.stats.categoryCount.toString()
                binding.profileStreakValue.text = state.stats.streakDays.toString()
                binding.profileSyncWarning.isVisible = state.warningRes != null
                state.warningRes?.let(binding.profileSyncWarning::setText)
                binding.profileEmptyPosts.isVisible = state.posts.isEmpty()
                binding.profilePostGrid.isVisible = state.posts.isNotEmpty()
                postAdapter.submitList(state.posts)
            }
        }
    }

    private fun sharePost(post: Post) {
        val text = getString(R.string.share_post_text, post.authorName, post.caption)
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                getString(R.string.share_post_chooser_title),
            ),
        )
    }

    private fun confirmSignOut() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.profile_logout_title)
            .setMessage(R.string.profile_logout_message)
            .setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.profile_logout) { _, _ ->
                viewModel.signOut()
                startActivity(
                    Intent(requireContext(), LoginActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                    },
                )
                requireActivity().finish()
            }
            .show()
    }

    override fun onDestroyView() {
        binding.profilePostGrid.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
