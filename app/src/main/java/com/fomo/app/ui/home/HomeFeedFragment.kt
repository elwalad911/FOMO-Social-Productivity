package com.fomo.app.ui.home

import android.os.Bundle
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.SimpleItemAnimator
import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.FragmentHomeFeedBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class HomeFeedFragment : Fragment(R.layout.fragment_home_feed) {

    private var _binding: FragmentHomeFeedBinding? = null
    private val binding: FragmentHomeFeedBinding
        get() = requireNotNull(_binding)

    private val viewModel: HomeFeedViewModel by viewModels()
    private lateinit var postAdapter: PostAdapter

    private var latestPosts: List<Post> = emptyList()
    private val hiddenPostIds = mutableSetOf<String>()
    private val mutedCircles = mutableSetOf<String>()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHomeFeedBinding.bind(view)

        postAdapter = PostAdapter(::showPostActions)

        binding.feedList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = postAdapter
            setHasFixedSize(false)
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }

        binding.swipeRefresh.setOnRefreshListener(viewModel::retry)
        binding.retryButton.setOnClickListener { viewModel.retry() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: HomeFeedUiState) {
        binding.swipeRefresh.isRefreshing = false
        binding.feedProgress.isVisible = state is HomeFeedUiState.Loading
        binding.feedErrorContainer.isVisible = state is HomeFeedUiState.Error
        binding.feedEmptyContainer.isVisible = state is HomeFeedUiState.Empty
        binding.swipeRefresh.isVisible =
            state is HomeFeedUiState.Success || state is HomeFeedUiState.Empty

        when (state) {
            HomeFeedUiState.Loading -> Unit
            HomeFeedUiState.Empty -> {
                latestPosts = emptyList()
                postAdapter.submitList(emptyList())
            }
            is HomeFeedUiState.Error -> {
                latestPosts = emptyList()
                postAdapter.submitList(emptyList())
                binding.feedErrorMessage.setText(state.messageRes)
            }
            is HomeFeedUiState.Success -> {
                latestPosts = state.posts
                submitFilteredPosts()
            }
        }
    }

    private fun submitFilteredPosts() {
        val filteredPosts = latestPosts.filter { post ->
            post.id !in hiddenPostIds &&
                (post.circleName == null || post.circleName !in mutedCircles)
        }
        postAdapter.submitList(filteredPosts)
        binding.feedEmptyContainer.isVisible = filteredPosts.isEmpty()
        binding.swipeRefresh.isVisible = true
    }

    private fun showPostActions(post: Post, anchor: View) {
        PopupMenu(requireContext(), anchor).apply {
            menuInflater.inflate(R.menu.menu_post_actions, menu)
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_hide_post -> {
                        hiddenPostIds += post.id
                        submitFilteredPosts()
                        Snackbar.make(
                            binding.root,
                            R.string.post_hidden_confirmation,
                            Snackbar.LENGTH_SHORT,
                        ).show()
                        true
                    }
                    R.id.action_mute_circle -> {
                        val circleName = post.circleName
                        if (circleName.isNullOrBlank()) {
                            hiddenPostIds += post.id
                        } else {
                            mutedCircles += circleName
                        }
                        submitFilteredPosts()
                        Snackbar.make(
                            binding.root,
                            R.string.circle_muted_confirmation,
                            Snackbar.LENGTH_SHORT,
                        ).show()
                        true
                    }
                    else -> false
                }
            }
            show()
        }
    }

    override fun onDestroyView() {
        binding.feedList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
