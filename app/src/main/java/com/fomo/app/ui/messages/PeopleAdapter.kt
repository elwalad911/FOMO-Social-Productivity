package com.fomo.app.ui.messages

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.fomo.app.R
import com.fomo.app.data.model.UserProfile
import com.fomo.app.databinding.ItemDirectMessagePersonBinding

class PeopleAdapter(
    private val onClick: (UserProfile) -> Unit,
) : ListAdapter<UserProfile, PeopleAdapter.PersonViewHolder>(UserDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PersonViewHolder {
        return PersonViewHolder(
            ItemDirectMessagePersonBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false,
            ),
        )
    }

    override fun onBindViewHolder(holder: PersonViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class PersonViewHolder(
        private val binding: ItemDirectMessagePersonBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(profile: UserProfile) {
            val context = binding.root.context
            binding.personName.text = profile.displayName
            binding.personHandle.text = context.getString(
                R.string.author_handle_format,
                profile.handle,
            )
            binding.personBio.text = profile.bio ?: context.getString(R.string.direct_message_default_bio)
            binding.personAvatar.contentDescription = context.getString(
                R.string.avatar_content_description,
                profile.displayName,
            )
            binding.personAvatar.load(profile.avatarUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_avatar_placeholder)
                fallback(R.drawable.bg_avatar_placeholder)
                error(R.drawable.bg_avatar_placeholder)
            }
            binding.root.setOnClickListener { onClick(profile) }
        }
    }

    private object UserDiffCallback : DiffUtil.ItemCallback<UserProfile>() {
        override fun areItemsTheSame(oldItem: UserProfile, newItem: UserProfile): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: UserProfile, newItem: UserProfile): Boolean {
            return oldItem == newItem
        }
    }
}
