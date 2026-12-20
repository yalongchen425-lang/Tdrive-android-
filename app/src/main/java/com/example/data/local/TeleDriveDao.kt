package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TeleDriveDao {
    // Categories
    @Query("SELECT * FROM categories ORDER BY isSystem DESC, sortOrder ASC, createdAt ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isSystem DESC, sortOrder ASC, createdAt ASC")
    suspend fun getCategoriesOnce(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCategory(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCategoriesIgnore(categories: List<CategoryEntity>)

    @Update
    suspend fun updateCategory(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id AND isSystem = 0")
    suspend fun deleteCustomCategory(id: String)

    // Files
    @Query("SELECT * FROM files WHERE isTrashed = 0 ORDER BY createdAt DESC")
    fun observeActiveFiles(): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isTrashed = 0 ORDER BY createdAt DESC")
    suspend fun getActiveFilesOnce(): List<FileEntity>

    @Query("SELECT * FROM files WHERE isTrashed = 1 ORDER BY trashedAt DESC")
    fun observeTrashedFiles(): Flow<List<FileEntity>>

    @Query("SELECT * FROM files WHERE isTrashed = 1")
    suspend fun getTrashedFilesOnce(): List<FileEntity>

    @Query("SELECT * FROM files WHERE id = :id LIMIT 1")
    suspend fun getFileById(id: String): FileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFile(file: FileEntity)

    @Update
    suspend fun updateFile(file: FileEntity)

    @Query("UPDATE files SET isStarred = :starred, updatedAt = :now WHERE id = :id")
    suspend fun setStarred(id: String, starred: Boolean, now: Long = System.currentTimeMillis())

    @Query("UPDATE files SET name = :newName, extension = :newExt, updatedAt = :now WHERE id = :id")
    suspend fun renameFile(id: String, newName: String, newExt: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE files SET categoryId = :categoryId, updatedAt = :now WHERE id = :id")
    suspend fun moveFileCategory(id: String, categoryId: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE files SET categoryId = :targetCategoryId, updatedAt = :now WHERE categoryId = :sourceCategoryId")
    suspend fun reassignCategory(sourceCategoryId: String, targetCategoryId: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE files SET isTrashed = 1, trashedAt = :now, updatedAt = :now WHERE id = :id")
    suspend fun moveToTrash(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE files SET isTrashed = 0, trashedAt = NULL, updatedAt = :now WHERE id = :id")
    suspend fun restoreFromTrash(id: String, now: Long = System.currentTimeMillis())

    @Query("UPDATE files SET isTrashed = 0, trashedAt = NULL, updatedAt = :now WHERE isTrashed = 1")
    suspend fun restoreAllFromTrash(now: Long = System.currentTimeMillis())

    @Query("DELETE FROM files WHERE id = :id")
    suspend fun deleteFilePermanently(id: String)

    @Query("DELETE FROM files WHERE isTrashed = 1")
    suspend fun emptyTrashRows()
}
