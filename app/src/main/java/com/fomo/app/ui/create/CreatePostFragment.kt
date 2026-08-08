package com.fomo.app.ui.create

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import coil.load
import com.fomo.app.R
import com.fomo.app.databinding.FragmentCreatePostBinding
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class CreatePostFragment : Fragment(R.layout.fragment_create_post) {

    private var _binding: FragmentCreatePostBinding? = null
    private val binding get() = requireNotNull(_binding)
    private val viewModel: CreatePostViewModel by viewModels()

    private val imagePicker = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) viewModel.setSelectedImage(uri)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentCreatePostBinding.bind(view)

        val categories = resources.getStringArray(R.array.post_categories)
        binding.createCategoryInput.setAdapter(
            ArrayAdapter(requireContext(), android.R.layout.simple_list_item_1, categories),
        )
        binding.createCategoryInput.setText(categories.first(), false)
        binding.createCaptionCounter.text = getString(
            R.string.create_caption_counter,
            0,
            MAX_CAPTION_LENGTH,
        )

        binding.createImagePicker.setOnClickListener {
            imagePicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
            )
        }
        binding.createRemoveImage.setOnClickListener { viewModel.setSelectedImage(null) }
        binding.createPublishButton.setOnClickListener {
            viewModel.publish(
                caption = binding.createCaptionInput.text?.toString().orEmpty(),
                category = binding.createCategoryInput.text?.toString().orEmpty(),
                circleName = binding.createCircleInput.text?.toString().orEmpty(),
                milestoneText = binding.createMilestoneInput.text?.toString().orEmpty(),
            )
        }
        binding.createCaptionInput.doAfterTextChanged { text ->
            viewModel.resumeEditing()
            binding.createCaptionCounter.text = getString(
                R.string.create_caption_counter,
                text?.length ?: 0,
                MAX_CAPTION_LENGTH,
            )
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.selectedImage.collect(::renderImage) }
                launch { viewModel.uiState.collect(::renderState) }
            }
        }
    }

    private fun renderImage(uri: android.net.Uri?) {
        val hasImage = uri != null
        binding.createImagePreview.isVisible = hasImage
        binding.createRemoveImage.isVisible = hasImage
        binding.createImagePlaceholder.isVisible = !hasImage
        if (uri != null) {
            binding.createImagePreview.load(uri) { crossfade(true) }
        } else {
            binding.createImagePreview.setImageDrawable(null)
        }
    }

    private fun renderState(state: CreatePostUiState) {
        val isPublishing = state is CreatePostUiState.Publishing
        binding.createProgress.isVisible = isPublishing
        binding.createPublishButton.isEnabled = !isPublishing
        binding.createPublishButton.setText(
            if (isPublishing) R.string.create_publishing else R.string.create_publish,
        )

        when (state) {
            CreatePostUiState.Editing -> Unit
            CreatePostUiState.Publishing -> Unit
            is CreatePostUiState.Error -> Snackbar.make(
                binding.root,
                state.messageRes,
                Snackbar.LENGTH_LONG,
            ).show()
            is CreatePostUiState.Published -> {
                Snackbar.make(
                    binding.root,
                    R.string.create_publish_success,
                    Snackbar.LENGTH_SHORT,
                ).show()
                clearInputs()
                viewModel.resetComposer()
                findNavController().navigate(
                    R.id.homeFeedFragment,
                    null,
                    NavOptions.Builder()
                        .setLaunchSingleTop(true)
                        .setPopUpTo(R.id.homeFeedFragment, false)
                        .build(),
                )
            }
        }
    }

    private fun clearInputs() {
        binding.createCaptionInput.text?.clear()
        binding.createCircleInput.text?.clear()
        binding.createMilestoneInput.text?.clear()
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val MAX_CAPTION_LENGTH = 500
    }
}
