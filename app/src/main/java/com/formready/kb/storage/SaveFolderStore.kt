package com.formready.kb.storage

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * Remembers the user's chosen save folder once via Storage Access Framework (SAF),
 * so every future photo/PDF export stores into that folder automatically.
 */
object SaveFolderStore {
    private const val PREFS_NAME = "formready_prefs"
    private const val KEY_TREE_URI = "saved_folder_tree_uri"
    private const val KEY_FOLDER_LABEL = "saved_folder_label"

    fun saveFolderUri(context: Context, treeUri: Uri): String {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        }
        val doc = DocumentFile.fromTreeUri(context, treeUri)
        val label = doc?.name?.takeIf { it.isNotBlank() } ?: "Selected Folder"

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TREE_URI, treeUri.toString())
            .putString(KEY_FOLDER_LABEL, label)
            .apply()

        return label
    }

    fun getSavedFolderUri(context: Context): Uri? {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_TREE_URI, null) ?: return null
        val uri = Uri.parse(raw)
        val hasPerm = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        return if (hasPerm) uri else null
    }

    fun getSavedFolderLabel(context: Context): String {
        if (getSavedFolderUri(context) == null) return "Downloads/LetsCompress"
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FOLDER_LABEL, "Selected Folder") ?: "Selected Folder"
    }

    fun clearSavedFolder(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .remove(KEY_TREE_URI)
            .remove(KEY_FOLDER_LABEL)
            .apply()
    }
}
