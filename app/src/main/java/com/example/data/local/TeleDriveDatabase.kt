package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.SystemCategoryIds
import com.example.ui.theme.CategoryPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@Database(
    entities = [CategoryEntity::class, FileEntity::class],
    version = 1,
    exportSchema = false
)
abstract class TeleDriveDatabase : RoomDatabase() {
    abstract fun dao(): TeleDriveDao

    companion object {
        @Volatile
        private var INSTANCE: TeleDriveDatabase? = null

        val defaultCategories: List<CategoryEntity> = listOf(
            CategoryEntity(
                id = SystemCategoryIds.DOC,
                name = "文件",
                colorHex = CategoryPalette.DOC,
                iconKey = "doc",
                isSystem = true,
                sortOrder = 0
            ),
            CategoryEntity(
                id = SystemCategoryIds.IMAGE,
                name = "圖片",
                colorHex = CategoryPalette.IMAGE,
                iconKey = "image",
                isSystem = true,
                sortOrder = 1
            ),
            CategoryEntity(
                id = SystemCategoryIds.VIDEO,
                name = "影片",
                colorHex = CategoryPalette.VIDEO,
                iconKey = "video",
                isSystem = true,
                sortOrder = 2
            ),
            CategoryEntity(
                id = SystemCategoryIds.AUDIO,
                name = "音樂",
                colorHex = CategoryPalette.AUDIO,
                iconKey = "audio",
                isSystem = true,
                sortOrder = 3
            ),
            CategoryEntity(
                id = SystemCategoryIds.ARCHIVE,
                name = "壓縮檔",
                colorHex = CategoryPalette.ARCHIVE,
                iconKey = "archive",
                isSystem = true,
                sortOrder = 4
            ),
            CategoryEntity(
                id = SystemCategoryIds.OTHER,
                name = "其他",
                colorHex = CategoryPalette.OTHER,
                iconKey = "other",
                isSystem = true,
                sortOrder = 5
            )
        )

        fun getInstance(context: Context): TeleDriveDatabase {
            return INSTANCE ?: synchronized(this) {
                val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
                Room.databaseBuilder(
                    context.applicationContext,
                    TeleDriveDatabase::class.java,
                    "teledrive.db"
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            scope.launch {
                                INSTANCE?.dao()?.insertCategoriesIgnore(defaultCategories)
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            scope.launch {
                                INSTANCE?.dao()?.insertCategoriesIgnore(defaultCategories)
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
