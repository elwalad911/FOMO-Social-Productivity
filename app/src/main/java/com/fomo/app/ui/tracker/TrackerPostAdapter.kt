package com.fomo.app.ui.tracker

import android.text.format.DateUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.fomo.app.data.model.Post
import com.fomo.app.databinding.ItemTrackerPostBinding

class TrackerPostAdapter :
    ListAdapter<Post, TrackerPostAdapter.TrackerPostViewHolder>(PostDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TrackerPostViewHolder {
        return TrackerPostViewHolder(
            ItemTrackerPostBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false,
            ),
        )
    }

    override fun onBindViewHolder(holder: TrackerPostViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class TrackerPostViewHolder(
        private val binding: ItemTrackerPostBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(post: Post) {
            binding.trackerPostCategory.text = post.category
            binding.trackerPostCaption.text = post.caption
            binding.trackerPostTime.text = DateUtils.getRelativeTimeSpanString(
                post.createdAt.time,
                System.currentTimeMillis(),
                DateUtils.MINUTE_IN_MILLIS,
                DateUtils.FORMAT_ABBREV_RELATIVE,
            )
            binding.trackerPostMilestone.isVisible = !post.milestoneText.isNullOrBlank()
            binding.trackerPostMilestone.text = post.milestoneText.orEmpty()
        }
    }

    private object PostDiffCallback : DiffUtil.ItemCallback<Post>() {
        override fun areItemsTheSame(oldItem: Post, newItem: Post) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Post, newItem: Post) = oldItem == newItem
    }
}
