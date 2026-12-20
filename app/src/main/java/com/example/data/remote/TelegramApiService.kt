package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class TgResponse<T>(
    val ok: Boolean,
    val result: T? = null,
    val description: String? = null,
    @Json(name = "error_code") val errorCode: Int? = null
)

@JsonClass(generateAdapter = true)
data class TgUser(
    val id: Long,
    @Json(name = "is_bot") val isBot: Boolean = true,
    @Json(name = "first_name") val firstName: String = "",
    val username: String? = null
)

@JsonClass(generateAdapter = true)
data class TgChat(
    val id: Long,
    val type: String = "",
    val title: String? = null,
    val username: String? = null,
    @Json(name = "first_name") val firstName: String? = null
)

@JsonClass(generateAdapter = true)
data class TgDocument(
    @Json(name = "file_id") val fileId: String,
    @Json(name = "file_unique_id") val fileUniqueId: String? = null,
    @Json(name = "file_name") val fileName: String? = null,
    @Json(name = "mime_type") val mimeType: String? = null,
    @Json(name = "file_size") val fileSize: Long? = null
)

@JsonClass(generateAdapter = true)
data class TgMessage(
    @Json(name = "message_id") val messageId: Long,
    val document: TgDocument? = null,
    val audio: TgDocument? = null,
    val video: TgDocument? = null,
    val photo: List<TgPhotoSize>? = null
) {
    val resolvedFileId: String?
        get() = document?.fileId ?: video?.fileId ?: audio?.fileId ?: photo?.lastOrNull()?.fileId
}

@JsonClass(generateAdapter = true)
data class TgPhotoSize(
    @Json(name = "file_id") val fileId: String,
    @Json(name = "file_size") val fileSize: Long? = null
)

@JsonClass(generateAdapter = true)
data class TgFile(
    @Json(name = "file_id") val fileId: String,
    @Json(name = "file_path") val filePath: String? = null,
    @Json(name = "file_size") val fileSize: Long? = null
)

class ProgressFileRequestBody(
    private val file: File,
    private val contentType: MediaType?,
    private val onProgress: (Float) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = contentType

    override fun contentLength(): Long = file.length()

    override fun writeTo(sink: BufferedSink) {
        val total = file.length().coerceAtLeast(1L)
        var uploaded = 0L
        file.source().use { source ->
            var read: Long
            while (source.read(sink.buffer, 8192L).also { read = it } != -1L) {
                uploaded += read
                sink.flush()
                onProgress((uploaded.toFloat() / total.toFloat()).coerceIn(0f, 1f))
            }
        }
    }
}

class TelegramApiService {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(25, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(180, TimeUnit.SECONDS)
        .build()

    private fun apiUrl(baseUrl: String, token: String, method: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/').ifEmpty { "https://api.telegram.org" }
        return "$cleanBase/bot${token.trim()}/$method"
    }

    private fun fileUrl(baseUrl: String, token: String, filePath: String): String {
        val cleanBase = baseUrl.trim().trimEnd('/').ifEmpty { "https://api.telegram.org" }
        return "$cleanBase/file/bot${token.trim()}/${filePath.trimStart('/')}"
    }

    suspend fun getMe(baseUrl: String, token: String): Result<TgUser> = withContext(Dispatchers.IO) {
        runCatching {
            val req = Request.Builder()
                .url(apiUrl(baseUrl, token, "getMe"))
                .get()
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val type = com.squareup.moshi.Types.newParameterizedType(
                    TgResponse::class.java,
                    TgUser::class.java
                )
                val parsed = moshi.adapter<TgResponse<TgUser>>(type).fromJson(body)
                if (parsed?.ok == true && parsed.result != null) {
                    parsed.result
                } else {
                    error(parsed?.description ?: "驗證 Bot Token 失敗 (HTTP ${resp.code})")
                }
            }
        }
    }

    suspend fun getChat(baseUrl: String, token: String, chatId: String): Result<TgChat> =
        withContext(Dispatchers.IO) {
            runCatching {
                val form = okhttp3.FormBody.Builder()
                    .add("chat_id", chatId.trim())
                    .build()
                val req = Request.Builder()
                    .url(apiUrl(baseUrl, token, "getChat"))
                    .post(form)
                    .build()
                client.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    val type = com.squareup.moshi.Types.newParameterizedType(
                        TgResponse::class.java,
                        TgChat::class.java
                    )
                    val parsed = moshi.adapter<TgResponse<TgChat>>(type).fromJson(body)
                    if (parsed?.ok == true && parsed.result != null) {
                        parsed.result
                    } else {
                        error(parsed?.description ?: "無法存取指定頻道 / 對話 ID")
                    }
                }
            }
        }

    suspend fun uploadDocument(
        baseUrl: String,
        token: String,
        chatId: String,
        file: File,
        displayName: String,
        mimeType: String,
        caption: String,
        onProgress: (Float) -> Unit
    ): Result<TgMessage> = withContext(Dispatchers.IO) {
        runCatching {
            val mediaType = mimeType.toMediaTypeOrNull() ?: "application/octet-stream".toMediaTypeOrNull()
            val fileBody = ProgressFileRequestBody(file, mediaType, onProgress)
            val multipart = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("chat_id", chatId.trim())
                .addFormDataPart("caption", caption)
                .addFormDataPart("document", displayName, fileBody)
                .build()
            val req = Request.Builder()
                .url(apiUrl(baseUrl, token, "sendDocument"))
                .post(multipart)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val type = com.squareup.moshi.Types.newParameterizedType(
                    TgResponse::class.java,
                    TgMessage::class.java
                )
                val parsed = moshi.adapter<TgResponse<TgMessage>>(type).fromJson(body)
                if (parsed?.ok == true && parsed.result != null) {
                    parsed.result
                } else {
                    error(parsed?.description ?: "Telegram 上傳失敗 (HTTP ${resp.code})")
                }
            }
        }
    }

    suspend fun downloadFile(
        baseUrl: String,
        token: String,
        fileId: String,
        destFile: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val form = okhttp3.FormBody.Builder()
                .add("file_id", fileId)
                .build()
            val metaReq = Request.Builder()
                .url(apiUrl(baseUrl, token, "getFile"))
                .post(form)
                .build()
            val filePath = client.newCall(metaReq).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val type = com.squareup.moshi.Types.newParameterizedType(
                    TgResponse::class.java,
                    TgFile::class.java
                )
                val parsed = moshi.adapter<TgResponse<TgFile>>(type).fromJson(body)
                if (parsed?.ok == true && !parsed.result?.filePath.isNullOrBlank()) {
                    parsed.result!!.filePath!!
                } else {
                    error(parsed?.description ?: "取得檔案下載路徑失敗")
                }
            }

            val dlReq = Request.Builder()
                .url(fileUrl(baseUrl, token, filePath))
                .get()
                .build()
            client.newCall(dlReq).execute().use { resp ->
                if (!resp.isSuccessful) error("下載失敗 (HTTP ${resp.code})")
                val body = resp.body ?: error("檔案內容為空")
                val total = body.contentLength().coerceAtLeast(1L)
                var received = 0L
                destFile.parentFile?.mkdirs()
                body.byteStream().use { input ->
                    FileOutputStream(destFile).use { output ->
                        val buf = ByteArray(8192)
                        var n: Int
                        while (input.read(buf).also { n = it } != -1) {
                            output.write(buf, 0, n)
                            received += n
                            onProgress((received.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                }
                destFile
            }
        }
    }

    suspend fun deleteMessage(
        baseUrl: String,
        token: String,
        chatId: String,
        messageId: Long
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        runCatching {
            val form = okhttp3.FormBody.Builder()
                .add("chat_id", chatId.trim())
                .add("message_id", messageId.toString())
                .build()
            val req = Request.Builder()
                .url(apiUrl(baseUrl, token, "deleteMessage"))
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                val type = com.squareup.moshi.Types.newParameterizedType(
                    TgResponse::class.java,
                    Boolean::class.javaObjectType
                )
                val parsed = moshi.adapter<TgResponse<Boolean>>(type).fromJson(body)
                parsed?.ok == true
            }
        }
    }
}
