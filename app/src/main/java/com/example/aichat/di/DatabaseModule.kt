package com.example.aichat.di

import android.content.Context
import androidx.room.Room
import com.example.aichat.data.local.ChatDatabase
import com.example.aichat.data.local.ChatFolderDao
import com.example.aichat.data.local.ChatMessageDao
import com.example.aichat.data.local.ChatSessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * Modul Hilt untuk menyediakan dependensi database
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    /**
     * Menyediakan instance Room Database
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ChatDatabase {
        return Room.databaseBuilder(
            context,
            ChatDatabase::class.java,
            "aichat_database"
        ).fallbackToDestructiveMigration() // Reset database jika versi berubah
            .build()
    }

    @Provides
    fun provideChatSessionDao(database: ChatDatabase): ChatSessionDao {
        return database.chatSessionDao()
    }

    @Provides
    fun provideChatMessageDao(database: ChatDatabase): ChatMessageDao {
        return database.chatMessageDao()
    }

    @Provides
    fun provideChatFolderDao(database: ChatDatabase): ChatFolderDao {
        return database.chatFolderDao()
    }
}
