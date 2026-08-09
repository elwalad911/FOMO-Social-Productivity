package com.fomo.app.ui.circles

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.fomo.app.R
import com.fomo.app.data.model.ChatMessage
import com.fomo.app.databinding.ItemCircleMessageBinding
import java.text.DateFormat

class CircleMessageAdapter(
    private val currentUserId: String?,
    private val onProfileClick: (ChatMessage) -> Unit,
) : ListAdapter<ChatMessage, CircleMessageAdapter.MessageViewHolder>(MessageDiffCallback) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        return MessageViewHolder(
            ItemCircleMessageBinding.inflate(
                LayoutInflater.from(parent.context),
                parent,
                false,
            ),
        )
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MessageViewHolder(
        private val binding: ItemCircleMessageBinding,
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(message: ChatMessage) {
            val context = binding.root.context
            val isCurrentUser = message.senderId == currentUserId
            binding.messageRoot.gravity = if (isCurrentUser) Gravity.END else Gravity.START
            binding.messageAvatar.isVisible = !isCurrentUser
            binding.messageSender.isVisible = !isCurrentUser
            binding.messageSender.text = message.senderName
            binding.messageBody.text = message.body
            binding.messageTime.text = DateFormat.getTimeInstance(DateFormat.SHORT)
                .format(message.createdAt)
            binding.messageCard.setCardBackgroundColor(
                ContextCompat.getColor(
                    context,
                    if (isCurrentUser) R.color.fomo_mint_soft else R.color.fomo_surface_elevated,
                ),
            )

            binding.messageAvatar.contentDescription = context.getString(
                R.string.avatar_content_description,
                message.senderName,
            )
            binding.messageAvatar.load(message.senderAvatarUrl) {
                crossfade(true)
                placeholder(R.drawable.bg_avatar_placeholder)
                fallback(R.drawable.bg_avatar_placeholder)
                error(R.drawable.bg_avatar_placeholder)
            }
            binding.messageAvatar.setOnClickListener { onProfileClick(message) }
            binding.messageCard.setOnLongClickListener {
                onProfileClick(message)
                true
            }
        }
    }

    private object MessageDiffCallback : DiffUtil.ItemCallback<ChatMessage>() {
        override fun areItemsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem.id == newItem.id
        }

        override fun areContentsTheSame(oldItem: ChatMessage, newItem: ChatMessage): Boolean {
            return oldItem == newItem
        }
    }
}
