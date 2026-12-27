package com.example.vnwidget

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Read-only access to the encrypted export, granted per share through the system share sheet
class BackupFileProvider : ContentProvider() {

    companion object {
        const val MIME = "application/octet-stream"
        private const val DIR = "backup"
        private val NAME_PATTERN = Regex("LichNhaMinh-\\d{4}-\\d{2}-\\d{2}\\.lnmbak")

        private fun dir(context: Context): File = File(context.cacheDir, DIR)

        fun write(context: Context, createdAt: Long, data: ByteArray): String {
            val dir = dir(context)
            dir.mkdirs()
            dir.listFiles()?.forEach { it.delete() }
            val day = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(createdAt))
            val name = "LichNhaMinh-$day.lnmbak"
            File(dir, name).writeBytes(data)
            return name
        }

        fun latest(context: Context): File? =
            dir(context).listFiles()?.filter { NAME_PATTERN.matches(it.name) }?.maxByOrNull { it.lastModified() }

        fun uriFor(context: Context, name: String): Uri =
            Uri.parse("content://${context.packageName}.backup_provider/$name")
    }

    private fun resolve(uri: Uri): File? {
        val ctx = context ?: return null
        val name = uri.pathSegments.singleOrNull() ?: return null
        if (!NAME_PATTERN.matches(name)) return null
        return File(dir(ctx), name).takeIf { it.isFile }
    }

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor? {
        val file = resolve(uri) ?: return null
        val cols = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        val cursor = MatrixCursor(cols, 1)
        cursor.addRow(
            cols.map { col ->
                when (col) {
                    OpenableColumns.DISPLAY_NAME -> file.name
                    OpenableColumns.SIZE -> file.length()
                    else -> null
                }
            }
        )
        return cursor
    }

    override fun getType(uri: Uri): String = MIME

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") {
            throw SecurityException("Read-only provider")
        }
        val file = resolve(uri) ?: throw FileNotFoundException("Backup file not found")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        throw UnsupportedOperationException("Read-only provider")
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int {
        throw UnsupportedOperationException("Read-only provider")
    }

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?
    ): Int {
        throw UnsupportedOperationException("Read-only provider")
    }
}
