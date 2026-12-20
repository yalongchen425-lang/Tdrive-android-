package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val colorHex: Long,
    val iconKey: String,
    val isSystem: Boolean = false,
    val sortOrder: Int = 100,
    val createdAt: Long = System.currentTimeMillis()
)
