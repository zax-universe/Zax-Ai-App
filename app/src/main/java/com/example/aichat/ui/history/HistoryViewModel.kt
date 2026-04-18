package com.example.aichat.ui.history

import android.view.*
import android.widget.ImageButton
import android.widget.TextView
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.aichat.R
import com.example.aichat.data.local.ChatSessionEntity
import com.example.aichat.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

// ============================================================
// HISTORY VIEW MODEL
// ============================================================

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val chatRepository: ChatRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")

    val sessions: Flow<List<ChatSessionEntity>> = _searchQuery
        .debounce(300)
        .flatMapLatest { query ->
            if (query.isBlank()) {
                chatRepository.getAllActiveSessions()
            } else {
                chatRepository.searchSessions(query)
            }
        }

    fun search(query: String) {
        _searchQuery.value = query
    }

    fun togglePin(sessionId: String, isPinned: Boolean) {
        viewModelScope.launch {
            chatRepository.togglePinSession(sessionId, isPinned)
        }
    }

    fun toggleArchive(sessionId: String, isArchived: Boolean) {
        viewModelScope.launch {
            chatRepository.toggleArchiveSession(sessionId, isArchived)
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            chatRepository.deleteSession(sessionId)
        }
    }

    fun deleteAllSessions() {
        viewModelScope.launch {
            chatRepository.deleteAllSessions()
        }
    }
}

// ============================================================
// HISTORY ADAPTER
// ============================================================

class HistoryAdapter(
    private val onSessionClick: (ChatSessionEntity) -> Unit,
    private val onPinClick: (ChatSessionEntity) -> Unit,
    private val onArchiveClick: (ChatSessionEntity) -> Unit,
    private val onDeleteClick: (ChatSessionEntity) -> Unit
) : ListAdapter<ChatSessionEntity, HistoryAdapter.SessionViewHolder>(DiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SessionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_session, parent, false)
        return SessionViewHolder(view)
    }

    override fun onBindViewHolder(holder: SessionViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class SessionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvSessionTitle)
        private val tvDate: TextView = itemView.findViewById(R.id.tvSessionDate)
        private val tvPinIndicator: TextView = itemView.findViewById(R.id.tvPinIndicator)
        private val btnPin: ImageButton = itemView.findViewById(R.id.btnPin)
        private val btnArchive: ImageButton = itemView.findViewById(R.id.btnArchive)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteSession)

        fun bind(session: ChatSessionEntity) {
            tvTitle.text = session.title
            tvDate.text = formatDate(session.updatedAt)

            // Indikator pin
            tvPinIndicator.visibility = if (session.isPinned) View.VISIBLE else View.GONE

            // Ikon tombol pin sesuai status
            btnPin.setImageResource(
                if (session.isPinned) R.drawable.ic_pin_active else R.drawable.ic_pin
            )

            itemView.setOnClickListener { onSessionClick(session) }
            btnPin.setOnClickListener { onPinClick(session) }
            btnArchive.setOnClickListener { onArchiveClick(session) }
            btnDelete.setOnClickListener { onDeleteClick(session) }
        }

        private fun formatDate(timestamp: Long): String {
            val now = System.currentTimeMillis()
            val diff = now - timestamp
            return when {
                diff < 60_000 -> "Baru saja"
                diff < 3_600_000 -> "${diff / 60_000} menit lalu"
                diff < 86_400_000 -> "${diff / 3_600_000} jam lalu"
                else -> SimpleDateFormat("dd MMM yyyy", Locale("id")).format(Date(timestamp))
            }
        }
    }

    class DiffCallback : DiffUtil.ItemCallback<ChatSessionEntity>() {
        override fun areItemsTheSame(old: ChatSessionEntity, new: ChatSessionEntity) =
            old.sessionId == new.sessionId
        override fun areContentsTheSame(old: ChatSessionEntity, new: ChatSessionEntity) =
            old == new
    }
}
