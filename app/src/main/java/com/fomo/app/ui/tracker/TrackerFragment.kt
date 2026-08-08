package com.fomo.app.ui.tracker

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.fomo.app.R
import com.fomo.app.databinding.FragmentTrackerBinding
import kotlinx.coroutines.launch

class TrackerFragment : Fragment(R.layout.fragment_tracker) {

    private var _binding: FragmentTrackerBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: TrackerViewModel by viewModels()
    private val trackerAdapter = TrackerPostAdapter()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentTrackerBinding.bind(view)

        binding.trackerRecentList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = trackerAdapter
            isNestedScrollingEnabled = false
        }
        binding.trackerRetryButton.setOnClickListener { viewModel.retry() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: TrackerUiState) {
        binding.trackerProgress.isVisible = state is TrackerUiState.Loading
        binding.trackerContent.isVisible = state is TrackerUiState.Content
        binding.trackerErrorCard.isVisible = state is TrackerUiState.Error

        when (state) {
            TrackerUiState.Loading -> Unit
            is TrackerUiState.Error -> {
                binding.trackerErrorMessage.setText(state.messageRes)
                trackerAdapter.submitList(emptyList())
            }
            is TrackerUiState.Content -> {
                val stats = state.stats
                binding.trackerTotalValue.text = getString(
                    R.string.tracker_value_format,
                    stats.totalPosts,
                )
                binding.trackerWeekValue.text = getString(
                    R.string.tracker_value_format,
                    stats.weeklyPosts,
                )
                binding.trackerCategoryValue.text = getString(
                    R.string.tracker_value_format,
                    stats.categoryCount,
                )
                binding.trackerStreakValue.text = getString(
                    R.string.tracker_value_format,
                    stats.streakDays,
                )
                binding.trackerWeeklySummary.text = getString(
                    R.string.tracker_weekly_goal_format,
                    stats.weeklyPosts,
                    stats.weeklyGoal,
                )
                binding.trackerWeeklyProgress.setProgressCompat(
                    stats.weeklyProgressPercent,
                    true,
                )
                binding.trackerTopCategory.text = state.topCategory
                    ?: getString(R.string.tracker_top_category_none)

                val hasPosts = state.recentPosts.isNotEmpty()
                binding.trackerRecentList.isVisible = hasPosts
                binding.trackerEmptyCard.isVisible = !hasPosts
                trackerAdapter.submitList(state.recentPosts)
            }
        }
    }

    override fun onDestroyView() {
        binding.trackerRecentList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
