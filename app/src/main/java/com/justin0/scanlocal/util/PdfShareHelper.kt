package com.justin0.scanlocal.util

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

object PdfShareHelper {
    private const val PDF_MIME_TYPE = "application/pdf"
    private const val SHARED_CACHE_DIR = "shared"
    private const val MAX_CACHE_AGE_MS = 24L * 60L * 60L * 1000L

    fun prepareShareUri(
        context: Context,
        sourceFile: File,
        rawTitle: String,
    ): Result<Uri> = runCatching {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            throw IOException("Arquivo PDF local não encontrado.")
        }

        val shareDir = File(context.cacheDir, SHARED_CACHE_DIR).apply {
            if (!exists() && !mkdirs()) {
                throw IOException("Não foi possível preparar o arquivo para compartilhamento.")
            }
        }

        cleanupExpiredFiles(shareDir)

        val fileName = PdfExportHelper.buildExportFileName(rawTitle)
        val tempFile = File(shareDir, fileName)

        try {
            sourceFile.inputStream().use { input ->
                tempFile.outputStream().use { output ->
                    input.copyTo(output)
                    output.flush()
                }
            }
        } catch (error: Exception) {
            tempFile.delete()
            throw error
        }

        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile,
        )
    }

    fun createShareIntent(uri: Uri, title: String): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = PDF_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            clipData = ClipData.newRawUri(title, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Compartilhar PDF")
    }

    private fun cleanupExpiredFiles(directory: File) {
        val cutoff = System.currentTimeMillis() - MAX_CACHE_AGE_MS
        directory.listFiles()?.forEach { file ->
            if (file.isFile && file.lastModified() < cutoff) {
                file.delete()
            }
        }
    }
}
