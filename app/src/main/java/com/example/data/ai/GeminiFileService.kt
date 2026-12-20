package com.example.data.ai

import android.graphics.BitmapFactory
import android.util.Log
import com.example.data.local.CategoryEntity
import com.example.data.local.FileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.PreviewKind
import com.example.data.util.FileUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.File

private const val TAG = "GeminiFileService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_INLINE_BYTES = 18 * 1024 * 1024 // Stay safely below 20MB limit
private const val MAX_TEXT_CHARS = 18_000

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class SmartClassifySuggestion(
    val suggestedCategoryId: String,
    val suggestedCategoryName: String,
    val suggestedFileName: String,
    val reason: String,
    val tags: List<String>
)

data class AiChatTurn(
    val isUser: Boolean,
    val text: String
)

enum class AiFileAction {
    SUMMARIZE,
    TRANSLATE,
    AUDIO_LISTEN,
    SMART_CLASSIFY
}

class GeminiFileService {

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createTextModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createTextModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val classifySchema = Schema.obj(
        properties = mapOf(
            "suggestedCategoryId" to Schema.string(description = "Exact ID of the best matching category from the provided list"),
            "suggestedCategoryName" to Schema.string(description = "Display name of the suggested category"),
            "suggestedFileName" to Schema.string(description = "A clean, descriptive filename preserving the original extension"),
            "reason" to Schema.string(description = "Short explanation why this category and name fit"),
            "tags" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise searchable keywords/tags"
            )
        )
    )

    private fun createClassifyModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = classifySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryClassifyModel by lazy {
        createClassifyModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackClassifyModel by lazy {
        createClassifyModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun buildFileContent(
        file: FileEntity,
        localFile: File?,
        instruction: String
    ): Content = withContext(Dispatchers.IO) {
        val kind = FileUtils.resolvePreviewKind(file.mimeType, file.extension)
        val exists = localFile != null && localFile.exists() && localFile.length() > 0L

        content {
            text(instruction)
            text(
                "File metadata:\n" +
                    "- Name: ${file.name}\n" +
                    "- Extension: ${file.extension}\n" +
                    "- MIME: ${file.mimeType}\n" +
                    "- Size: ${FileUtils.formatBytes(file.sizeBytes)}"
            )

            if (exists && localFile != null) {
                when (kind) {
                    PreviewKind.TEXT -> {
                        val snippet = runCatching {
                            val maxRead = MAX_TEXT_CHARS * 3
                            val buf = localFile.inputStream().use { inp ->
                                val arr = ByteArray(maxRead.coerceAtMost(localFile.length().toInt().coerceAtLeast(1)))
                                val n = inp.read(arr)
                                if (n > 0) arr.copyOf(n) else ByteArray(0)
                            }
                            buf.toString(Charsets.UTF_8).take(MAX_TEXT_CHARS)
                        }.getOrNull()
                        if (!snippet.isNullOrBlank()) {
                            text("File text content:\n$snippet")
                        }
                    }

                    PreviewKind.IMAGE -> {
                        if (localFile.length() <= MAX_INLINE_BYTES) {
                            val bmp = runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
                                val decoded = BitmapFactory.decodeFile(localFile.absolutePath, opts)
                                if (decoded != null && (decoded.width > 1600 || decoded.height > 1600)) {
                                    val downOpts = BitmapFactory.Options().apply { inSampleSize = 2 }
                                    decoded.recycle()
                                    BitmapFactory.decodeFile(localFile.absolutePath, downOpts)
                                } else {
                                    decoded
                                }
                            }.getOrNull()
                            if (bmp != null) {
                                image(bmp)
                            } else {
                                val bytes = runCatching { localFile.readBytes() }.getOrNull()
                                if (bytes != null && bytes.size <= MAX_INLINE_BYTES) {
                                    inlineData(bytes, file.mimeType.ifBlank { "image/jpeg" })
                                }
                            }
                        }
                    }

                    PreviewKind.PDF, PreviewKind.AUDIO, PreviewKind.VIDEO -> {
                        if (localFile.length() <= MAX_INLINE_BYTES) {
                            val bytes = runCatching { localFile.readBytes() }.getOrNull()
                            if (bytes != null && bytes.size <= MAX_INLINE_BYTES) {
                                inlineData(bytes, file.mimeType)
                            }
                        } else {
                            text("Note: File exceeds 18 MB inline analysis limit; analyze based on available metadata.")
                        }
                    }

                    PreviewKind.NONE -> {
                        text("Note: Binary/archive file; analyze based on filename, extension, and size metadata.")
                    }
                }
            }
        }
    }

    suspend fun streamFileAction(
        action: AiFileAction,
        file: FileEntity,
        localFile: File?,
        targetLanguage: AppLanguage,
        onChunk: (String) -> Unit
    ): Result<String> {
        val langName = targetLanguage.promptName
        val instruction = when (action) {
            AiFileAction.SUMMARIZE ->
                "Please analyze this file carefully and provide a structured summary in $langName. Include:\n" +
                    "1. Overview (1-2 sentences)\n" +
                    "2. Key points (bullet list)\n" +
                    "3. Action items or useful takeaways."

            AiFileAction.TRANSLATE ->
                "Please extract all readable text from this file (or transcribe/interpret visual/audio text) and translate it accurately into $langName. Preserve formatting and clarity. If the file has no readable text, explain briefly in $langName."

            AiFileAction.AUDIO_LISTEN ->
                "Please listen to/analyze this audio or media file and respond in $langName. Provide:\n" +
                    "1. Summary of what is spoken/heard\n" +
                    "2. Key transcript / timestamps or main topics\n" +
                    "3. Tone, clarity, and listening notes."

            AiFileAction.SMART_CLASSIFY ->
                "Summarize the ideal category and tags for this file in $langName."
        }

        return try {
            val promptContent = buildFileContent(file, localFile, instruction)
            val resultText = runWithFallback { model ->
                val acc = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onChunk(acc.toString())
                    }
                }
                acc.toString()
            }
            if (resultText.isNotBlank()) {
                Result.success(resultText)
            } else {
                Result.failure(IllegalStateException("Empty AI response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI streaming timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI streaming failed", e)
            Result.failure(e)
        }
    }

    suspend fun classifyFile(
        file: FileEntity,
        localFile: File?,
        categories: List<CategoryEntity>,
        language: AppLanguage
    ): Result<SmartClassifySuggestion> {
        val catListing = categories.joinToString("\n") { "- id=${it.id}, name=${it.name}" }
        val instruction =
            "Choose the single best category for this file from the list below, suggest a cleaner descriptive filename (keeping the original extension '.${file.extension}'), explain briefly in ${language.promptName}, and provide 3 to 5 concise tags in ${language.promptName}.\n" +
                "Available categories:\n$catListing"

        return try {
            val promptContent = buildFileContent(file, localFile, instruction)
            val jsonStr = runWithFallback(
                primary = primaryClassifyModel,
                fallback = fallbackClassifyModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Empty classification JSON."))
            }
            val obj = JSONObject(jsonStr)
            val tagsJson = obj.optJSONArray("tags")
            val tags = if (tagsJson != null) {
                (0 until tagsJson.length()).mapNotNull { idx -> tagsJson.optString(idx).takeIf { it.isNotBlank() } }
            } else emptyList()

            val returnedId = obj.optString("suggestedCategoryId")
            val matchedCat = categories.find { it.id == returnedId } ?: categories.firstOrNull()
            Result.success(
                SmartClassifySuggestion(
                    suggestedCategoryId = matchedCat?.id ?: returnedId,
                    suggestedCategoryName = matchedCat?.name ?: obj.optString("suggestedCategoryName"),
                    suggestedFileName = obj.optString("suggestedFileName").ifBlank { file.name },
                    reason = obj.optString("reason"),
                    tags = tags
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Classification timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Classification failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamFileChat(
        file: FileEntity,
        localFile: File?,
        history: List<AiChatTurn>,
        userQuestion: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): Result<String> {
        return try {
            val baseContext = buildFileContent(
                file = file,
                localFile = localFile,
                instruction = "You are a helpful cloud drive AI assistant. Answer questions about this file clearly in ${language.promptName}."
            )
            val chatHistory = mutableListOf<Content>()
            chatHistory.add(baseContext)
            chatHistory.add(content("model") { text("Understood. I have reviewed ${file.name}.") })
            history.forEach { turn ->
                chatHistory.add(
                    content(if (turn.isUser) "user" else "model") { text(turn.text) }
                )
            }

            val reply = runWithFallback { model ->
                val chat = model.startChat(history = chatHistory)
                val acc = StringBuilder()
                chat.sendMessageStream(userQuestion).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onChunk(acc.toString())
                    }
                }
                acc.toString()
            }
            if (reply.isNotBlank()) {
                Result.success(reply)
            } else {
                Result.failure(IllegalStateException("Empty chat response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "File chat timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "File chat failed", e)
            Result.failure(e)
        }
    }

    suspend fun streamDriveInsight(
        totalFiles: Int,
        totalUsedLabel: String,
        categorySummary: String,
        language: AppLanguage,
        onChunk: (String) -> Unit
    ): Result<String> {
        val prompt =
            "You are Tdrive+'s AI storage advisor. Respond in ${language.promptName}. Based on this drive summary, give practical organization tips, cleanup ideas, and category recommendations in concise bullet points:\n" +
                "- Total active files: $totalFiles\n" +
                "- Total used storage: $totalUsedLabel\n" +
                "- Breakdown: $categorySummary"
        return try {
            val text = runWithFallback { model ->
                val acc = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        acc.append(delta)
                        onChunk(acc.toString())
                    }
                }
                acc.toString()
            }
            if (text.isNotBlank()) Result.success(text)
            else Result.failure(IllegalStateException("Empty insight response."))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Drive insight timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Drive insight failed", e)
            Result.failure(e)
        }
    }
}
