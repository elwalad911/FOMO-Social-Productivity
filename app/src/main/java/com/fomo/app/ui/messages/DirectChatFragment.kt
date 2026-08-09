package com.fomo.app.ui.messages

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.SimpleItemAnimator
import coil.load
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.UserProfileActivity
import com.fomo.app.data.model.ChatMessage
import com.fomo.app.data.model.UserProfile
import com.fomo.app.databinding.FragmentDirectChatBinding
import com.fomo.app.ui.circles.CircleMessageAdapter
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class DirectChatFragment : Fragment(R.layout.fragment_direct_chat) {

    private var _binding: FragmentDirectChatBinding? = null
    private val binding: FragmentDirectChatBinding
        get() = requireNotNull(_binding)
    private val viewModel: DirectChatViewModel by viewModels()
    private lateinit var messageAdapter: CircleMessageAdapter
    private lateinit var peer: UserProfile

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDirectChatBinding.bind(view)

        peer = requireArguments().toPeerProfile()
        viewModel.start(peer)
        messageAdapter = CircleMessageAdapter(
            currentUserId = FomoApplication.firebaseAuthOrNull()?.currentUser?.uid,
            onProfileClick = ::openProfileFromMessage,
        )
        binding.directChatList.apply {
            layoutManager = LinearLayoutManager(requireContext()).apply {
                stackFromEnd = true
            }
            adapter = messageAdapter
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }

        binding.directChatBack.setOnClickListener { findNavController().navigateUp() }
        binding.directChatProfile.setOnClickListener { openPeerProfile() }
        binding.directChatAvatar.setOnClickListener { openPeerProfile() }
        binding.directChatSend.setOnClickListener(::sendCurrentMessage)
        binding.directChatInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendCurrentMessage()
                true
            } else {
                false
            }
        }

        binding.directChatName.text = peer.displayName
        binding.directChatHandle.text = getString(R.string.author_handle_format, peer.handle)
        binding.directChatAvatar.load(peer.avatarUrl) {
            crossfade(true)
            placeholder(R.drawable.bg_avatar_placeholder)
            fallback(R.drawable.bg_avatar_placeholder)
            error(R.drawable.bg_avatar_placeholder)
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

    private fun render(state: DirectChatUiState) {
        binding.directChatProgress.isVisible = state.isLoading
        binding.directChatError.isVisible = state.errorRes != null
        binding.directChatEmpty.isVisible =
            !state.isLoading && state.errorRes == null && state.messages.isEmpty()
        binding.directChatList.isVisible = state.errorRes == null
        binding.directChatSend.isEnabled = !state.isSending
        binding.directChatInput.isEnabled = !state.isSending
        state.errorRes?.let(binding.directChatError::setText)

        val previousLastId = messageAdapter.currentList.lastOrNull()?.id
        messageAdapter.submitList(state.messages) {
            val newLastId = state.messages.lastOrNull()?.id
            if (newLastId != null && newLastId != previousLastId) {
                binding.directChatList.scrollToPosition(state.messages.lastIndex)
            }
        }
    }

    private fun sendCurrentMessage(@Suppress("UNUSED_PARAMETER") view: View? = null) {
        val body = binding.directChatInput.text?.toString().orEmpty()
        if (body.isBlank()) return
        viewModel.sendMessage(body)
        binding.directChatInput.text?.clear()
    }

    private fun openProfileFromMessage(message: ChatMessage) {
        val currentUserId = FomoApplication.firebaseAuthOrNull()?.currentUser?.uid
        if (message.senderId == currentUserId) {
            findNavController().navigate(R.id.profileFragment)
        } else {
            openPeerProfile()
        }
    }

    private fun openPeerProfile() {
        startActivity(
            UserProfileActivity.createIntent(
                context = requireContext(),
                userId = peer.id,
                fallbackName = peer.displayName,
                fallbackAvatarUrl = peer.avatarUrl,
            ),
        )
    }

    private fun Bundle.toPeerProfile(): UserProfile {
        val userId = requireNotNull(getString(ARG_PEER_ID))
        val name = getString(ARG_PEER_NAME).orEmpty().ifBlank {
            this@DirectChatFragment.getString(R.string.profile_fallback_name)
        }
        return UserProfile(
            id = userId,
            displayName = name,
            handle = getString(ARG_PEER_HANDLE).orEmpty().ifBlank { "fomo.member" },
            email = null,
            avatarUrl = getString(ARG_PEER_AVATAR),
            bio = getString(ARG_PEER_BIO),
            joinedAt = null,
        )
    }

    override fun onDestroyView() {
        binding.directChatList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    companion object {
        const val ARG_PEER_ID = "peerId"
        const val ARG_PEER_NAME = "peerName"
        const val ARG_PEER_HANDLE = "peerHandle"
        const val ARG_PEER_AVATAR = "peerAvatar"
        const val ARG_PEER_BIO = "peerBio"
    }
}
