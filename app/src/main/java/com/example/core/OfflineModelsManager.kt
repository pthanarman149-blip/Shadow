package com.example.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.example.domain.DownloadedGgufModel
import com.example.domain.HudMode
import com.example.domain.ModelDownloadProgress
import com.example.domain.OpenSourceModelSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

private const val TAG = "OfflineModelsManager"

data class LocalServerProbeResult(
    val reachable: Boolean,
    val endpoint: String,
    val models: List<String>,
    val statusMessage: String
)

class OfflineModelsManager(private val context: Context) {

    private val modelsDir: File = File(context.filesDir, "gguf_models").apply {
        if (!exists()) mkdirs()
    }

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val inferenceClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .build()

    private val _downloadedModels = MutableStateFlow<List<DownloadedGgufModel>>(emptyList())
    val downloadedModels: StateFlow<List<DownloadedGgufModel>> = _downloadedModels.asStateFlow()

    private val _downloadProgress = MutableStateFlow<ModelDownloadProgress?>(null)
    val downloadProgress: StateFlow<ModelDownloadProgress?> = _downloadProgress.asStateFlow()

    val catalog: List<OpenSourceModelSpec> = listOf(
        OpenSourceModelSpec(
            id = "qwen3_0_6b",
            name = "Qwen3 0.6B Instruct",
            family = "Qwen",
            quant = "Q8_0",
            approxSizeLabel = "~639 MB",
            ramRequiredGb = "2 GB RAM",
            description = "Latest Qwen3 ultra-compact mobile model with strong reasoning & fast token output.",
            fileName = "Qwen3-0.6B-Q8_0.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen3-0.6B-GGUF/resolve/main/Qwen3-0.6B-Q8_0.gguf"
        ),
        OpenSourceModelSpec(
            id = "qwen25_coder_1_5b",
            name = "Qwen2.5-Coder 1.5B",
            family = "Qwen",
            quant = "Q4_K_M",
            approxSizeLabel = "~986 MB",
            ramRequiredGb = "3 GB RAM",
            description = "Open-source coding specialist for offline Kotlin, Python, and debugging God Mode.",
            fileName = "qwen2.5-coder-1.5b-instruct-q4_k_m.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-Coder-1.5B-Instruct-GGUF/resolve/main/qwen2.5-coder-1.5b-instruct-q4_k_m.gguf"
        ),
        OpenSourceModelSpec(
            id = "qwen25_0_5b",
            name = "Qwen2.5 0.5B Instruct",
            family = "Qwen",
            quant = "Q4_K_M",
            approxSizeLabel = "~398 MB",
            ramRequiredGb = "1.5 GB RAM",
            description = "Featherweight Qwen model built for instant response on budget phones.",
            fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf"
        ),
        OpenSourceModelSpec(
            id = "llama32_1b",
            name = "Llama 3.2 1B Instruct",
            family = "Llama",
            quant = "Q4_K_M",
            approxSizeLabel = "~770 MB",
            ramRequiredGb = "2.5 GB RAM",
            description = "Meta Llama 3.2 mobile-optimized open-weights assistant for general tasks.",
            fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf"
        ),
        OpenSourceModelSpec(
            id = "llama32_3b",
            name = "Llama 3.2 3B Instruct",
            family = "Llama",
            quant = "Q4_K_M",
            approxSizeLabel = "~2.02 GB",
            ramRequiredGb = "4+ GB RAM",
            description = "High-capability Llama 3.2 3B open-source model for flagship Android devices.",
            fileName = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf"
        ),
        OpenSourceModelSpec(
            id = "deepseek_r1_1_5b",
            name = "DeepSeek-R1 Qwen 1.5B",
            family = "DeepSeek",
            quant = "Q4_K_M",
            approxSizeLabel = "~1.12 GB",
            ramRequiredGb = "3 GB RAM",
            description = "Distilled chain-of-thought reasoning weights based on Qwen architecture.",
            fileName = "DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf",
            downloadUrl = "https://huggingface.co/bartowski/DeepSeek-R1-Distill-Qwen-1.5B-GGUF/resolve/main/DeepSeek-R1-Distill-Qwen-1.5B-Q4_K_M.gguf"
        )
    )

    init {
        refreshDownloadedModels()
    }

    fun refreshDownloadedModels() {
        val files = modelsDir.listFiles { f ->
            f.isFile && f.name.endsWith(".gguf", ignoreCase = true)
        }?.sortedByDescending { it.lastModified() }.orEmpty()

        _downloadedModels.value = files.map { parseGgufModel(it) }
    }

    private fun parseGgufModel(file: File): DownloadedGgufModel {
        var isValid = false
        var version = 0
        var tensorCount = 0L
        var kvCount = 0L

        if (file.length() >= 24L) {
            try {
                FileInputStream(file).use { fis ->
                    val header = ByteArray(24)
                    val read = fis.read(header)
                    if (read == 24) {
                        val magic = String(header, 0, 4, Charsets.US_ASCII)
                        if (magic == "GGUF") {
                            isValid = true
                            val buf = ByteBuffer.wrap(header, 4, 20).order(ByteOrder.LITTLE_ENDIAN)
                            version = buf.int
                            tensorCount = buf.long
                            kvCount = buf.long
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed reading GGUF header for ${file.name}: ${e.message}")
            }
        }

        return DownloadedGgufModel(
            fileName = file.name,
            filePath = file.absolutePath,
            sizeBytes = file.length(),
            isValidGguf = isValid,
            ggufVersion = version,
            tensorCount = tensorCount,
            kvCount = kvCount
        )
    }

    suspend fun downloadModel(spec: OpenSourceModelSpec): Result<DownloadedGgufModel> =
        downloadCustomGguf(id = spec.id, displayName = spec.name, fileName = spec.fileName, url = spec.downloadUrl)

    suspend fun downloadCustomGguf(
        id: String,
        displayName: String,
        fileName: String,
        url: String
    ): Result<DownloadedGgufModel> = withContext(Dispatchers.IO) {
        val safeName = fileName.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .let { if (it.endsWith(".gguf", ignoreCase = true)) it else "$it.gguf" }
        val partFile = File(modelsDir, "$safeName.part")
        val targetFile = File(modelsDir, safeName)

        _downloadProgress.value = ModelDownloadProgress(
            modelId = id,
            modelName = displayName,
            downloadedBytes = 0L,
            totalBytes = 0L,
            isDownloading = true
        )

        try {
            val request = Request.Builder()
                .url(url.trim())
                .addHeader("User-Agent", "UltronAI-Android/1.0")
                .build()

            downloadClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val msg = "Download rejected (HTTP ${response.code})."
                    _downloadProgress.value = ModelDownloadProgress(id, displayName, 0L, 0L, false, msg)
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty download stream.")
                )
                val totalBytes = body.contentLength().coerceAtLeast(0L)
                var downloaded = 0L
                val buffer = ByteArray(64 * 1024)
                var lastEmit = 0L

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            ensureActive()
                            val count = input.read(buffer)
                            if (count == -1) break
                            output.write(buffer, 0, count)
                            downloaded += count
                            val now = System.currentTimeMillis()
                            if (now - lastEmit > 180L) {
                                lastEmit = now
                                _downloadProgress.value = ModelDownloadProgress(
                                    modelId = id,
                                    modelName = displayName,
                                    downloadedBytes = downloaded,
                                    totalBytes = totalBytes,
                                    isDownloading = true
                                )
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (targetFile.exists()) targetFile.delete()
            if (!partFile.renameTo(targetFile)) {
                partFile.copyTo(targetFile, overwrite = true)
                partFile.delete()
            }

            val parsed = parseGgufModel(targetFile)
            refreshDownloadedModels()
            _downloadProgress.value = null
            Result.success(parsed)
        } catch (e: CancellationException) {
            partFile.delete()
            _downloadProgress.value = null
            throw e
        } catch (e: Exception) {
            partFile.delete()
            Log.e(TAG, "GGUF download failed", e)
            val err = e.localizedMessage ?: "Download failed."
            _downloadProgress.value = ModelDownloadProgress(id, displayName, 0L, 0L, false, err)
            Result.failure(e)
        }
    }

    suspend fun importLocalGguf(uri: Uri): Result<DownloadedGgufModel> = withContext(Dispatchers.IO) {
        try {
            var resolvedName = "imported_model_${System.currentTimeMillis()}.gguf"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameIndex >= 0) {
                    val candidate = cursor.getString(nameIndex)
                    if (!candidate.isNullOrBlank()) {
                        resolvedName = candidate.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                    }
                }
            }
            if (!resolvedName.endsWith(".gguf", ignoreCase = true)) {
                resolvedName = "$resolvedName.gguf"
            }

            val dest = File(modelsDir, resolvedName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output, bufferSize = 64 * 1024)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file."))

            val parsed = parseGgufModel(dest)
            refreshDownloadedModels()
            Result.success(parsed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun deleteModel(fileName: String): Boolean {
        val file = File(modelsDir, fileName)
        val deleted = file.exists() && file.delete()
        refreshDownloadedModels()
        return deleted
    }

    suspend fun probeLocalServer(baseUrl: String): LocalServerProbeResult = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().removeSuffix("/").ifBlank { "http://127.0.0.1:8080" }
        val discovered = mutableListOf<String>()

        // 1. Try OpenAI-compatible /v1/models (llama.cpp server, Llamafile, LM Studio)
        try {
            val req = Request.Builder().url("$clean/v1/models").get().build()
            inferenceClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val arr = JSONObject(body).optJSONArray("data")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val id = arr.optJSONObject(i)?.optString("id").orEmpty()
                            if (id.isNotBlank()) discovered.add(id)
                        }
                    }
                    return@withContext LocalServerProbeResult(
                        reachable = true,
                        endpoint = clean,
                        models = discovered,
                        statusMessage = "Connected to Llamafile / llama.cpp (${discovered.size} model(s) loaded)."
                    )
                }
            }
        } catch (_: Exception) {
        }

        // 2. Try Ollama /api/tags
        try {
            val req = Request.Builder().url("$clean/api/tags").get().build()
            inferenceClient.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) {
                    val body = resp.body?.string().orEmpty()
                    val arr = JSONObject(body).optJSONArray("models")
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val name = arr.optJSONObject(i)?.optString("name").orEmpty()
                            if (name.isNotBlank()) discovered.add(name)
                        }
                    }
                    return@withContext LocalServerProbeResult(
                        reachable = true,
                        endpoint = clean,
                        models = discovered,
                        statusMessage = "Connected to Ollama (${discovered.size} model(s) ready)."
                    )
                }
            }
        } catch (e: Exception) {
            return@withContext LocalServerProbeResult(
                reachable = false,
                endpoint = clean,
                models = emptyList(),
                statusMessage = "Server unreachable at $clean (${e.javaClass.simpleName}). Start llama-server or Ollama first."
            )
        }

        LocalServerProbeResult(
            reachable = false,
            endpoint = clean,
            models = emptyList(),
            statusMessage = "No compatible Llamafile / llama.cpp / Ollama API responded at $clean."
        )
    }

    suspend fun streamLocalInference(
        baseUrl: String,
        modelName: String,
        userPrompt: String,
        historyPairs: List<Pair<String, String>>,
        cerebroContext: String,
        godMode: Boolean,
        hudMode: HudMode,
        onChunk: (String) -> Unit
    ): String = withContext(Dispatchers.IO) {
        val clean = baseUrl.trim().removeSuffix("/").ifBlank { "http://127.0.0.1:8080" }
        val systemMsg = buildString {
            append("You are ULTRON, an autonomous cybernetic AI. Address the user strictly as Boss. ")
            append("Support English and Hinglish. Active HUD: ${hudMode.code}. ")
            if (godMode) append("Coding God Mode engaged: deliver clean production code and concise analysis. ")
            if (cerebroContext.isNotBlank()) append("\nMemory context:\n$cerebroContext")
        }

        val messages = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", systemMsg))
            historyPairs.takeLast(6).forEach { (role, text) ->
                val mappedRole = if (role == "model") "assistant" else "user"
                put(JSONObject().put("role", mappedRole).put("content", text))
            }
            put(JSONObject().put("role", "user").put("content", userPrompt))
        }

        val payload = JSONObject().apply {
            put("model", modelName.ifBlank { "qwen3" })
            put("messages", messages)
            put("stream", true)
            put("temperature", if (godMode) 0.2 else 0.65)
        }

        val req = Request.Builder()
            .url("$clean/v1/chat/completions")
            .addHeader("Content-Type", "application/json")
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .build()

        val accumulated = StringBuilder()
        inferenceClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException(
                    "Offline model server ($clean) returned HTTP ${resp.code}. Verify llama-server/Ollama is running."
                )
            }
            val body = resp.body ?: throw IllegalStateException("Empty stream from offline server.")
            BufferedReader(InputStreamReader(body.byteStream())).use { reader ->
                while (true) {
                    ensureActive()
                    val line = reader.readLine() ?: break
                    if (!line.startsWith("data:")) continue
                    val data = line.removePrefix("data:").trim()
                    if (data == "[DONE]") break
                    try {
                        val json = JSONObject(data)
                        val choices = json.optJSONArray("choices") ?: continue
                        val delta = choices.optJSONObject(0)?.optJSONObject("delta") ?: continue
                        val token = delta.optString("content", "")
                        if (token.isNotEmpty()) {
                            accumulated.append(token)
                            onChunk(accumulated.toString())
                        }
                    } catch (_: Exception) {
                    }
                }
            }
        }
        accumulated.toString()
    }
}
