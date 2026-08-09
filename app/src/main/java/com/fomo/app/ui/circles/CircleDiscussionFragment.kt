package com.fomo.app.ui.circles

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.SimpleItemAnimator
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.UserProfileActivity
import com.fomo.app.data.model.ChatMessage
import com.fomo.app.data.model.CircleSummary
import com.fomo.app.databinding.FragmentCircleDiscussionBinding
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class CircleDiscussionFragment : Fragment(R.layout.fragment_circle_discussion) {

    private var _binding: FragmentCircleDiscussionBinding? = null
    private val binding: FragmentCircleDiscussionBinding
        get() = requireNotNull(_binding)
    private val viewModel: CircleDiscussionViewModel by viewModels()
    private lateinit var messageAdapter: CircleMessageAdapter
    private var renderedCircleIds: List<String> = emptyList()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCircleDiscussionBinding.bind(view)

        messageAdapter = CircleMessageAdapter(
            currentUserId = FomoApplication.firebaseAuthOrNull()?.currentUser?.uid,
            onProfileClick = ::openMemberProfile,
        )
        binding.circleMessageList.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
            adapter = messageAdapter
            setHasFixedSize(false)
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }

        binding.circleDirectMessages.setOnClickListener {
            findNavController().navigate(R.id.directMessagesFragment)
        }
        binding.circleSendButton.setOnClickListener {
            val message = binding.circleMessageInput.text?.toString().orEmpty()
            if (message.isBlank()) return@setOnClickListener
            viewModel.sendMessage(message)
            binding.circleMessageInput.text?.clear()
        }
        binding.circleRetry.setOnClickListener {
            viewModel.retry()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.uiState.collect(::render) }
                launch {
                    viewModel.messages.collect { messageRes ->
                        Snackbar.make(binding.root, messageRes, Snackbar.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun render(state: CircleDiscussionUiState) {
        renderCircleChips(state.circles, state.selectedCircle)
        binding.circleName.text = state.selectedCircle.name
        binding.circleDescription.text = state.selectedCircle.description
        binding.circlePresence.text = resources.getQuantityString(
            R.plurals.circle_member_count,
            state.selectedCircle.memberCount,
            state.selectedCircle.memberCount,
            state.selectedCircle.onlineCount,
        )
        binding.circleProgress.isVisible = state.isLoading
        binding.circleErrorContainer.isVisible = state.errorRes != null
        binding.circleMessagesEmpty.isVisible =
            !state.isLoading && state.errorRes == null && state.messages.isEmpty()
        binding.circleMessageList.isVisible = state.errorRes == null
        binding.circleSendButton.isEnabled = !state.isSending
        binding.circleMessageInput.isEnabled = !state.isSending
        state.errorRes?.let(binding.circleErrorMessage::setText)

        val previousLastId = messageAdapter.currentList.lastOrNull()?.id
        messageAdapter.submitList(state.messages) {
            val newLastId = state.messages.lastOrNull()?.id
            if (newLastId != null && newLastId != previousLastId) {
                binding.circleMessageList.scrollToPosition(state.messages.lastIndex)
            }
        }
    }

    private fun renderCircleChips(
        circles: List<CircleSummary>,
        selectedCircle: CircleSummary,
    ) {
        val ids = circles.map(CircleSummary::id)
        if (ids != renderedCircleIds) {
            binding.circleSelector.removeAllViews()
            circles.forEach { circle ->
                val chip = layoutInflater.inflate(
                    R.layout.item_circle_selector_chip,
                    binding.circleSelector,
                    false,
                ) as Chip
                chip.id = View.generateViewId()
                chip.text = circle.name
                chip.tag = circle.id
                chip.setOnClickListener { viewModel.selectCircle(circle.id) }
                binding.circleSelector.addView(chip)
            }
            renderedCircleIds = ids
        }

        (0 until binding.circleSelector.childCount)
            .map(binding.circleSelector::getChildAt)
            .filterIsInstance<Chip>()
            .forEach { chip -> chip.isChecked = chip.tag == selectedCircle.id }
    }

    private fun openMemberProfile(message: ChatMessage) {
        val currentUserId = FomoApplication.firebaseAuthOrNull()?.currentUser?.uid
        if (message.senderId == currentUserId) {
            findNavController().navigate(R.id.profileFragment)
            return
        }
        startActivity(
            UserProfileActivity.createIntent(
                context = requireContext(),
                userId = message.senderId,
                fallbackName = message.senderName,
                fallbackAvatarUrl = message.senderAvatarUrl,
            ),
        )
    }

    override fun onDestroyView() {
        binding.circleMessageList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
