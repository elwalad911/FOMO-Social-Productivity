package com.fomo.app.ui.explore

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.FragmentExploreBinding
import com.fomo.app.util.ResponsiveGrid
import kotlinx.coroutines.launch

class ExploreFragment : Fragment(R.layout.fragment_explore) {

    private var _binding: FragmentExploreBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: ExploreViewModel by viewModels()
    private lateinit var adapter: ExplorePostAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentExploreBinding.bind(view)

        adapter = ExplorePostAdapter(::sharePost)
        val spanCount = ResponsiveGrid.spanCount(resources)
        binding.exploreGrid.layoutManager = GridLayoutManager(requireContext(), spanCount)
        binding.exploreGrid.adapter = adapter
        binding.exploreSearchInput.doAfterTextChanged { text ->
            viewModel.updateQuery(text?.toString().orEmpty())
        }
        binding.exploreRetryButton.setOnClickListener { viewModel.retry() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: ExploreUiState) {
        binding.exploreProgress.isVisible = state is ExploreUiState.Loading
        binding.exploreErrorCard.isVisible = state is ExploreUiState.Error
        binding.exploreEmptyState.isVisible = state is ExploreUiState.Empty
        binding.exploreGrid.isVisible = state is ExploreUiState.Content

        when (state) {
            ExploreUiState.Loading -> Unit
            ExploreUiState.Empty -> adapter.submitList(emptyList())
            is ExploreUiState.Error -> {
                adapter.submitList(emptyList())
                binding.exploreErrorMessage.setText(state.messageRes)
            }
            is ExploreUiState.Content -> adapter.submitList(state.posts)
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

    override fun onDestroyView() {
        binding.exploreGrid.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
