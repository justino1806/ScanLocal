package com.justin0.scanlocal

import android.os.Bundle
import android.text.format.Formatter.formatFileSize
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.justin0.scanlocal.data.local.ScanDocumentEntity
import com.justin0.scanlocal.data.local.ScanLocalDatabase
import com.justin0.scanlocal.scanner.DocumentScannerHelper
import com.justin0.scanlocal.ui.components.DeletePdfBottomSheet
import com.justin0.scanlocal.ui.components.PdfOptionsBottomSheet
import com.justin0.scanlocal.ui.components.ScanDocUi
import com.justin0.scanlocal.ui.components.SourceBottomSheet
import com.justin0.scanlocal.ui.screens.HomeScreen
import com.justin0.scanlocal.ui.screens.PdfReaderScreen
import com.justin0.scanlocal.ui.screens.PdfReaderUi
import com.justin0.scanlocal.ui.theme.ScanLocalTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScanLocalTheme {
                //var documents by remember { mutableStateOf(emptyList<ScanDocUi>()) }
                var showSourceSheet by remember { mutableStateOf(false) }
                //var readerDocument by remember { mutableStateOf<PdfReaderUi?>(null) }

                val db = remember { ScanLocalDatabase.getInstance(applicationContext) }
                val entities by db.scanDocumentDao().observeAll().collectAsState(initial = emptyList())

                val documents = remember(entities) {
                    entities.map { entity ->
                        ScanDocUi(
                            id = entity.id,
                            title = entity.title,
                            dateLabel = formatDocDate(entity.createdAtEpochMs),
                            pageCount = entity.pageCount,
                            sizeLabel = formatFileSize(entity.sizeBytes),
                            //filePath = entity.filePath
                        )
                    }
                }
                var readerDocument by remember { mutableStateOf<PdfReaderUi?>(null) }

                val scannerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                        val pdfUri = scanResult?.pdf?.uri
                        val pageCount = scanResult?.pdf?.pageCount ?: 0

                        if (pdfUri != null) {
                            val savedFile = copyPdfToInternalStorage(pdfUri)
                            if (savedFile != null) {
                                val entity = ScanDocumentEntity(
                                    title = savedFile.nameWithoutExtension,
                                    filePath = savedFile.absolutePath,
                                    pageCount = pageCount.coerceAtLeast(1),
                                    sizeBytes = savedFile.length(),
                                    createdAtEpochMs = System.currentTimeMillis()
                                )
                                lifecycleScope.launch(Dispatchers.IO) {
                                    val newId = db.scanDocumentDao().insert(entity)
                                    withContext(Dispatchers.Main) {
                                        readerDocument = PdfReaderUi(
                                            id = newId,
                                            title = entity.title,
                                            file = savedFile,
                                            pageCount = entity.pageCount,
                                            sizeLabel = formatFileSize(entity.sizeBytes)
                                        )
                                    }
                                }
                            }

                        }

                    }
                }
                var targetDocument by remember { mutableStateOf<ScanDocumentEntity?>(null) }
                var showOptionsSheet by remember { mutableStateOf(false) }
                var showDeleteSheet by remember { mutableStateOf(false) }
                val currentDoc = readerDocument
                if (currentDoc != null) {
                    BackHandler { readerDocument = null }

                    PdfReaderScreen(
                        document = currentDoc,
                        onBackClick = { readerDocument = null },
                        onMoreClick = {
                            targetDocument = entities.firstOrNull { it.filePath == currentDoc.file.absolutePath }
                            showOptionsSheet = true
                        },
                        onShareClick = {
                            Toast.makeText(this, "Compartilhar em breve", Toast.LENGTH_SHORT).show()
                        },
                        onExportClick = {
                            Toast.makeText(this, "Exportar em breve", Toast.LENGTH_SHORT).show()
                        },
                        onRenameClick = {
                            Toast.makeText(this, "Renomear em breve", Toast.LENGTH_SHORT).show()
                        },
                        onDeleteClick = {
                            targetDocument = entities.firstOrNull { it.filePath == currentDoc.file.absolutePath }
                            showOptionsSheet = false
                            showDeleteSheet = true
                        }
                    )
                }else{
                    HomeScreen(
                        documents = documents,
                        onNewScanClick = { showSourceSheet = true },
                        onMenuClick = {
                            Toast.makeText(this, "Ordenação em breve", Toast.LENGTH_SHORT).show()
                        },
                        onDocumentClick = { doc ->
                            //val file = java.io.File(doc.filePath)
                            val entity = entities.firstOrNull { it.id == doc.id } ?: return@HomeScreen
                            readerDocument = PdfReaderUi(
                                id = entity.id,
                                title = doc.title,
                                file = java.io.File(entity.filePath),
                                pageCount = doc.pageCount,
                                sizeLabel = doc.sizeLabel
                            )
                        },
                        onDocumentMoreClick = { doc ->
                            targetDocument = entities.firstOrNull { it.id == doc.id }
                            showOptionsSheet = true
                        }
                    )
                }

//                var targetDocument by remember { mutableStateOf<ScanDocumentEntity?>(null) }
//                var showOptionsSheet by remember { mutableStateOf(false) }
//                var showDeleteSheet by remember { mutableStateOf(false) }

                val activeTarget = targetDocument
                if (showOptionsSheet && activeTarget != null) {
                    PdfOptionsBottomSheet(
                        documentTitle = activeTarget.title,
                        onRenameClick = {
                            showOptionsSheet = false
                            // proximo
                        },
                        onDeleteClick = {
                            showOptionsSheet = false
                            showDeleteSheet = true
                        },
                        onExportClick = {
                            showOptionsSheet = false
                            //proximo
                        },
                        onDismiss = {
                            showOptionsSheet = false
                            //Proximo
                        }
                    )
                }

                if (showDeleteSheet && activeTarget != null) {
                    DeletePdfBottomSheet(
                        documentTitle = activeTarget.title,
                        onConfirmDelete = {
                            val docToDelete = activeTarget
                            lifecycleScope.launch(Dispatchers.IO) {
                                runCatching { File(docToDelete.filePath).delete() }
                                db.scanDocumentDao().deleteById(docToDelete.id)
                                withContext(Dispatchers.Main) {
                                    if (readerDocument?.file?.absolutePath == docToDelete.filePath) {
                                        readerDocument = null
                                    }
                                    targetDocument = null
                                    showOptionsSheet = false
                                    showDeleteSheet = false
                                }
                            }
                        },
                        onDismiss = {
                            showDeleteSheet = false
                            targetDocument = null
                        }
                    )
                }



                if (showSourceSheet) {
                    SourceBottomSheet(
                        onDismiss = { showSourceSheet = false },
                        onCameraClick = {
                            DocumentScannerHelper.startScan(
                                activity = this,
                                onIntentReady = { intentSender ->
                                    scannerLauncher.launch(
                                        IntentSenderRequest.Builder(intentSender).build()
                                    )
                                },
                                onFailure = { error ->
                                    Toast.makeText(
                                        this,
                                        "Erro ao abrir scanner: ${error.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            )
                        },
                        onGalleryClick = {
                            DocumentScannerHelper.startScan(
                                activity = this,
                                onIntentReady = { intentSender ->
                                    scannerLauncher.launch(
                                        IntentSenderRequest.Builder(intentSender).build()
                                    )
                                },
                                onFailure = { error ->
                                    Toast.makeText(
                                        this,
                                        "Erro ao abrir galeria: ${error.localizedMessage}",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            )
                        }
                    )
                }
            }
        }
    }
    private fun copyPdfToInternalStorage(uri: android.net.Uri): java.io.File? {
        return try {
            val scansDir = java.io.File(filesDir, "scans").apply { mkdirs() }
            val targetFile = java.io.File(scansDir, "Scan_${System.currentTimeMillis()}.pdf")
            contentResolver.openInputStream(uri)?.use { input ->
                targetFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            targetFile
        } catch (_: Exception) {
            null
        }
    }

    private fun formatFileSize(bytes: Long): String {
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) {
            String.format(java.util.Locale.getDefault(), "%.1f MB", mb)
        } else {
            val kb = (bytes / 1024.0).coerceAtLeast(1.0)
            String.format(java.util.Locale.getDefault(), "%.0f KB", kb)
        }
    }

    private fun formatDocDate(epochMs: Long): String {
        val formatter = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale("pt", "BR"))
        return formatter.format(java.util.Date(epochMs))
    }
}