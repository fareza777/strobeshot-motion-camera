package com.f7developer.strobeshot.data

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SavedCreation(
    val id: String,
    val createdAtMs: Long,
    val compositeFileName: String,
    val width: Int,
    val height: Int,
    val frameCount: Int,
    val publicImageUri: String? = null,
    val exports: Map<String, String> = emptyMap(),
)

/** Local creation library. Images are kept in app storage for reliability and mirrored to MediaStore when possible. */
class CreationRepository(private val context: Context) {

    private val creationsDir = File(context.filesDir, "creations").apply { mkdirs() }
    private val exportsDir = File(context.filesDir, "exports").apply { mkdirs() }
    private val indexFile = File(creationsDir, "index.json")
    private val tempIndexFile = File(creationsDir, "index.json.tmp")

    private val _creations = MutableStateFlow(loadIndex())
    val creations: StateFlow<List<SavedCreation>> = _creations.asStateFlow()

    suspend fun saveComposite(bitmap: Bitmap, frameCount: Int): SavedCreation = withContext(Dispatchers.IO) {
        val createdAt = System.currentTimeMillis()
        val id = creationId(createdAt)
        val fileName = "$id.png"
        val file = File(creationsDir, fileName)
        file.outputStream().buffered().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
        }
        val publicUri = runCatching {
            publishFileToMediaStore(
                source = file,
                displayName = fileName,
                mimeType = "image/png",
                collection = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                relativePath = Environment.DIRECTORY_PICTURES + "/StrobeShot",
            )?.toString()
        }.getOrNull()

        val creation = SavedCreation(
            id = id,
            createdAtMs = createdAt,
            compositeFileName = fileName,
            width = bitmap.width,
            height = bitmap.height,
            frameCount = frameCount,
            publicImageUri = publicUri,
        )
        upsertCreation(creation)
        creation
    }

    suspend fun registerExport(creationId: String, file: File, kind: String): String? = withContext(Dispatchers.IO) {
        val creation = _creations.value.firstOrNull { it.id == creationId } ?: return@withContext null
        val updated = creation.copy(exports = creation.exports + (kind to file.name))
        upsertCreation(updated)
        file.name
    }

    suspend fun publishExport(file: File, mimeType: String): String? = withContext(Dispatchers.IO) {
        val isVideo = mimeType.startsWith("video/")
        val collection = if (isVideo) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        }
        val relativePath = if (isVideo) {
            Environment.DIRECTORY_MOVIES + "/StrobeShot"
        } else {
            Environment.DIRECTORY_PICTURES + "/StrobeShot"
        }
        runCatching {
            publishFileToMediaStore(file, file.name, mimeType, collection, relativePath)?.toString()
        }.getOrNull()
    }

    fun newExportFile(extension: String): File {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        return File(exportsDir, "strobeshot_${stamp}_${UUID.randomUUID().toString().take(8)}.$extension")
    }

    fun compositeFile(creation: SavedCreation): File = File(creationsDir, creation.compositeFileName)

    fun exportFile(fileName: String): File = File(exportsDir, fileName)

    fun shareUri(file: File): Uri {
        return FileProvider.getUriForFile(context, context.packageName + ".fileprovider", file)
    }

    suspend fun deleteCreation(id: String) = withContext(Dispatchers.IO) {
        val existing = _creations.value.firstOrNull { it.id == id } ?: return@withContext
        compositeFile(existing).delete()
        existing.exports.values.forEach { exportFile(it).delete() }
        synchronized(this@CreationRepository) {
            _creations.value = _creations.value.filterNot { it.id == id }
            writeIndex(_creations.value)
        }
    }

    private fun upsertCreation(creation: SavedCreation) {
        synchronized(this) {
            _creations.value = listOf(creation) + _creations.value.filterNot { it.id == creation.id }
            writeIndex(_creations.value)
        }
    }

    private fun loadIndex(): List<SavedCreation> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val root = JSONObject(indexFile.readText())
            val items = root.optJSONArray("items") ?: JSONArray()
            buildList {
                for (i in 0 until items.length()) {
                    val item = items.optJSONObject(i) ?: continue
                    val exportObject = item.optJSONObject("exports") ?: JSONObject()
                    val exports = mutableMapOf<String, String>()
                    exportObject.keys().forEach { key -> exports[key] = exportObject.optString(key) }
                    add(
                        SavedCreation(
                            id = item.optString("id"),
                            createdAtMs = item.optLong("createdAtMs"),
                            compositeFileName = item.optString("compositeFileName"),
                            width = item.optInt("width"),
                            height = item.optInt("height"),
                            frameCount = item.optInt("frameCount"),
                            publicImageUri = item.optString("publicImageUri").ifBlank { null },
                            exports = exports,
                        )
                    )
                }
            }.filter { it.id.isNotBlank() && File(creationsDir, it.compositeFileName).exists() }
        }.getOrElse { emptyList() }
    }

    private fun writeIndex(items: List<SavedCreation>) {
        val array = JSONArray()
        items.forEach { item ->
            val exports = JSONObject()
            item.exports.forEach { (key, value) -> exports.put(key, value) }
            array.put(
                JSONObject()
                    .put("id", item.id)
                    .put("createdAtMs", item.createdAtMs)
                    .put("compositeFileName", item.compositeFileName)
                    .put("width", item.width)
                    .put("height", item.height)
                    .put("frameCount", item.frameCount)
                    .put("publicImageUri", item.publicImageUri ?: "")
                    .put("exports", exports)
            )
        }
        val text = JSONObject().put("version", 1).put("items", array).toString()
        tempIndexFile.writeText(text)
        if (!tempIndexFile.renameTo(indexFile)) {
            indexFile.writeText(text)
            tempIndexFile.delete()
        }
    }

    private fun publishFileToMediaStore(
        source: File,
        displayName: String,
        mimeType: String,
        collection: Uri,
        relativePath: String,
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val uri = context.contentResolver.insert(collection, values) ?: return null
            context.contentResolver.openOutputStream(uri)?.use { output ->
                source.inputStream().use { input -> input.copyTo(output) }
            } ?: return null
            values.clear()
            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
            uri
        } else {
            val publicDir = File(Environment.getExternalStoragePublicDirectory(
                if (relativePath.contains(Environment.DIRECTORY_MOVIES)) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
            ), "StrobeShot").apply { mkdirs() }
            val target = File(publicDir, displayName)
            source.inputStream().use { input -> target.outputStream().use { output -> input.copyTo(output) } }
            val values = ContentValues().apply {
                put(MediaStore.MediaColumns.DATA, target.absolutePath)
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            }
            context.contentResolver.insert(collection, values) ?: Uri.fromFile(target)
        }
    }

    private fun creationId(timeMs: Long): String {
        return "strobeshot_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(timeMs))
    }
}
