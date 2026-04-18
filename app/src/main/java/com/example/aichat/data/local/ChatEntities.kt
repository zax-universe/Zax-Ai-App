package com.example.aichat.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

// ============================================================
// ENTITIES (Tabel Database)
// ============================================================

/**
 * Entity untuk menyimpan sesi chat
 * Setiap sesi adalah satu percakapan terpisah
 */
@Entity(tableName = "chat_sessions")
data class ChatSessionEntity(
    @PrimaryKey val sessionId: String,          // UUID unik per sesi
    val title: String,                           // Judul dari pesan pertama (max 30 char)
    val createdAt: Long,                         // Timestamp pembuatan (millis)
    val updatedAt: Long,                         // Timestamp update terakhir
    val isPinned: Boolean = false,               // Pin ke atas daftar
    val isArchived: Boolean = false,             // Arsipkan
    val folderName: String? = null,              // Folder kategori (null = umum)
    val totalTokens: Int = 0                     // Total token yang digunakan
)

/**
 * Entity untuk menyimpan setiap pesan dalam chat
 */
@Entity(
    tableName = "chat_messages",
    foreignKeys = [ForeignKey(
        entity = ChatSessionEntity::class,
        parentColumns = ["sessionId"],
        childColumns = ["sessionId"],
        onDelete = ForeignKey.CASCADE           // Hapus pesan jika sesi dihapus
    )],
    indices = [Index("sessionId")]
)
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,                      // Referensi ke sesi
    val role: String,                           // "user" atau "assistant"
    val content: String,                        // Isi pesan
    val timestamp: Long,                        // Waktu pesan dikirim/diterima
    val cmd: String? = null,                    // Cmd dari AI ("voice", "code", dll)
    val tokenUsed: Int = 0,                     // Token yang digunakan pesan ini
    val isError: Boolean = false                // Tandai jika pesan ini adalah error
)

/**
 * Entity untuk folder/kategori chat
 */
@Entity(tableName = "chat_folders")
data class ChatFolderEntity(
    @PrimaryKey val name: String,               // Nama folder (unik)
    val createdAt: Long,
    val color: String = "#4A90D9"              // Warna folder dalam hex
)

// ============================================================
// DATA ACCESS OBJECTS (DAO)
// ============================================================

/**
 * DAO untuk operasi pada tabel sesi chat
 */
@Dao
interface ChatSessionDao {

    // Ambil semua sesi (tidak diarsipkan), diurutkan: pin dulu, lalu terbaru
    @Query("SELECT * FROM chat_sessions WHERE isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getAllActiveSessions(): Flow<List<ChatSessionEntity>>

    // Ambil sesi yang diarsipkan
    @Query("SELECT * FROM chat_sessions WHERE isArchived = 1 ORDER BY updatedAt DESC")
    fun getArchivedSessions(): Flow<List<ChatSessionEntity>>

    // Ambil sesi berdasarkan folder
    @Query("SELECT * FROM chat_sessions WHERE folderName = :folder AND isArchived = 0 ORDER BY isPinned DESC, updatedAt DESC")
    fun getSessionsByFolder(folder: String): Flow<List<ChatSessionEntity>>

    // Ambil satu sesi berdasarkan ID
    @Query("SELECT * FROM chat_sessions WHERE sessionId = :sessionId")
    suspend fun getSessionById(sessionId: String): ChatSessionEntity?

    // Cari sesi berdasarkan judul
    @Query("SELECT * FROM chat_sessions WHERE title LIKE '%' || :query || '%' ORDER BY updatedAt DESC")
    fun searchSessions(query: String): Flow<List<ChatSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ChatSessionEntity)

    @Update
    suspend fun updateSession(session: ChatSessionEntity)

    // Update judul sesi
    @Query("UPDATE chat_sessions SET title = :title, updatedAt = :updatedAt WHERE sessionId = :sessionId")
    suspend fun updateSessionTitle(sessionId: String, title: String, updatedAt: Long)

    // Update status pin
    @Query("UPDATE chat_sessions SET isPinned = :isPinned WHERE sessionId = :sessionId")
    suspend fun updatePinStatus(sessionId: String, isPinned: Boolean)

    // Update status arsip
    @Query("UPDATE chat_sessions SET isArchived = :isArchived WHERE sessionId = :sessionId")
    suspend fun updateArchiveStatus(sessionId: String, isArchived: Boolean)

    // Hapus sesi
    @Query("DELETE FROM chat_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    // Hapus semua sesi
    @Query("DELETE FROM chat_sessions")
    suspend fun deleteAllSessions()
}

/**
 * DAO untuk operasi pada tabel pesan chat
 */
@Dao
interface ChatMessageDao {

    // Ambil semua pesan dalam satu sesi, diurutkan berdasarkan waktu
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesBySession(sessionId: String): Flow<List<ChatMessageEntity>>

    // Ambil pesan terbaru dalam sesi (untuk judul)
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY timestamp ASC LIMIT 1")
    suspend fun getFirstMessage(sessionId: String): ChatMessageEntity?

    // Cari pesan berdasarkan konten (global search)
    @Query("SELECT * FROM chat_messages WHERE content LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchMessages(query: String): Flow<List<ChatMessageEntity>>

    @Insert
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Update
    suspend fun updateMessage(message: ChatMessageEntity)

    // Hapus satu pesan
    @Query("DELETE FROM chat_messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: Long)

    // Hapus semua pesan dalam sesi
    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesBySession(sessionId: String)

    // Hitung total token yang digunakan dalam sesi
    @Query("SELECT SUM(tokenUsed) FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun getTotalTokensForSession(sessionId: String): Int?
}

/**
 * DAO untuk folder chat
 */
@Dao
interface ChatFolderDao {

    @Query("SELECT * FROM chat_folders ORDER BY name ASC")
    fun getAllFolders(): Flow<List<ChatFolderEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFolder(folder: ChatFolderEntity)

    @Query("DELETE FROM chat_folders WHERE name = :name")
    suspend fun deleteFolder(name: String)
}
