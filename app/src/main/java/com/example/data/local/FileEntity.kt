package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "files")
data class FileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val originalName: String,
    val extension: String,
    val mimeType: String,
    val sizeBytes: Long,
    val categoryId: String,
    val localPath: String,
    val telegramFileId: String? = null,
    val telegramMessageId: Long? = null,
    val telegramChatId: String? = null,
    val isSyncedToTelegram: Boolean = false,
    val isStarred: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
