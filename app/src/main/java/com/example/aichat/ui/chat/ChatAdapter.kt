package com.example.aichat.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.method.ScrollingMovementMethod
import android.view.*
import android.widget.*
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.aichat.R
import com.example.aichat.data.local.ChatMessageEntity
import com.example.aichat.utils.MarkdownHelper

/**
 * Adapter RecyclerView untuk menampilkan pesan-pesan chat
 * Mendukung dua tipe view: pesan user (kanan) dan pesan AI (kiri)
 */
class ChatAdapter(
    private val markdownHelper: MarkdownHelper,
    private val onDeleteMessage: (Long) -> Unit,
    private val onRegenerateMessage: () -> Unit,
    private val onSpeakMessage: (String) -> Unit
) : ListAdapter<ChatMessageEntity, RecyclerView.ViewHolder>(DiffCallback()) {

    companion object {
        private const val VIEW_TYPE_USER = 1
        private const val VIEW_TYPE_ASSISTANT = 2
    }

    // Teks streaming yang sedang ditampilkan (sebelum tersimpan ke DB)
    var streamingText: String = ""
    var isStreaming: Boolean = false

    override fun getItemViewType(position: Int): Int {
        return if (getItem(position).role == "user") VIEW_TYPE_USER else VIEW_TYPE_ASSISTANT
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_USER -> {
                val view = inflater.inflate(R.layout.item_message_user, parent, false)
                UserMessageViewHolder(view)
            }
            else -> {
                val view = inflater.inflate(R.layout.item_message_assistant, parent, false)
                AssistantMessageViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val message = getItem(position)
        val isLastItem = position == itemCount - 1

        when (holder) {
            is UserMessageViewHolder -> holder.bind(message)
            is AssistantMessageViewHolder -> {
                // Jika item terakhir dan sedang streaming, tampilkan teks streaming
                if (isLastItem && isStreaming && streamingText.isNotEmpty()) {
                    holder.bind(message, streamingText, true)
                } else {
                    holder.bind(message, message.content, false)
                }
            }
        }
    }

    // ============================================================
    // USER MESSAGE VIEW HOLDER
    // ============================================================
    inner class UserMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMessage: TextView = itemView.findViewById(R.id.tvUserMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvUserTime)
        private val cardBubble: CardView = itemView.findViewById(R.id.cardUserBubble)

        fun bind(message: ChatMessageEntity) {
            tvMessage.text = message.content
            tvTime.text = formatTime(message.timestamp)

            // Long press untuk popup menu
            cardBubble.setOnLongClickListener {
                showUserMessageMenu(itemView.context, message)
                true
            }
        }

        private fun showUserMessageMenu(context: Context, message: ChatMessageEntity) {
            val popup = PopupMenu(context, itemView)
            popup.menuInflater.inflate(R.menu.menu_message_user, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_copy -> {
                        copyToClipboard(context, message.content)
                        true
                    }
                    R.id.action_delete -> {
                        onDeleteMessage(message.id)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    // ============================================================
    // ASSISTANT MESSAGE VIEW HOLDER
    // ============================================================
    inner class AssistantMessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvMessage: TextView = itemView.findViewById(R.id.tvAssistantMessage)
        private val tvTime: TextView = itemView.findViewById(R.id.tvAssistantTime)
        private val cardBubble: CardView = itemView.findViewById(R.id.cardAssistantBubble)
        private val tvCursor: TextView = itemView.findViewById(R.id.tvStreamingCursor)
        private val btnRegenerate: ImageButton = itemView.findViewById(R.id.btnRegenerate)
        private val btnSpeak: ImageButton = itemView.findViewById(R.id.btnSpeak)
        private val tvTokenCount: TextView = itemView.findViewById(R.id.tvTokenCount)

        fun bind(message: ChatMessageEntity, displayText: String, streaming: Boolean) {
            // Render markdown
            if (displayText.isNotEmpty()) {
                markdownHelper.render(tvMessage, displayText)
            } else {
                tvMessage.text = ""
            }

            tvTime.text = formatTime(message.timestamp)

            // Tampilkan cursor saat streaming
            tvCursor.visibility = if (streaming) View.VISIBLE else View.GONE

            // Token count
            if (message.tokenUsed > 0) {
                tvTokenCount.visibility = View.VISIBLE
                tvTokenCount.text = "${message.tokenUsed} token"
            } else {
                tvTokenCount.visibility = View.GONE
            }

            // Tombol regenerate
            btnRegenerate.setOnClickListener { onRegenerateMessage() }

            // Tombol TTS
            btnSpeak.setOnClickListener { onSpeakMessage(message.content) }

            // Long press untuk popup menu
            cardBubble.setOnLongClickListener {
                showAssistantMessageMenu(itemView.context, message)
                true
            }
        }

        private fun showAssistantMessageMenu(context: Context, message: ChatMessageEntity) {
            val popup = PopupMenu(context, itemView)
            popup.menuInflater.inflate(R.menu.menu_message_assistant, popup.menu)
            popup.setOnMenuItemClickListener { item ->
                when (item.itemId) {
                    R.id.action_copy -> {
                        copyToClipboard(context, message.content)
                        true
                    }
                    R.id.action_copy_code -> {
                        val codes = markdownHelper.extractCodeBlocks(message.content)
                        if (codes.isNotEmpty()) {
                            copyToClipboard(context, codes.first().second)
                        }
                        true
                    }
                    R.id.action_delete -> {
                        onDeleteMessage(message.id)
                        true
                    }
                    R.id.action_speak -> {
                        onSpeakMessage(message.content)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
        }
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText("chat", text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "Tersalin!", Toast.LENGTH_SHORT).show()
    }

    private fun formatTime(timestamp: Long): String {
        val sdf = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        return sdf.format(java.util.Date(timestamp))
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatMessageEntity>() {
        override fun areItemsTheSame(old: ChatMessageEntity, new: ChatMessageEntity) = old.id == new.id
        override fun areContentsTheSame(old: ChatMessageEntity, new: ChatMessageEntity) = old == new
    }
}
