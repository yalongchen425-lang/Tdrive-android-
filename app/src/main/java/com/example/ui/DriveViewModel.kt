package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.ai.AiChatTurn
import com.example.data.ai.AiFileAction
import com.example.data.ai.GeminiFileService
import com.example.data.local.CategoryEntity
import com.example.data.local.FileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppTab
import com.example.data.model.DesignLanguage
import com.example.data.model.SortField
import com.example.data.model.TelegramConfig
import com.example.data.model.ThemeMode
import com.example.data.model.ViewMode
import com.example.data.repository.DriveRepository
import com.example.data.util.FileUtils
import com.example.ui.components.AiSheetState
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryStats(
    val category: CategoryEntity,
    val fileCount: Int,
    val totalBytes: Long,
    val shareOfQuota: Float,
    val shareOfUsed: Float
)

data class UploadProgressState(
    val isUploading: Boolean = false,
    val currentFileName: String = "",
    val currentIndex: Int = 0,
    val totalCount: Int = 0,
    val currentProgress: Float = 0f
)

data class SnackbarMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val actionLabel: String? = null,
    val undoTrashFile: FileEntity? = null
)

data class DriveUiState(
    val activeTab: AppTab = AppTab.DRIVE,
    val categories: List<CategoryEntity> = emptyList(),
    val categoryStats: List<CategoryStats> = emptyList(),
    val allActiveFiles: List<FileEntity> = emptyList(),
    val displayedFiles: List<FileEntity> = emptyList(),
    val trashedFiles: List<FileEntity> = emptyList(),
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val config: TelegramConfig = TelegramConfig(),
    val totalUsedBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val usedRatio: Float = 0f,
    val uploadState: UploadProgressState = UploadProgressState(),
    val previewFile: FileEntity? = null,
    val previewLocalPath: String? = null,
    val previewLoading: Boolean = false,
    val previewError: String? = null,
    val isVerifyingTelegram: Boolean = false,
    val snackbar: SnackbarMessage? = null,
    val showUploadSheet: Boolean = false,
    val isDraggingOver: Boolean = false,
    val aiSheet: AiSheetState = AiSheetState()
)

private data class LocalFilters(
    val activeTab: AppTab = AppTab.DRIVE,
    val selectedCategoryId: String? = null,
    val searchQuery: String = "",
    val uploadState: UploadProgressState = UploadProgressState(),
    val previewFile: FileEntity? = null,
    val previewLocalPath: String? = null,
    val previewLoading: Boolean = false,
    val previewError: String? = null,
    val isVerifyingTelegram: Boolean = false,
    val snackbar: SnackbarMessage? = null,
    val showUploadSheet: Boolean = false,
    val isDraggingOver: Boolean = false,
    val aiSheet: AiSheetState = AiSheetState()
)

class DriveViewModel(
    private val repository: DriveRepository,
    private val geminiService: GeminiFileService
) : ViewModel() {

    private val localState = MutableStateFlow(LocalFilters())

    val uiState: StateFlow<DriveUiState> = combine(
        repository.categories,
        repository.activeFiles,
        repository.trashedFiles,
        repository.config,
        localState
    ) { categories, activeFiles, trashedFiles, config, local ->
        val usedBytes = activeFiles.sumOf { it.sizeBytes }
        val totalQuota = config.totalQuotaBytes.coerceAtLeast(1L)
        val freeBytes = (totalQuota - usedBytes).coerceAtLeast(0L)
        val usedRatio = (usedBytes.toFloat() / totalQuota.toFloat()).coerceIn(0f, 1f)

        val stats = categories.map { cat ->
            val filesInCat = activeFiles.filter { it.categoryId == cat.id }
            val bytes = filesInCat.sumOf { it.sizeBytes }
            CategoryStats(
                category = cat,
                fileCount = filesInCat.size,
                totalBytes = bytes,
                shareOfQuota = (bytes.toFloat() / totalQuota.toFloat()).coerceIn(0f, 1f),
                shareOfUsed = if (usedBytes > 0L) (bytes.toFloat() / usedBytes.toFloat()).coerceIn(0f, 1f) else 0f
            )
        }

        val catNameMap = categories.associate { it.id to it.name }
        val query = local.searchQuery.trim().lowercase()

        val filteredBase = when {
            local.activeTab == AppTab.STARRED -> activeFiles.filter { it.isStarred }
            local.selectedCategoryId != null -> activeFiles.filter { it.categoryId == local.selectedCategoryId }
            else -> activeFiles
        }

        val searched = if (query.isEmpty()) {
            filteredBase
        } else {
            filteredBase.filter { file ->
                file.name.lowercase().contains(query) ||
                    file.extension.lowercase().contains(query) ||
                    (catNameMap[file.categoryId]?.lowercase()?.contains(query) == true)
            }
        }

        val sorted = when (config.sortField) {
            SortField.DATE -> if (config.sortAscending) searched.sortedBy { it.createdAt } else searched.sortedByDescending { it.createdAt }
            SortField.NAME -> if (config.sortAscending) searched.sortedBy { it.name.lowercase() } else searched.sortedByDescending { it.name.lowercase() }
            SortField.SIZE -> if (config.sortAscending) searched.sortedBy { it.sizeBytes } else searched.sortedByDescending { it.sizeBytes }
            SortField.TYPE -> if (config.sortAscending) {
                searched.sortedWith(compareBy({ catNameMap[it.categoryId].orEmpty() }, { it.extension }, { it.name.lowercase() }))
            } else {
                searched.sortedWith(compareByDescending<FileEntity> { catNameMap[it.categoryId].orEmpty() }.thenByDescending { it.extension })
            }
        }

        DriveUiState(
            activeTab = local.activeTab,
            categories = categories,
            categoryStats = stats,
            allActiveFiles = activeFiles,
            displayedFiles = sorted,
            trashedFiles = trashedFiles,
            selectedCategoryId = local.selectedCategoryId,
            searchQuery = local.searchQuery,
            config = config,
            totalUsedBytes = usedBytes,
            freeBytes = freeBytes,
            usedRatio = usedRatio,
            uploadState = local.uploadState,
            previewFile = local.previewFile,
            previewLocalPath = local.previewLocalPath,
            previewLoading = local.previewLoading,
            previewError = local.previewError,
            isVerifyingTelegram = local.isVerifyingTelegram,
            snackbar = local.snackbar,
            showUploadSheet = local.showUploadSheet,
            isDraggingOver = local.isDraggingOver,
            aiSheet = local.aiSheet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DriveUiState()
    )

    fun selectTab(tab: AppTab) {
        localState.update {
            it.copy(
                activeTab = tab,
                selectedCategoryId = if (tab == AppTab.DRIVE || tab == AppTab.STARRED) null else it.selectedCategoryId
            )
        }
    }

    fun selectCategoryFilter(categoryId: String?) {
        localState.update {
            it.copy(
                selectedCategoryId = categoryId,
                activeTab = if (categoryId != null) AppTab.DRIVE else it.activeTab
            )
        }
    }

    fun updateSearchQuery(q: String) {
        localState.update { it.copy(searchQuery = q) }
    }

    fun setDraggingOver(dragging: Boolean) {
        localState.update { it.copy(isDraggingOver = dragging) }
    }

    fun setShowUploadSheet(show: Boolean) {
        localState.update { it.copy(showUploadSheet = show) }
    }

    fun consumeSnackbar() {
        localState.update { it.copy(snackbar = null) }
    }

    private fun showMessage(text: String, actionLabel: String? = null, undoTrash: FileEntity? = null) {
        localState.update {
            it.copy(snackbar = SnackbarMessage(text = text, actionLabel = actionLabel, undoTrashFile = undoTrash))
        }
    }

    fun toggleViewMode() {
        viewModelScope.launch {
            val current = repository.getConfigOnce().viewMode
            repository.updateViewMode(if (current == ViewMode.GRID) ViewMode.LIST else ViewMode.GRID)
        }
    }

    fun updateSort(field: SortField, ascending: Boolean) {
        viewModelScope.launch {
            repository.updateSort(field, ascending)
        }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repository.updateThemeMode(mode)
        }
    }

    fun updateQuotaGb(gb: Long) {
        viewModelScope.launch {
            repository.updateQuotaGb(gb)
            showMessage("已更新空間配額為 $gb GB")
        }
    }

    fun updateUnlimitedQuota(unlimited: Boolean) {
        viewModelScope.launch {
            repository.updateUnlimitedQuota(unlimited)
            showMessage(if (unlimited) "已切換為 Telegram 無限空間 (∞) 顯示" else "已切換為自訂配額顯示")
        }
    }

    fun updateAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repository.updateAppLanguage(language)
            localState.update {
                it.copy(aiSheet = it.aiSheet.copy(selectedTargetLanguage = language))
            }
        }
    }

    fun updateDesignLanguage(design: DesignLanguage) {
        viewModelScope.launch {
            repository.updateDesignLanguage(design)
        }
    }

    // ---- Gemini AI Features (Firebase AI Logic) ----
    fun openFileAi(file: FileEntity) {
        val currentLang = uiState.value.config.appLanguage
        localState.update {
            it.copy(
                aiSheet = AiSheetState(
                    isVisible = true,
                    file = file,
                    selectedTargetLanguage = currentLang
                )
            )
        }
    }

    fun openDriveAiInsight() {
        val currentLang = uiState.value.config.appLanguage
        localState.update {
            it.copy(
                aiSheet = AiSheetState(
                    isVisible = true,
                    file = null,
                    selectedTargetLanguage = currentLang
                )
            )
        }
        runDriveAiInsight()
    }

    fun closeAiSheet() {
        localState.update { it.copy(aiSheet = AiSheetState()) }
    }

    fun setAiTargetLanguage(lang: AppLanguage) {
        localState.update { it.copy(aiSheet = it.aiSheet.copy(selectedTargetLanguage = lang)) }
    }

    fun clearAiOutput() {
        localState.update {
            it.copy(
                aiSheet = it.aiSheet.copy(
                    streamingText = "",
                    classification = null,
                    errorMessage = null
                )
            )
        }
    }

    fun runAiAction(action: AiFileAction) {
        val sheet = localState.value.aiSheet
        val file = sheet.file ?: return
        viewModelScope.launch {
            localState.update {
                it.copy(
                    aiSheet = it.aiSheet.copy(
                        isLoading = true,
                        activeAction = action,
                        streamingText = "",
                        classification = null,
                        errorMessage = null
                    )
                )
            }
            val localFile: File? = repository.ensureLocalFile(file).getOrNull()
            if (action == AiFileAction.SMART_CLASSIFY) {
                val res = geminiService.classifyFile(
                    file = file,
                    localFile = localFile,
                    categories = uiState.value.categories,
                    language = sheet.selectedTargetLanguage
                )
                res.onSuccess { suggestion ->
                    localState.update {
                        it.copy(aiSheet = it.aiSheet.copy(isLoading = false, classification = suggestion))
                    }
                }.onFailure { err ->
                    localState.update {
                        it.copy(
                            aiSheet = it.aiSheet.copy(
                                isLoading = false,
                                errorMessage = err.localizedMessage ?: "AI 分類分析失敗"
                            )
                        )
                    }
                }
            } else {
                val res = geminiService.streamFileAction(
                    action = action,
                    file = file,
                    localFile = localFile,
                    targetLanguage = sheet.selectedTargetLanguage,
                    onChunk = { partial ->
                        localState.update {
                            it.copy(aiSheet = it.aiSheet.copy(streamingText = partial))
                        }
                    }
                )
                res.onSuccess { full ->
                    localState.update {
                        it.copy(aiSheet = it.aiSheet.copy(isLoading = false, streamingText = full))
                    }
                }.onFailure { err ->
                    localState.update {
                        it.copy(
                            aiSheet = it.aiSheet.copy(
                                isLoading = false,
                                errorMessage = err.localizedMessage ?: "AI 分析失敗"
                            )
                        )
                    }
                }
            }
        }
    }

    fun runDriveAiInsight() {
        val state = uiState.value
        val lang = localState.value.aiSheet.selectedTargetLanguage
        val catSummary = state.categoryStats.joinToString("; ") {
            "${it.category.name}: ${it.fileCount} files (${FileUtils.formatBytes(it.totalBytes)})"
        }
        viewModelScope.launch {
            localState.update {
                it.copy(
                    aiSheet = it.aiSheet.copy(
                        isLoading = true,
                        streamingText = "",
                        errorMessage = null
                    )
                )
            }
            val res = geminiService.streamDriveInsight(
                totalFiles = state.allActiveFiles.size,
                totalUsedLabel = FileUtils.formatBytes(state.totalUsedBytes),
                categorySummary = catSummary,
                language = lang,
                onChunk = { partial ->
                    localState.update {
                        it.copy(aiSheet = it.aiSheet.copy(streamingText = partial))
                    }
                }
            )
            res.onSuccess { full ->
                localState.update {
                    it.copy(aiSheet = it.aiSheet.copy(isLoading = false, streamingText = full))
                }
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        aiSheet = it.aiSheet.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "AI 空間健檢失敗"
                        )
                    )
                }
            }
        }
    }

    fun sendAiChat(question: String) {
        val sheet = localState.value.aiSheet
        val file = sheet.file ?: return
        val historyBefore = sheet.chatHistory
        viewModelScope.launch {
            localState.update {
                it.copy(
                    aiSheet = it.aiSheet.copy(
                        isLoading = true,
                        errorMessage = null,
                        chatHistory = historyBefore + AiChatTurn(isUser = true, text = question),
                        streamingText = ""
                    )
                )
            }
            val localFile: File? = repository.ensureLocalFile(file).getOrNull()
            val res = geminiService.streamFileChat(
                file = file,
                localFile = localFile,
                history = historyBefore,
                userQuestion = question,
                language = sheet.selectedTargetLanguage,
                onChunk = { partial ->
                    localState.update {
                        it.copy(aiSheet = it.aiSheet.copy(streamingText = partial))
                    }
                }
            )
            res.onSuccess { answer ->
                localState.update {
                    it.copy(
                        aiSheet = it.aiSheet.copy(
                            isLoading = false,
                            streamingText = "",
                            chatHistory = historyBefore +
                                AiChatTurn(isUser = true, text = question) +
                                AiChatTurn(isUser = false, text = answer)
                        )
                    )
                }
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        aiSheet = it.aiSheet.copy(
                            isLoading = false,
                            errorMessage = err.localizedMessage ?: "AI 問答失敗"
                        )
                    )
                }
            }
        }
    }

    fun applyAiCategory(categoryId: String, categoryName: String) {
        val file = localState.value.aiSheet.file ?: return
        viewModelScope.launch {
            repository.moveFileCategory(file, categoryId)
            localState.update {
                it.copy(aiSheet = it.aiSheet.copy(file = file.copy(categoryId = categoryId)))
            }
            showMessage("已套用 AI 推薦分類「$categoryName」")
        }
    }

    fun applyAiFileName(newName: String) {
        val file = localState.value.aiSheet.file ?: return
        viewModelScope.launch {
            repository.renameFile(file, newName)
            val ext = FileUtils.extractExtension(newName).ifEmpty { file.extension }
            localState.update {
                it.copy(aiSheet = it.aiSheet.copy(file = file.copy(name = newName, extension = ext)))
            }
            showMessage("已套用 AI 建議檔名「$newName」")
        }
    }

    fun uploadUris(
        uris: List<Uri>,
        targetCategoryId: String? = null,
        onFinished: () -> Unit = {}
    ) {
        if (uris.isEmpty()) {
            onFinished()
            return
        }
        localState.update { it.copy(showUploadSheet = false) }
        viewModelScope.launch {
            try {
                val total = uris.size
                var successCount = 0
                var syncedCount = 0
                val errors = mutableListOf<String>()

                uris.forEachIndexed { index, uri ->
                    localState.update {
                        it.copy(
                            uploadState = UploadProgressState(
                                isUploading = true,
                                currentFileName = "準備上傳...",
                                currentIndex = index + 1,
                                totalCount = total,
                                currentProgress = 0f
                            )
                        )
                    }
                    val result = repository.uploadFromUri(
                        uri = uri,
                        targetCategoryId = targetCategoryId
                    ) { fileName, progress ->
                        localState.update {
                            it.copy(
                                uploadState = it.uploadState.copy(
                                    currentFileName = fileName,
                                    currentProgress = progress
                                )
                            )
                        }
                    }
                    if (result.file != null) {
                        successCount++
                        if (result.syncedToTelegram) syncedCount++
                        result.errorMessage?.let { errors.add(it) }
                    } else {
                        result.errorMessage?.let { errors.add(it) }
                    }
                }

                localState.update { it.copy(uploadState = UploadProgressState()) }

                val summary = when {
                    successCount == 0 && errors.isNotEmpty() -> errors.first()
                    errors.isNotEmpty() -> "已上傳 $successCount 個檔案（${errors.size} 項提示：${errors.first()}）"
                    syncedCount > 0 -> "已成功上傳 $successCount 個檔案至 Telegram 雲端"
                    else -> "已加入 $successCount 個檔案（本地模式，連線 Bot 後可雲端同步）"
                }
                showMessage(summary)
            } finally {
                onFinished()
            }
        }
    }

    fun openPreview(file: FileEntity) {
        localState.update {
            it.copy(
                previewFile = file,
                previewLocalPath = null,
                previewLoading = true,
                previewError = null
            )
        }
        viewModelScope.launch {
            val res = repository.ensureLocalFile(file)
            res.onSuccess { localFile ->
                localState.update {
                    it.copy(
                        previewLocalPath = localFile.absolutePath,
                        previewLoading = false,
                        previewError = null
                    )
                }
            }.onFailure { err ->
                localState.update {
                    it.copy(
                        previewLoading = false,
                        previewError = err.message ?: "無法載入預覽"
                    )
                }
            }
        }
    }

    fun closePreview() {
        localState.update {
            it.copy(
                previewFile = null,
                previewLocalPath = null,
                previewLoading = false,
                previewError = null
            )
        }
    }

    fun downloadFile(file: FileEntity) {
        viewModelScope.launch {
            val res = repository.downloadToDevice(file)
            res.onSuccess { path ->
                showMessage("已下載至：$path")
            }.onFailure { err ->
                showMessage("下載失敗：${err.message}")
            }
        }
    }

    fun shareFile(context: Context, file: FileEntity) {
        viewModelScope.launch {
            val res = repository.ensureLocalFile(file)
            res.onSuccess { localFile ->
                runCatching {
                    val uri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        localFile
                    )
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = file.mimeType.ifBlank { "*/*" }
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(Intent.EXTRA_TITLE, file.name)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(intent, "分享「${file.name}」"))
                }.onFailure {
                    showMessage("無法開啟分享視窗")
                }
            }.onFailure { err ->
                showMessage("分享失敗：${err.message}")
            }
        }
    }

    fun toggleStar(file: FileEntity) {
        viewModelScope.launch {
            repository.toggleStar(file)
            // Keep preview header star in sync
            if (localState.value.previewFile?.id == file.id) {
                localState.update { it.copy(previewFile = file.copy(isStarred = !file.isStarred)) }
            }
        }
    }

    fun renameFile(file: FileEntity, newName: String) {
        viewModelScope.launch {
            repository.renameFile(file, newName)
            val ext = FileUtils.extractExtension(newName).ifEmpty { file.extension }
            if (localState.value.previewFile?.id == file.id) {
                localState.update { it.copy(previewFile = file.copy(name = newName.trim(), extension = ext)) }
            }
            showMessage("已重新命名為「${newName.trim()}」")
        }
    }

    fun moveFileCategory(file: FileEntity, targetCategory: CategoryEntity) {
        viewModelScope.launch {
            repository.moveFileCategory(file, targetCategory.id)
            if (localState.value.previewFile?.id == file.id) {
                localState.update { it.copy(previewFile = file.copy(categoryId = targetCategory.id)) }
            }
            showMessage("已移動至「${targetCategory.name}」")
        }
    }

    fun moveToTrash(file: FileEntity) {
        viewModelScope.launch {
            repository.moveToTrash(file)
            if (localState.value.previewFile?.id == file.id) {
                closePreview()
            }
            showMessage("已將「${file.name}」移至回收桶", actionLabel = "復原", undoTrash = file)
        }
    }

    fun restoreFromTrash(file: FileEntity) {
        viewModelScope.launch {
            repository.restoreFromTrash(file)
            showMessage("已還原「${file.name}」")
        }
    }

    fun restoreAllFromTrash() {
        viewModelScope.launch {
            repository.restoreAllFromTrash()
            showMessage("已還原回收桶內所有檔案")
        }
    }

    fun deletePermanently(file: FileEntity) {
        viewModelScope.launch {
            repository.deletePermanently(file)
            showMessage("已永久刪除「${file.name}」")
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            repository.emptyTrash()
            showMessage("已清空回收桶")
        }
    }

    fun createCategory(name: String, colorHex: Long, iconKey: String) {
        viewModelScope.launch {
            repository.createCategory(name, colorHex, iconKey)
            showMessage("已建立分類「${name.trim()}」")
        }
    }

    fun updateCategory(category: CategoryEntity, newName: String, newColor: Long, newIconKey: String) {
        viewModelScope.launch {
            repository.updateCategory(category, newName, newColor, newIconKey)
            showMessage("已更新分類「${newName.trim()}」")
        }
    }

    fun deleteCustomCategory(category: CategoryEntity) {
        viewModelScope.launch {
            repository.deleteCustomCategory(category)
            if (localState.value.selectedCategoryId == category.id) {
                localState.update { it.copy(selectedCategoryId = null) }
            }
            showMessage("已刪除「${category.name}」，內含檔案已移至「其他」")
        }
    }

    fun connectTelegram(botToken: String, chatId: String, customApiBaseUrl: String) {
        if (botToken.isBlank() || chatId.isBlank()) {
            showMessage("請輸入 Bot Token 與頻道 / 對話 ID")
            return
        }
        viewModelScope.launch {
            localState.update { it.copy(isVerifyingTelegram = true) }
            val result = repository.verifyAndSaveTelegram(botToken, chatId, customApiBaseUrl)
            localState.update { it.copy(isVerifyingTelegram = false) }
            result.onSuccess { (botName, chatTitle) ->
                showMessage("連線成功！機器人 $botName → $chatTitle")
            }.onFailure { err ->
                showMessage("驗證失敗：${err.message}")
            }
        }
    }

    fun disconnectTelegram() {
        viewModelScope.launch {
            repository.disconnectTelegram()
            showMessage("已中斷 Telegram Bot 連線")
        }
    }

    fun refreshWidget() {
        repository.refreshWidget()
        showMessage("已同步更新桌面小工具")
    }

    companion object {
        fun factory(
            repository: DriveRepository,
            geminiService: GeminiFileService
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return DriveViewModel(repository, geminiService) as T
                }
            }
    }
}
