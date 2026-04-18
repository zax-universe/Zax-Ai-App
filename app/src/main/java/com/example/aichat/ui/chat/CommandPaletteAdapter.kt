package com.example.aichat.ui.chat

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.aichat.R

/**
 * Data class untuk setiap command di command palette
 */
data class CommandItem(
    val command: String,       // Contoh: "/reset"
    val description: String    // Contoh: "Reset sesi chat"
)

/**
 * Adapter untuk daftar slash commands
 * Muncul saat user mengetik "/" di input field
 */
class CommandPaletteAdapter(
    private val onCommandSelected: (CommandItem) -> Unit
) : RecyclerView.Adapter<CommandPaletteAdapter.CommandViewHolder>() {

    companion object {
        // Daftar semua command yang tersedia
        val ALL_COMMANDS = listOf(
            CommandItem("/reset", "Reset sesi dan konteks AI"),
            CommandItem("/clear", "Hapus semua pesan di layar"),
            CommandItem("/voice", "Toggle TTS on/off"),
            CommandItem("/export", "Ekspor percakapan"),
            CommandItem("/incognito", "Toggle mode incognito"),
            CommandItem("/key", "Lihat status API Key"),
            CommandItem("/new", "Mulai sesi chat baru")
        )
    }

    private var filteredCommands = ALL_COMMANDS.toMutableList()

    /**
     * Filter command berdasarkan teks yang diketik
     */
    fun filter(query: String) {
        filteredCommands = if (query.isEmpty() || query == "/") {
            ALL_COMMANDS.toMutableList()
        } else {
            ALL_COMMANDS.filter {
                it.command.contains(query, ignoreCase = true) ||
                it.description.contains(query, ignoreCase = true)
            }.toMutableList()
        }
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CommandViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_command_palette, parent, false)
        return CommandViewHolder(view)
    }

    override fun onBindViewHolder(holder: CommandViewHolder, position: Int) {
        holder.bind(filteredCommands[position])
    }

    override fun getItemCount() = filteredCommands.size

    inner class CommandViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCommand: TextView = itemView.findViewById(R.id.tvCommand)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvCommandDescription)

        fun bind(item: CommandItem) {
            tvCommand.text = item.command
            tvDescription.text = item.description
            itemView.setOnClickListener { onCommandSelected(item) }
        }
    }
}
