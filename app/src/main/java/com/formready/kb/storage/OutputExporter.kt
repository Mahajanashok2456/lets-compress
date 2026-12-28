package com.formready.kb.storage

import android.app.DownloadManager
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.documentfile.provider.DocumentFile
import com.formready.kb.model.CompressionResult
import java.io.File

data class SavedFileEntry(
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val uri: Uri,
    val modifiedMillis: Long
)

object OutputExporter {

    fun saveAndPrepareShare(context: Context, result: CompressionResult): CompressionResult {
        val shareUri = writeToCacheForShare(context, result.fileName, result.bytes)

        val customTreeUri = SaveFolderStore.getSavedFolderUri(context)
        if (customTreeUri != null) {
            val savedCustom = saveToSafFolder(context, customTreeUri, result.fileName, result.mimeType, result.bytes)
            if (savedCustom != null) {
                return result.copy(
                    savedUri = savedCustom,
                    shareUri = shareUri,
                    savedLocationLabel = SaveFolderStore.getSavedFolderLabel(context)
                )
            }
        }

        val savedUri = saveToPublicDownloads(context, result.fileName, result.mimeType, result.bytes)
        return result.copy(
            savedUri = savedUri,
            shareUri = shareUri,
            savedLocationLabel = "Downloads/LetsCompress"
        )
    }

    private fun saveToSafFolder(
        context: Context,
        treeUri: Uri,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri? {
        return runCatching {
            val folder = DocumentFile.fromTreeUri(context, treeUri) ?: return null
            if (!folder.canWrite()) return null
            val uniqueName = ensureUniqueFileName(folder, fileName)
            val targetDoc = folder.createFile(mimeType, uniqueName) ?: return null
            context.contentResolver.openOutputStream(targetDoc.uri)?.use { it.write(bytes) }
                ?: return null
            targetDoc.uri
        }.getOrNull()
    }

    private fun ensureUniqueFileName(folder: DocumentFile, fileName: String): String {
        if (folder.findFile(fileName) == null) return fileName
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        return "${base}_${System.currentTimeMillis() % 10000}$ext"
    }

    private fun writeToCacheForShare(context: Context, fileName: String, bytes: ByteArray): Uri {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, fileName)
        file.writeBytes(bytes)
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun saveToPublicDownloads(
        context: Context,
        fileName: String,
        mimeType: String,
        bytes: ByteArray
    ): Uri? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/LetsCompress")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            resolver.openOutputStream(uri)?.use { it.write(bytes) }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            runCatching {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                    "LetsCompress"
                ).apply { mkdirs() }
                val outFile = File(dir, fileName)
                outFile.writeBytes(bytes)
                Uri.fromFile(outFile)
            }.getOrNull()
        }
    }

    /**
     * Tries to open the folder where compressed photos and PDFs are saved.
     * Returns true if a system file manager / Downloads activity was launched.
     */
    fun openSavedFolder(context: Context): Boolean {
        val customTreeUri = SaveFolderStore.getSavedFolderUri(context)
        if (customTreeUri != null) {
            val docId = runCatching { DocumentsContract.getTreeDocumentId(customTreeUri) }.getOrNull()
            val docUri = if (docId != null) {
                DocumentsContract.buildDocumentUriUsingTree(customTreeUri, docId)
            } else {
                customTreeUri
            }
            val dirIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(docUri, DocumentsContract.Document.MIME_TYPE_DIR)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, dirIntent)) return true

            val rawIntent = Intent(Intent.ACTION_VIEW).apply {
                data = docUri
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStartActivity(context, rawIntent)) return true
        }

        // Default Downloads/LetsCompress folder via ExternalStorage DocumentsProvider
        val downloadsSubfolderUri = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "primary:${Environment.DIRECTORY_DOWNLOADS}/LetsCompress"
        )
        val folderIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(downloadsSubfolderUri, DocumentsContract.Document.MIME_TYPE_DIR)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, folderIntent)) return true

        // Fallback to parent Downloads folder in ExternalStorage DocumentsProvider
        val downloadsRootUri = DocumentsContract.buildDocumentUri(
            "com.android.externalstorage.documents",
            "primary:${Environment.DIRECTORY_DOWNLOADS}"
        )
        val rootIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(downloadsRootUri, DocumentsContract.Document.MIME_TYPE_DIR)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, rootIntent)) return true

        // Fallback to Android's Downloads viewer
        val downloadsViewer = Intent(DownloadManager.ACTION_VIEW_DOWNLOADS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, downloadsViewer)
    }

    fun openSavedFile(context: Context, uri: Uri, mimeType: String): Boolean {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return tryStartActivity(context, Intent.createChooser(intent, "Open File"))
    }

    fun listSavedFiles(context: Context): List<SavedFileEntry> {
        val customTreeUri = SaveFolderStore.getSavedFolderUri(context)
        if (customTreeUri != null) {
            val folder = DocumentFile.fromTreeUri(context, customTreeUri)
            if (folder != null && folder.exists()) {
                return folder.listFiles()
                    .filter { it.isFile }
                    .map { doc ->
                        SavedFileEntry(
                            name = doc.name ?: "Compressed file",
                            sizeBytes = doc.length(),
                            mimeType = doc.type ?: guessMime(doc.name),
                            uri = doc.uri,
                            modifiedMillis = doc.lastModified()
                        )
                    }
                    .sortedByDescending { it.modifiedMillis }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val items = mutableListOf<SavedFileEntry>()
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.MIME_TYPE,
                MediaStore.Downloads.DATE_MODIFIED,
                MediaStore.Downloads.RELATIVE_PATH
            )
            val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf("%LetsCompress%")
            val sortOrder = "${MediaStore.Downloads.DATE_MODIFIED} DESC"

            runCatching {
                context.contentResolver.query(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                    val sizeCol = c.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                    val mimeCol = c.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.Downloads.DATE_MODIFIED)

                    while (c.moveToNext()) {
                        val id = c.getLong(idCol)
                        val name = c.getString(nameCol) ?: "File"
                        val size = c.getLong(sizeCol)
                        val mime = c.getString(mimeCol) ?: guessMime(name)
                        val mod = c.getLong(dateCol) * 1000L
                        val uri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)
                        items.add(SavedFileEntry(name, size, mime, uri, mod))
                    }
                }
            }
            return items
        }

        @Suppress("DEPRECATION")
        val legacyDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "LetsCompress"
        )
        return legacyDir.listFiles()
            ?.filter { it.isFile }
            ?.sortedByDescending { it.lastModified() }
            ?.map { file ->
                val uri = runCatching {
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                }.getOrElse { Uri.fromFile(file) }
                SavedFileEntry(
                    name = file.name,
                    sizeBytes = file.length(),
                    mimeType = guessMime(file.name),
                    uri = uri,
                    modifiedMillis = file.lastModified()
                )
            } ?: emptyList()
    }

    private fun guessMime(name: String?): String {
        return when {
            name?.endsWith(".pdf", ignoreCase = true) == true -> "application/pdf"
            else -> "image/jpeg"
        }
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchShareSheet(context: Context, uri: Uri, mimeType: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Compressed File"))
    }
}
