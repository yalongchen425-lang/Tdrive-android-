package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.vector.ImageVector

object SystemCategoryIds {
    const val DOC = "cat_doc"
    const val IMAGE = "cat_image"
    const val VIDEO = "cat_video"
    const val AUDIO = "cat_audio"
    const val ARCHIVE = "cat_archive"
    const val OTHER = "cat_other"

    val allIds = setOf(DOC, IMAGE, VIDEO, AUDIO, ARCHIVE, OTHER)
}

enum class PreviewKind {
    IMAGE,
    PDF,
    VIDEO,
    AUDIO,
    TEXT,
    NONE
}

enum class SortField(val label: String) {
    DATE("最新上傳"),
    NAME("名稱"),
    SIZE("檔案大小"),
    TYPE("檔案類型")
}

enum class ViewMode {
    GRID,
    LIST
}

enum class ThemeMode(val label: String) {
    SYSTEM("跟隨系統"),
    LIGHT("淺色模式"),
    DARK("深色模式")
}

enum class AppTab(val label: String) {
    DRIVE("總覽"),
    CATEGORIES("分類"),
    STARRED("星號"),
    TRASH("回收桶"),
    SETTINGS("設定")
}

data class CategoryIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector
)

object CategoryIcons {
    val options = listOf(
        CategoryIconOption("folder", "資料夾", Icons.Rounded.Folder),
        CategoryIconOption("doc", "文件", Icons.Rounded.Description),
        CategoryIconOption("image", "圖片", Icons.Rounded.Image),
        CategoryIconOption("video", "影片", Icons.Rounded.VideoFile),
        CategoryIconOption("audio", "音樂", Icons.Rounded.MusicNote),
        CategoryIconOption("archive", "壓縮檔", Icons.Rounded.FolderZip),
        CategoryIconOption("work", "工作", Icons.Rounded.Work),
        CategoryIconOption("school", "學習", Icons.Rounded.School),
        CategoryIconOption("code", "程式碼", Icons.Rounded.Code),
        CategoryIconOption("receipt", "單據", Icons.Rounded.ReceiptLong),
        CategoryIconOption("special", "精選", Icons.Rounded.FolderSpecial),
        CategoryIconOption("other", "其他", Icons.Rounded.InsertDriveFile)
    )

    fun resolve(key: String): ImageVector = when (key) {
        "doc" -> Icons.Rounded.Description
        "image" -> Icons.Rounded.Image
        "video" -> Icons.Rounded.VideoFile
        "audio" -> Icons.Rounded.MusicNote
        "archive" -> Icons.Rounded.FolderZip
        "work" -> Icons.Rounded.Work
        "school" -> Icons.Rounded.School
        "code" -> Icons.Rounded.Code
        "receipt" -> Icons.Rounded.ReceiptLong
        "special" -> Icons.Rounded.FolderSpecial
        "other" -> Icons.Rounded.InsertDriveFile
        else -> Icons.Rounded.Folder
    }

    fun resolveOutlined(key: String): ImageVector = when (key) {
        "doc" -> Icons.Outlined.Description
        "image" -> Icons.Outlined.Image
        "video" -> Icons.Outlined.VideoFile
        "audio" -> Icons.Outlined.MusicNote
        "archive" -> Icons.Outlined.FolderZip
        else -> Icons.Outlined.InsertDriveFile
    }
}

enum class AppLanguage(val label: String, val promptName: String, val shortCode: String) {
    ZH_TW("繁體中文", "Traditional Chinese (繁體中文)", "繁中"),
    ZH_CN("简体中文", "Simplified Chinese (简体中文)", "简中"),
    JA("日本語", "Japanese (日本語)", "日文"),
    EN("English / 國際", "English", "EN")
}

enum class DesignLanguage {
    AUTO,
    M3_EXPRESSIVE,
    WINUI3_FLUENT
}

data class TelegramConfig(
    val botToken: String = "",
    val chatId: String = "",
    val customApiBaseUrl: String = "",
    val botUsername: String = "",
    val chatTitle: String = "",
    val quotaGb: Long = 100L,
    val unlimitedQuota: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val viewMode: ViewMode = ViewMode.GRID,
    val sortField: SortField = SortField.DATE,
    val sortAscending: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.ZH_TW,
    val designLanguage: DesignLanguage = DesignLanguage.AUTO
) {
    val isConnected: Boolean
        get() = botToken.isNotBlank() && chatId.isNotBlank()

    val isCustomServer: Boolean
        get() = customApiBaseUrl.isNotBlank()

    val effectiveBaseUrl: String
        get() {
            val raw = customApiBaseUrl.trim().trimEnd('/')
            return if (raw.isEmpty()) "https://api.telegram.org" else raw
        }

    // Telegram Bot API official limits
    val maxUploadBytes: Long
        get() = if (isCustomServer) 2_000L * 1024L * 1024L else 50L * 1024L * 1024L

    val maxDownloadBytes: Long
        get() = if (isCustomServer) 2_000L * 1024L * 1024L else 20L * 1024L * 1024L

    val maxUploadLabel: String
        get() = if (isCustomServer) "2 GB" else "50 MB"

    val maxDownloadLabel: String
        get() = if (isCustomServer) "2 GB" else "20 MB"

    val totalQuotaBytes: Long
        get() = quotaGb.coerceAtLeast(1L) * 1024L * 1024L * 1024L
}
