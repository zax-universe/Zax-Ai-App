package com.example.aichat.data.local

import androidx.room.Database
import androidx.room.RoomDatabase

/**
 * Kelas utama Room Database
 * Menyimpan semua data chat secara lokal
 */
@Database(
    entities = [
        ChatSessionEntity::class,
        ChatMessageEntity::class,
        ChatFolderEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ChatDatabase : RoomDatabase() {

    abstract fun chatSessionDao(): ChatSessionDao
    abstract fun chatMessageDao(): ChatMessageDao
    abstract fun chatFolderDao(): ChatFolderDao
}
