package com.fomo.app.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.fomo.app.R
import com.fomo.app.databinding.ItemProgressStoryBinding

data class ProgressStory(
    val id: String,
    val displayName: String,
    val avatarUrl: String?,
    val isCurrentUser: Boolean,
)

class ProgressStoryAdapter(
    private val onStoryClick: (ProgressStory) -> Unit,
) : ListAdapter<ProgressStory, ProgressStoryAdapter.StoryViewHolder>(StoryDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): StoryViewHolder {
        val binding = ItemProgressStoryBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return StoryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: StoryViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class StoryViewHolder(
        private val binding: ItemProgressStoryBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(story: ProgressStory) {
            val context = binding.root.context
            binding.storyName.text = if (story.isCurrentUser) {
                context.getString(R.string.your_progress)
            } else {
                story.displayName.substringBefore(' ').take(14)
            }
            binding.storyAvatar.contentDescription = if (story.isCurrentUser) {
                context.getString(R.string.your_progress_content_description)
            } else {
                context.getString(R.string.progress_story_content_description, story.displayName)
            }
            binding.storyAvatar.load(story.avatarUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_avatar_placeholder)
                fallback(R.drawable.bg_avatar_placeholder)
                error(R.drawable.bg_avatar_placeholder)
            }
            binding.addProgressBadge.visibility = if (story.isCurrentUser) {
                android.view.View.VISIBLE
            } else {
                android.view.View.GONE
            }
            binding.root.setOnClickListener { onStoryClick(story) }
        }
    }

    private object StoryDiffCallback : DiffUtil.ItemCallback<ProgressStory>() {
        override fun areItemsTheSame(oldItem: ProgressStory, newItem: ProgressStory): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ProgressStory, newItem: ProgressStory): Boolean {
            return oldItem == newItem
        }
    }
}
