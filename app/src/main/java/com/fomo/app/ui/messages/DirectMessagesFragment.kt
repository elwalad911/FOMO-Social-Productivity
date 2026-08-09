package com.fomo.app.ui.messages

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.fomo.app.R
import com.fomo.app.data.model.UserProfile
import com.fomo.app.databinding.FragmentDirectMessagesBinding
import kotlinx.coroutines.launch

class DirectMessagesFragment : Fragment(R.layout.fragment_direct_messages) {

    private var _binding: FragmentDirectMessagesBinding? = null
    private val binding: FragmentDirectMessagesBinding
        get() = requireNotNull(_binding)
    private val viewModel: DirectMessagesViewModel by viewModels()
    private lateinit var peopleAdapter: PeopleAdapter

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentDirectMessagesBinding.bind(view)

        peopleAdapter = PeopleAdapter(::openChat)
        binding.directMessagesList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = peopleAdapter
            setHasFixedSize(true)
        }
        binding.directMessagesBack.setOnClickListener {
            findNavController().navigateUp()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect(::render)
            }
        }
    }

    private fun render(state: DirectMessagesUiState) {
        binding.directMessagesProgress.isVisible = state == DirectMessagesUiState.Loading
        binding.directMessagesEmpty.isVisible = state == DirectMessagesUiState.Empty
        binding.directMessagesError.isVisible = state is DirectMessagesUiState.Error
        binding.directMessagesList.isVisible = state is DirectMessagesUiState.Success

        when (state) {
            is DirectMessagesUiState.Success -> peopleAdapter.submitList(state.people)
            is DirectMessagesUiState.Error -> binding.directMessagesError.setText(state.messageRes)
            DirectMessagesUiState.Empty,
            DirectMessagesUiState.Loading -> peopleAdapter.submitList(emptyList())
        }
    }

    private fun openChat(profile: UserProfile) {
        findNavController().navigate(
            R.id.directChatFragment,
            bundleOf(
                DirectChatFragment.ARG_PEER_ID to profile.id,
                DirectChatFragment.ARG_PEER_NAME to profile.displayName,
                DirectChatFragment.ARG_PEER_HANDLE to profile.handle,
                DirectChatFragment.ARG_PEER_AVATAR to profile.avatarUrl,
                DirectChatFragment.ARG_PEER_BIO to profile.bio,
            ),
        )
    }

    override fun onDestroyView() {
        binding.directMessagesList.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
