package com.fomo.app.ui.home

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isGone
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.ItemPostBinding

class PostAdapter(
    private val onOverflowClick: (Post, android.view.View) -> Unit,
) : ListAdapter<Post, PostAdapter.PostViewHolder>(PostDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val binding = ItemPostBinding.inflate(
            LayoutInflater.from(parent.context),
            parent,
            false,
        )
        return PostViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PostViewHolder(
        private val binding: ItemPostBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(post: Post) {
            val context = binding.root.context

            binding.authorName.text = post.authorName
            binding.postContext.text = when {
                !post.circleName.isNullOrBlank() -> post.circleName
                !post.authorHandle.isNullOrBlank() ->
                    context.getString(R.string.author_handle_format, post.authorHandle)
                else -> context.getString(R.string.community_member)
            }
            binding.postTimestamp.text = DateUtils.getRelativeTimeSpanString(
                post.createdAt.time,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
            )
            binding.categoryChip.text = post.category
            binding.postCaption.text = post.caption

            binding.authorAvatar.contentDescription = context.getString(
                R.string.avatar_content_description,
                post.authorName,
            )
            binding.authorAvatar.load(post.avatarUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_avatar_placeholder)
                fallback(R.drawable.bg_avatar_placeholder)
                error(R.drawable.bg_avatar_placeholder)
            }

            val imageUrl = post.imageUrl
            binding.postMedia.isGone = imageUrl.isNullOrBlank()
            if (!imageUrl.isNullOrBlank()) {
                binding.postMedia.contentDescription = context.getString(
                    R.string.post_image_content_description,
                    post.authorName,
                )
                binding.postMedia.load(imageUrl) {
                    crossfade(true)
                    placeholder(R.drawable.bg_media_placeholder)
                    error(R.drawable.bg_media_placeholder)
                }
            } else {
                binding.postMedia.setImageDrawable(null)
                binding.postMedia.contentDescription = null
            }

            val milestone = post.milestoneText
            binding.milestoneContainer.isVisible = !milestone.isNullOrBlank()
            binding.milestoneText.text = milestone.orEmpty()

            binding.postOverflow.setOnClickListener { view ->
                onOverflowClick(post, view)
            }
        }
    }

    private object PostDiffCallback : DiffUtil.ItemCallback<Post>() {
        override fun areItemsTheSame(oldItem: Post, newItem: Post): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: Post, newItem: Post): Boolean {
            return oldItem == newItem
        }
    }
}
