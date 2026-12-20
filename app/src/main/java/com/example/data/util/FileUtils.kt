package com.example.data.util

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import com.example.data.model.PreviewKind
import com.example.data.model.SystemCategoryIds
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.log10
import kotlin.math.pow

object FileUtils {

    private val docExtensions = setOf(
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt", "ods", "odp",
        "txt", "md", "rtf", "csv", "json", "xml", "yaml", "yml", "log", "html",
        "htm", "kt", "java", "py", "js", "ts", "css", "sql", "ini", "epub", "pages"
    )
    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "svg", "tiff", "ico"
    )
    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "wmv", "flv", "webm", "m4v", "3gp", "ts", "mpeg"
    )
    private val audioExtensions = setOf(
        "mp3", "wav", "flac", "aac", "ogg", "m4a", "wma", "opus", "mid", "midi"
    )
    private val archiveExtensions = setOf(
        "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "iso", "apk", "tgz", "dmg"
    )
    private val textPreviewExtensions = setOf(
        "txt", "md", "csv", "json", "xml", "yaml", "yml", "log", "html", "htm",
        "kt", "java", "py", "js", "ts", "tsx", "jsx", "css", "sql", "ini", "sh",
        "gradle", "properties", "toml", "env", "conf", "c", "cpp", "h", "go", "rs"
    )

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        val group = (log10(bytes.toDouble()) / log10(1024.0)).toInt().coerceIn(0, units.lastIndex)
        val value = bytes / 1024.0.pow(group.toDouble())
        return if (group == 0) {
            "$bytes B"
        } else if (value >= 100) {
            String.format(Locale.US, "%.0f %s", value, units[group])
        } else {
            String.format(Locale.US, "%.1f %s", value, units[group])
        }
    }

    fun formatPercent(ratio: Float): String {
        val pct = (ratio * 100f).coerceIn(0f, 100f)
        return when {
            pct == 0f -> "0%"
            pct < 0.1f -> "<0.1%"
            pct < 10f -> String.format(Locale.US, "%.1f%%", pct)
            else -> String.format(Locale.US, "%.0f%%", pct)
        }
    }

    fun formatDate(timestamp: Long): String {
        val formatter = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.TRADITIONAL_CHINESE)
        return formatter.format(Date(timestamp))
    }

    fun formatShortDate(timestamp: Long): String {
        val formatter = SimpleDateFormat("MM/dd HH:mm", Locale.TRADITIONAL_CHINESE)
        return formatter.format(Date(timestamp))
    }

    fun formatDuration(ms: Int): String {
        val totalSec = (ms / 1000).coerceAtLeast(0)
        val min = totalSec / 60
        val sec = totalSec % 60
        return String.format(Locale.US, "%02d:%02d", min, sec)
    }

    fun extractExtension(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot > 0 && dot < fileName.length - 1) {
            fileName.substring(dot + 1).lowercase(Locale.US)
        } else ""
    }

    fun classifyCategory(mimeType: String, fileName: String): String {
        val mime = mimeType.lowercase(Locale.US)
        val ext = extractExtension(fileName)
        return when {
            mime.startsWith("image/") || ext in imageExtensions -> SystemCategoryIds.IMAGE
            mime.startsWith("video/") || ext in videoExtensions -> SystemCategoryIds.VIDEO
            mime.startsWith("audio/") || ext in audioExtensions -> SystemCategoryIds.AUDIO
            mime.contains("zip") || mime.contains("rar") || mime.contains("7z") ||
                mime.contains("compressed") || mime.contains("archive") ||
                ext in archiveExtensions -> SystemCategoryIds.ARCHIVE
            mime.startsWith("text/") || mime.contains("pdf") || mime.contains("word") ||
                mime.contains("sheet") || mime.contains("excel") || mime.contains("presentation") ||
                mime.contains("powerpoint") || mime.contains("json") || mime.contains("xml") ||
                ext in docExtensions -> SystemCategoryIds.DOC
            else -> SystemCategoryIds.OTHER
        }
    }

    fun resolvePreviewKind(mimeType: String, extension: String): PreviewKind {
        val mime = mimeType.lowercase(Locale.US)
        val ext = extension.lowercase(Locale.US)
        return when {
            mime.startsWith("image/") || ext in imageExtensions -> PreviewKind.IMAGE
            mime == "application/pdf" || ext == "pdf" -> PreviewKind.PDF
            mime.startsWith("video/") || ext in videoExtensions -> PreviewKind.VIDEO
            mime.startsWith("audio/") || ext in audioExtensions -> PreviewKind.AUDIO
            mime.startsWith("text/") || mime == "application/json" ||
                mime == "application/xml" || ext in textPreviewExtensions -> PreviewKind.TEXT
            else -> PreviewKind.NONE
        }
    }

    fun resolveUriMetadata(context: Context, uri: Uri): Triple<String, String, Long> {
        var name = "未命名檔案_${System.currentTimeMillis()}"
        var size = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx != -1) {
                    cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { name = it }
                }
                if (sizeIdx != -1 && !cursor.isNull(sizeIdx)) {
                    size = cursor.getLong(sizeIdx)
                }
            }
        }
        val detectedMime = context.contentResolver.getType(uri)
        val ext = extractExtension(name)
        val fallbackMime = if (ext.isNotEmpty()) {
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        } else null
        val mime = detectedMime ?: fallbackMime ?: "application/octet-stream"
        return Triple(name, mime, size)
    }

    fun saveToDeviceDownloads(
        context: Context,
        sourceFile: File,
        displayName: String,
        mimeType: String
    ): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/TdrivePlus")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("無法建立下載檔案")
            resolver.openOutputStream(itemUri)?.use { out ->
                sourceFile.inputStream().use { input -> input.copyTo(out) }
            } ?: error("無法寫入下載資料夾")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(itemUri, values, null, null)
            "Downloads/TdrivePlus/$displayName"
        } else {
            val targetDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "TdrivePlus")
            targetDir.mkdirs()
            val target = File(targetDir, displayName)
            sourceFile.copyTo(target, overwrite = true)
            target.absolutePath
        }
    }
}
