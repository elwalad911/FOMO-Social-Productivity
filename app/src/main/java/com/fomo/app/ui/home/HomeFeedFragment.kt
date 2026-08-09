package com.fomo.app.ui.home

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.view.View
import androidx.appcompat.widget.PopupMenu
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager.HORIZONTAL
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.SimpleItemAnimator
import coil.load
import com.fomo.app.FomoApplication
import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.FragmentHomeFeedBinding
import com.google.android.material.chip.Chip
import com.google.android.material.snackbar.Snackbar
import kotlinx.coroutines.launch

class HomeFeedFragment : Fragment(R.layout.fragment_home_feed) {

    private var _binding: FragmentHomeFeedBinding? = null
    private val binding: FragmentHomeFeedBinding
        get() = requireNotNull(_binding)

    private val viewModel: HomeFeedViewModel by viewModels()
    private lateinit var postAdapter: PostAdapter
    private lateinit var storyAdapter: ProgressStoryAdapter

    private var latestPosts: List<Post> = emptyList()
    private val hiddenPostIds = mutableSetOf<String>()
    private val mutedCircles = mutableSetOf<String>()
    private var selectedCategory: String? = null
    private var renderedCategories: List<String> = emptyList()
    private var isRenderingFilters = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        _binding = FragmentHomeFeedBinding.bind(view)

        postAdapter = PostAdapter(
            onOverflowClick = ::showPostActions,
            onEncourageClick = { post -> viewModel.toggleLike(post.id) },
            onReflectClick = ::showReflectionMessage,
            onShareClick = ::sharePost,
        )
        storyAdapter = ProgressStoryAdapter(::onStoryClick)

        binding.feedList.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = postAdapter
            setHasFixedSize(false)
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }
        binding.progressStoryList.apply {
            layoutManager = LinearLayoutManager(requireContext(), HORIZONTAL, false)
            adapter = storyAdapter
            setHasFixedSize(true)
            (itemAnimator as? SimpleItemAnimator)?.supportsChangeAnimations = false
        }

        binding.swipeRefresh.setOnRefreshListener(viewModel::retry)
        binding.retryButton.setOnClickListener { viewModel.retry() }
        binding.headerNotifications.setOnClickListener {
            Snackbar.make(
                binding.root,
                R.string.no_new_notifications,
                Snackbar.LENGTH_SHORT,
            ).show()
        }
        binding.profileAvatar.setOnClickListener {
            findNavController().navigate(R.id.profileFragment)
        }
        binding.feedPromptCard.setOnClickListener {
            findNavController().navigate(R.id.createPostFragment)
        }
        binding.feedCategoryFilters.setOnCheckedStateChangeListener { group, checkedIds ->
            if (isRenderingFilters) return@setOnCheckedStateChangeListener
            val selectedChip = checkedIds.firstOrNull()
                ?.let { checkedId -> group.findViewById<Chip>(checkedId) }
            selectedCategory = selectedChip?.tag as? String
            submitFilteredPosts()
        }

        bindAuthenticatedUser()
        renderStories(emptyList())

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
                renderStories(emptyList())
                renderCategoryFilters(emptyList())
                postAdapter.submitList(emptyList())
                showDefaultEmptyCopy()
            }
            is HomeFeedUiState.Error -> {
                latestPosts = emptyList()
                renderStories(emptyList())
                renderCategoryFilters(emptyList())
                postAdapter.submitList(emptyList())
                binding.feedErrorMessage.setText(state.messageRes)
            }
            is HomeFeedUiState.Success -> {
                latestPosts = state.posts
                renderStories(state.posts)
                renderCategoryFilters(state.posts)
                submitFilteredPosts()
            }
        }
    }

    private fun submitFilteredPosts() {
        val filteredPosts = latestPosts.filter { post ->
            post.id !in hiddenPostIds &&
                (post.circleName == null || post.circleName !in mutedCircles) &&
                (
                    selectedCategory == null ||
                        post.category.equals(selectedCategory, ignoreCase = true)
                    )
        }
        postAdapter.submitList(filteredPosts)
        binding.feedEmptyContainer.isVisible = filteredPosts.isEmpty()
        binding.swipeRefresh.isVisible = true
        if (filteredPosts.isEmpty() && latestPosts.isNotEmpty()) {
            binding.feedEmptyTitleView.setText(R.string.feed_filter_empty_title)
            binding.feedEmptyMessageView.setText(R.string.feed_filter_empty_message)
        } else {
            showDefaultEmptyCopy()
        }
    }

    private fun bindAuthenticatedUser() {
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        binding.profileAvatar.load(user?.photoUrl) {
            crossfade(true)
            placeholder(R.drawable.bg_avatar_placeholder)
            fallback(R.drawable.bg_avatar_placeholder)
            error(R.drawable.bg_avatar_placeholder)
        }
    }

    private fun renderStories(posts: List<Post>) {
        val user = FomoApplication.firebaseAuthOrNull()?.currentUser
        val currentUserStory = ProgressStory(
            id = user?.uid?.let { "current-user-$it" } ?: "current-user",
            displayName = user?.displayName.orEmpty().ifBlank {
                getString(R.string.you)
            },
            avatarUrl = user?.photoUrl?.toString(),
            isCurrentUser = true,
        )
        val communityStories = posts
            .distinctBy { post -> post.authorName.lowercase() }
            .take(MAX_COMMUNITY_STORIES)
            .map { post ->
                ProgressStory(
                    id = "author-${post.authorName.lowercase()}",
                    displayName = post.authorName,
                    avatarUrl = post.avatarUrl,
                    isCurrentUser = false,
                )
            }
        storyAdapter.submitList(listOf(currentUserStory) + communityStories)
    }

    private fun renderCategoryFilters(posts: List<Post>) {
        val categories = posts
            .map(Post::category)
            .distinctBy { category -> category.lowercase() }
            .sortedBy { category -> category.lowercase() }
        if (categories == renderedCategories) return

        isRenderingFilters = true
        val group = binding.feedCategoryFilters
        if (group.childCount > 1) {
            group.removeViews(1, group.childCount - 1)
        }
        categories.forEach { category ->
            val chip = layoutInflater.inflate(
                R.layout.item_feed_filter_chip,
                group,
                false,
            ) as Chip
            chip.id = View.generateViewId()
            chip.text = category
            chip.tag = category
            group.addView(chip)
        }

        val selectedChip = (0 until group.childCount)
            .map(group::getChildAt)
            .filterIsInstance<Chip>()
            .firstOrNull { chip ->
                (chip.tag as? String)?.equals(selectedCategory, ignoreCase = true) == true
            }
        if (selectedChip == null) {
            selectedCategory = null
            binding.allCategoriesChip.isChecked = true
        } else {
            selectedChip.isChecked = true
        }
        renderedCategories = categories
        isRenderingFilters = false
    }

    private fun onStoryClick(story: ProgressStory) {
        if (story.isCurrentUser) {
            findNavController().navigate(R.id.createPostFragment)
            return
        }

        selectedCategory = null
        binding.allCategoriesChip.isChecked = true
        submitFilteredPosts()
        binding.feedList.post {
            val position = postAdapter.currentList.indexOfFirst { post ->
                post.authorName.equals(story.displayName, ignoreCase = true)
            }
            if (position >= 0) {
                binding.feedList.smoothScrollToPosition(position)
            }
        }
    }

    private fun showDefaultEmptyCopy() {
        binding.feedEmptyTitleView.setText(R.string.feed_empty_title)
        binding.feedEmptyMessageView.setText(R.string.feed_empty_message)
    }

    private fun showReflectionMessage(post: Post) {
        Snackbar.make(
            binding.root,
            getString(R.string.reflection_hint, post.authorName),
            Snackbar.LENGTH_SHORT,
        ).show()
    }

    private fun sharePost(post: Post) {
        val shareText = getString(
            R.string.share_post_text,
            post.authorName,
            post.caption,
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        startActivity(
            Intent.createChooser(
                shareIntent,
                getString(R.string.share_post_chooser_title),
            ),
        )
    }

    private fun showPostActions(post: Post, anchor: View) {
        PopupMenu(requireContext(), anchor).apply {
            menuInflater.inflate(R.menu.menu_post_actions, menu)
            val referenceUri = extractReferenceUri(post.caption)
            menu.findItem(R.id.action_open_reference).isVisible = referenceUri != null
            setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_open_reference -> {
                        referenceUri?.let(::openReference)
                        true
                    }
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

    private fun extractReferenceUri(text: String): Uri? {
        val matcher = Patterns.WEB_URL.matcher(text)
        if (!matcher.find()) return null
        val rawUrl = matcher.group()
            ?.trimEnd('.', ',', ';', ':', ')', ']', '}')
            ?.takeIf(String::isNotEmpty)
            ?: return null
        val normalizedUrl = if (
            rawUrl.startsWith("http://", ignoreCase = true) ||
            rawUrl.startsWith("https://", ignoreCase = true)
        ) {
            rawUrl
        } else {
            "https://$rawUrl"
        }
        return Uri.parse(normalizedUrl)
    }

    private fun openReference(uri: Uri) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
        } catch (_: ActivityNotFoundException) {
            Snackbar.make(
                binding.root,
                R.string.open_reference_error,
                Snackbar.LENGTH_SHORT,
            ).show()
        }
    }

    override fun onDestroyView() {
        binding.feedList.adapter = null
        binding.progressStoryList.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private companion object {
        const val MAX_COMMUNITY_STORIES = 8
    }
}
