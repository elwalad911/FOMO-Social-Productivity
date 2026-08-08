package com.fomo.app.ui.explore

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.fomo.app.R
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.ItemExplorePostBinding

class ExplorePostAdapter(
    private val onPostClick: (Post) -> Unit,
) : ListAdapter<Post, ExplorePostAdapter.ExplorePostViewHolder>(PostDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExplorePostViewHolder {
        return ExplorePostViewHolder(
            ItemExplorePostBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false,
            ),
        )
    }

    override fun onBindViewHolder(holder: ExplorePostViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class ExplorePostViewHolder(
        private val binding: ItemExplorePostBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(post: Post) {
            val hasImage = !post.imageUrl.isNullOrBlank()
            binding.explorePostImage.isVisible = hasImage
            binding.explorePlaceholder.isVisible = !hasImage
            binding.exploreCategory.text = post.category
            binding.exploreCaption.text = post.caption
            binding.exploreAuthor.text = post.authorName

            if (hasImage) {
                binding.explorePostImage.contentDescription = binding.root.context.getString(
                    R.string.post_image_content_description,
                    post.authorName,
                )
                binding.explorePostImage.load(post.imageUrl) {
                    crossfade(true)
                    placeholder(R.drawable.bg_media_placeholder)
                    error(R.drawable.bg_media_placeholder)
                }
            } else {
                binding.explorePostImage.setImageDrawable(null)
            }
            binding.root.setOnClickListener { onPostClick(post) }
        }
    }

    private object PostDiffCallback : DiffUtil.ItemCallback<Post>() {
        override fun areItemsTheSame(oldItem: Post, newItem: Post) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Post, newItem: Post) = oldItem == newItem
    }
}
