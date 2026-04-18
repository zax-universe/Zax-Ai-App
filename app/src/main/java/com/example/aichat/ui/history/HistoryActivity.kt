package com.example.aichat.ui.history

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.aichat.databinding.ActivityHistoryBinding
import com.example.aichat.ui.chat.ChatActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Activity untuk menampilkan history semua sesi chat
 */
@AndroidEntryPoint
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val viewModel: HistoryViewModel by viewModels()
    private lateinit var historyAdapter: HistoryAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSearch()
        observeViewModel()
    }

    private fun setupToolbar() {
        binding.btnBack.setOnClickListener { finish() }

        binding.btnDeleteAll.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Hapus Semua Chat")
                .setMessage("Semua riwayat chat akan dihapus permanen. Lanjutkan?")
                .setPositiveButton("Hapus") { _, _ ->
                    viewModel.deleteAllSessions()
                    Toast.makeText(this, "Semua chat dihapus", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("Batal", null)
                .show()
        }
    }

    private fun setupRecyclerView() {
        historyAdapter = HistoryAdapter(
            onSessionClick = { session ->
                val intent = Intent(this, ChatActivity::class.java).apply {
                    putExtra("session_id", session.sessionId)
                }
                startActivity(intent)
                finish()
            },
            onPinClick = { session ->
                viewModel.togglePin(session.sessionId, !session.isPinned)
            },
            onArchiveClick = { session ->
                viewModel.toggleArchive(session.sessionId, !session.isArchived)
                Toast.makeText(this,
                    if (!session.isArchived) "Chat diarsipkan" else "Chat dipulihkan",
                    Toast.LENGTH_SHORT).show()
            },
            onDeleteClick = { session ->
                AlertDialog.Builder(this)
                    .setTitle("Hapus Chat")
                    .setMessage("Chat '${session.title}' akan dihapus permanen.")
                    .setPositiveButton("Hapus") { _, _ -> viewModel.deleteSession(session.sessionId) }
                    .setNegativeButton("Batal", null)
                    .show()
            }
        )

        binding.rvHistory.apply {
            adapter = historyAdapter
            layoutManager = LinearLayoutManager(this@HistoryActivity)
        }
    }

    private fun setupSearch() {
        binding.etSearch.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                viewModel.search(s?.toString() ?: "")
            }
        })
    }

    private fun observeViewModel() {
        lifecycleScope.launch {
            viewModel.sessions.collectLatest { sessions ->
                historyAdapter.submitList(sessions)
                binding.tvEmpty.visibility = if (sessions.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }
}
