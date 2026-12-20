package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.data.local.CategoryEntity
import com.example.data.local.FileEntity
import com.example.data.local.SettingsStore
import com.example.data.local.TeleDriveDao
import com.example.data.model.AppLanguage
import com.example.data.model.DesignLanguage
import com.example.data.model.SortField
import com.example.data.model.SystemCategoryIds
import com.example.data.model.TelegramConfig
import com.example.data.model.ThemeMode
import com.example.data.model.ViewMode
import com.example.data.remote.TelegramApiService
import com.example.data.util.FileUtils
import com.example.widget.TeleDriveWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class UploadResult(
    val file: FileEntity?,
    val syncedToTelegram: Boolean,
    val errorMessage: String? = null
)

class DriveRepository(
    private val context: Context,
    private val dao: TeleDriveDao,
    private val settingsStore: SettingsStore,
    private val telegramApi: TelegramApiService
) {
    private val vaultDir: File = File(context.filesDir, "vault").apply { mkdirs() }

    val categories: Flow<List<CategoryEntity>> = dao.observeCategories()
    val activeFiles: Flow<List<FileEntity>> = dao.observeActiveFiles()
    val trashedFiles: Flow<List<FileEntity>> = dao.observeTrashedFiles()
    val config: Flow<TelegramConfig> = settingsStore.configFlow

    suspend fun getConfigOnce(): TelegramConfig = settingsStore.getConfigOnce()

    suspend fun verifyAndSaveTelegram(
        botToken: String,
        chatId: String,
        customApiBaseUrl: String
    ): Result<Pair<String, String>> {
        val cleanBase = customApiBaseUrl.trim().trimEnd('/')
        val meResult = telegramApi.getMe(cleanBase, botToken)
        if (meResult.isFailure) return Result.failure(meResult.exceptionOrNull()!!)
        val botUser = meResult.getOrThrow()
        val botLabel = botUser.username?.let { "@$it" } ?: botUser.firstName

        val chatResult = telegramApi.getChat(cleanBase, botToken, chatId)
        if (chatResult.isFailure) return Result.failure(chatResult.exceptionOrNull()!!)
        val chat = chatResult.getOrThrow()
        val chatLabel = chat.title ?: chat.username?.let { "@$it" } ?: chat.firstName ?: chatId.trim()

        settingsStore.saveTelegramConnection(
            botToken = botToken,
            chatId = chatId,
            customApiBaseUrl = cleanBase,
            botUsername = botLabel,
            chatTitle = chatLabel
        )
        return Result.success(botLabel to chatLabel)
    }

    suspend fun disconnectTelegram() {
        settingsStore.clearTelegramConnection()
    }

    suspend fun updateQuotaGb(gb: Long) {
        settingsStore.updateQuotaGb(gb)
        refreshWidget()
    }

    suspend fun updateUnlimitedQuota(unlimited: Boolean) {
        settingsStore.updateUnlimitedQuota(unlimited)
        refreshWidget()
    }

    suspend fun updateThemeMode(mode: ThemeMode) = settingsStore.updateThemeMode(mode)
    suspend fun updateViewMode(mode: ViewMode) = settingsStore.updateViewMode(mode)
    suspend fun updateSort(field: SortField, ascending: Boolean) = settingsStore.updateSort(field, ascending)
    suspend fun updateAppLanguage(lang: AppLanguage) = settingsStore.updateAppLanguage(lang)
    suspend fun updateDesignLanguage(design: DesignLanguage) = settingsStore.updateDesignLanguage(design)

    suspend fun uploadFromUri(
        uri: Uri,
        targetCategoryId: String? = null,
        onProgress: (String, Float) -> Unit
    ): UploadResult = withContext(Dispatchers.IO) {
        val cfg = settingsStore.getConfigOnce()
        val (displayName, mimeType, reportedSize) = FileUtils.resolveUriMetadata(context, uri)
        val ext = FileUtils.extractExtension(displayName)

        if (reportedSize > cfg.maxUploadBytes) {
            return@withContext UploadResult(
                file = null,
                syncedToTelegram = false,
                errorMessage = "「$displayName」(${FileUtils.formatBytes(reportedSize)}) 超過單檔上限 ${cfg.maxUploadLabel}"
            )
        }

        val fileId = UUID.randomUUID().toString()
        val safeDiskName = if (ext.isNotEmpty()) "$fileId.$ext" else fileId
        val localFile = File(vaultDir, safeDiskName)

        try {
            onProgress(displayName, 0.05f)
            var copiedBytes = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(localFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read: Int
                    while (input.read(buffer).also { read = it } != -1) {
                        copiedBytes += read
                        if (copiedBytes > cfg.maxUploadBytes) {
                            localFile.delete()
                            return@withContext UploadResult(
                                file = null,
                                syncedToTelegram = false,
                                errorMessage = "「$displayName」超過單檔上限 ${cfg.maxUploadLabel}"
                            )
                        }
                        output.write(buffer, 0, read)
                    }
                }
            } ?: return@withContext UploadResult(
                file = null,
                syncedToTelegram = false,
                errorMessage = "無法讀取檔案「$displayName」"
            )

            val finalSize = localFile.length().coerceAtLeast(copiedBytes)
            val categoryId = targetCategoryId ?: FileUtils.classifyCategory(mimeType, displayName)

            var tgFileId: String? = null
            var tgMessageId: Long? = null
            var tgChatId: String? = null
            var synced = false
            var syncWarning: String? = null

            if (cfg.isConnected) {
                onProgress(displayName, 0.25f)
                val uploadRes = telegramApi.uploadDocument(
                    baseUrl = cfg.effectiveBaseUrl,
                    token = cfg.botToken,
                    chatId = cfg.chatId,
                    file = localFile,
                    displayName = displayName,
                    mimeType = mimeType,
                    caption = "📁 $displayName (${FileUtils.formatBytes(finalSize)})",
                    onProgress = { pct -> onProgress(displayName, 0.25f + pct * 0.72f) }
                )
                uploadRes.onSuccess { msg ->
                    tgFileId = msg.resolvedFileId
                    tgMessageId = msg.messageId
                    tgChatId = cfg.chatId
                    synced = true
                }.onFailure { err ->
                    syncWarning = "已存於本地暫存，但 Telegram 上傳失敗：${err.message}"
                }
            } else {
                onProgress(displayName, 0.9f)
            }

            val entity = FileEntity(
                id = fileId,
                name = displayName,
                originalName = displayName,
                extension = ext,
                mimeType = mimeType,
                sizeBytes = finalSize,
                categoryId = categoryId,
                localPath = localFile.absolutePath,
                telegramFileId = tgFileId,
                telegramMessageId = tgMessageId,
                telegramChatId = tgChatId,
                isSyncedToTelegram = synced
            )
            dao.insertFile(entity)
            onProgress(displayName, 1f)
            refreshWidget()
            UploadResult(file = entity, syncedToTelegram = synced, errorMessage = syncWarning)
        } catch (e: Exception) {
            localFile.delete()
            UploadResult(
                file = null,
                syncedToTelegram = false,
                errorMessage = "上傳「$displayName」失敗：${e.message ?: "未知錯誤"}"
            )
        }
    }

    suspend fun ensureLocalFile(
        entity: FileEntity,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        val local = File(entity.localPath)
        if (local.exists() && local.length() > 0L) {
            return@withContext Result.success(local)
        }
        val cfg = settingsStore.getConfigOnce()
        val tgFileId = entity.telegramFileId
        if (!cfg.isConnected || tgFileId.isNullOrBlank()) {
            return@withContext Result.failure(IllegalStateException("找不到本地快取檔案，且尚未連線 Telegram Bot"))
        }
        if (entity.sizeBytes > cfg.maxDownloadBytes) {
            return@withContext Result.failure(
                IllegalStateException("檔案大小超過目前 Telegram API 下載上限 ${cfg.maxDownloadLabel}")
            )
        }
        telegramApi.downloadFile(
            baseUrl = cfg.effectiveBaseUrl,
            token = cfg.botToken,
            fileId = tgFileId,
            destFile = local,
            onProgress = onProgress
        )
    }

    suspend fun downloadToDevice(
        entity: FileEntity,
        onProgress: (Float) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {
        val localRes = ensureLocalFile(entity, onProgress)
        if (localRes.isFailure) return@withContext Result.failure(localRes.exceptionOrNull()!!)
        FileUtils.saveToDeviceDownloads(
            context = context,
            sourceFile = localRes.getOrThrow(),
            displayName = entity.name,
            mimeType = entity.mimeType
        )
    }

    suspend fun toggleStar(entity: FileEntity) {
        dao.setStarred(entity.id, !entity.isStarred)
    }

    suspend fun renameFile(entity: FileEntity, newNameRaw: String) {
        val cleaned = newNameRaw.trim()
        if (cleaned.isEmpty()) return
        val newExt = FileUtils.extractExtension(cleaned).ifEmpty { entity.extension }
        dao.renameFile(entity.id, cleaned, newExt)
        refreshWidget()
    }

    suspend fun moveFileCategory(entity: FileEntity, targetCategoryId: String) {
        dao.moveFileCategory(entity.id, targetCategoryId)
        refreshWidget()
    }

    suspend fun moveToTrash(entity: FileEntity) {
        dao.moveToTrash(entity.id)
        refreshWidget()
    }

    suspend fun restoreFromTrash(entity: FileEntity) {
        dao.restoreFromTrash(entity.id)
        refreshWidget()
    }

    suspend fun restoreAllFromTrash() {
        dao.restoreAllFromTrash()
        refreshWidget()
    }

    suspend fun deletePermanently(entity: FileEntity) = withContext(Dispatchers.IO) {
        val cfg = settingsStore.getConfigOnce()
        if (cfg.isConnected && entity.telegramMessageId != null && !entity.telegramChatId.isNullOrBlank()) {
            telegramApi.deleteMessage(
                baseUrl = cfg.effectiveBaseUrl,
                token = cfg.botToken,
                chatId = entity.telegramChatId,
                messageId = entity.telegramMessageId
            )
        }
        runCatching { File(entity.localPath).delete() }
        dao.deleteFilePermanently(entity.id)
        refreshWidget()
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val trashed = dao.getTrashedFilesOnce()
        val cfg = settingsStore.getConfigOnce()
        trashed.forEach { entity ->
            if (cfg.isConnected && entity.telegramMessageId != null && !entity.telegramChatId.isNullOrBlank()) {
                telegramApi.deleteMessage(
                    baseUrl = cfg.effectiveBaseUrl,
                    token = cfg.botToken,
                    chatId = entity.telegramChatId,
                    messageId = entity.telegramMessageId
                )
            }
            runCatching { File(entity.localPath).delete() }
        }
        dao.emptyTrashRows()
        refreshWidget()
    }

    // Categories CRUD
    suspend fun createCategory(name: String, colorHex: Long, iconKey: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        dao.insertCategory(
            CategoryEntity(
                id = "custom_${UUID.randomUUID()}",
                name = clean,
                colorHex = colorHex,
                iconKey = iconKey,
                isSystem = false,
                sortOrder = 200
            )
        )
    }

    suspend fun updateCategory(category: CategoryEntity, newName: String, newColor: Long, newIconKey: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        dao.updateCategory(
            category.copy(
                name = clean,
                colorHex = newColor,
                iconKey = newIconKey
            )
        )
        refreshWidget()
    }

    suspend fun deleteCustomCategory(category: CategoryEntity) {
        if (category.isSystem) return
        dao.reassignCategory(category.id, SystemCategoryIds.OTHER)
        dao.deleteCustomCategory(category.id)
        refreshWidget()
    }

    fun refreshWidget() {
        TeleDriveWidgetProvider.triggerUpdate(context)
    }
}
