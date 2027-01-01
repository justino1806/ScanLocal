package com.justin0.scanlocal.util

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException

object PdfExportHelper {
    private const val PDF_MIME_TYPE = "application/pdf"
    private const val PDF_EXTENSION = ".pdf"
    private const val FALLBACK_NAME = "ScanLocal_documento"
    private const val MAX_BASE_NAME_LENGTH = 100

    private val INVALID_FILE_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private val MULTI_WHITESPACE = Regex("\\s+")

    fun buildExportFileName(rawTitle: String): String {
        val withoutExtension = rawTitle
            .trim()
            .let { title ->
                if (title.endsWith(PDF_EXTENSION, ignoreCase = true)) {
                    title.dropLast(PDF_EXTENSION.length)
                } else {
                    title
                }
            }

        val sanitizedBase = withoutExtension
            .replace(INVALID_FILE_CHARS, " ")
            .replace(MULTI_WHITESPACE, " ")
            .trim()
            .trimEnd('.')
            .take(MAX_BASE_NAME_LENGTH)
            .ifBlank { FALLBACK_NAME }

        return "$sanitizedBase$PDF_EXTENSION"
    }

    fun saveToDownloads(
        context: Context,
        sourceFile: File,
        rawTitle: String,
    ): Result<String> = runCatching {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            throw IOException("Arquivo PDF local não encontrado.")
        }

        val fileName = buildExportFileName(rawTitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveToDownloadsMediaStore(context, sourceFile, fileName)
        } else {
            saveToDownloadsLegacy(context, sourceFile, fileName)
        }
    }

    fun copyToUri(
        context: Context,
        sourceFile: File,
        destinationUri: Uri,
    ): Result<Unit> = runCatching {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            throw IOException("Arquivo PDF local não encontrado.")
        }

        val outputStream = context.contentResolver.openOutputStream(destinationUri)
            ?: throw IOException("Não foi possível abrir o local selecionado.")

        outputStream.use { output ->
            sourceFile.inputStream().use { input ->
                input.copyTo(output)
            }
            output.flush()
        }
    }

    @androidx.annotation.RequiresApi(Build.VERSION_CODES.Q)
    private fun saveToDownloadsMediaStore(
        context: Context,
        sourceFile: File,
        fileName: String,
    ): String {
        val resolver = context.contentResolver
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, PDF_MIME_TYPE)
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }

        val itemUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
            ?: throw IOException("Não foi possível criar o arquivo em Downloads.")

        try {
            val outputStream = resolver.openOutputStream(itemUri)
                ?: throw IOException("Não foi possível gravar o arquivo em Downloads.")

            outputStream.use { output ->
                sourceFile.inputStream().use { input ->
                    input.copyTo(output)
                }
                output.flush()
            }

            val publishValues = ContentValues().apply {
                put(MediaStore.MediaColumns.IS_PENDING, 0)
            }
            resolver.update(itemUri, publishValues, null, null)

            return queryDisplayName(context, itemUri) ?: fileName
        } catch (error: Exception) {
            resolver.delete(itemUri, null, null)
            throw error
        }
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(
            uri,
            arrayOf(MediaStore.MediaColumns.DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    @Suppress("DEPRECATION")
    private fun saveToDownloadsLegacy(
        context: Context,
        sourceFile: File,
        fileName: String,
    ): String {
        val downloadsDir = Environment.getExternalStoragePublicDirectory(
            Environment.DIRECTORY_DOWNLOADS,
        )
        if (!downloadsDir.exists() && !downloadsDir.mkdirs()) {
            throw IOException("Não foi possível acessar a pasta Downloads.")
        }

        val targetFile = resolveUniqueFile(downloadsDir, fileName)
        try {
            sourceFile.inputStream().use { input ->
                targetFile.outputStream().use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
        } catch (error: Exception) {
            targetFile.delete()
            throw error
        }

        MediaScannerConnection.scanFile(
            context,
            arrayOf(targetFile.absolutePath),
            arrayOf(PDF_MIME_TYPE),
            null,
        )
        return targetFile.name
    }

    private fun resolveUniqueFile(directory: File, fileName: String): File {
        var candidate = File(directory, fileName)
        if (!candidate.exists()) return candidate

        val baseName = fileName.removeSuffix(PDF_EXTENSION)
        var index = 1
        while (candidate.exists()) {
            candidate = File(directory, "$baseName ($index)$PDF_EXTENSION")
            index++
        }
        return candidate
    }
}
