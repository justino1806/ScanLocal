package com.justin0.scanlocal

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.justin0.scanlocal.data.local.ScanDocumentEntity
import com.justin0.scanlocal.data.local.ScanLocalDatabase
import com.justin0.scanlocal.scanner.DocumentScannerHelper
import com.justin0.scanlocal.ui.components.DeletePdfBottomSheet
import com.justin0.scanlocal.ui.components.ExportPdfBottomSheet
import com.justin0.scanlocal.ui.components.PdfOptionsBottomSheet
import com.justin0.scanlocal.ui.components.RenamePdfBottomSheet
import com.justin0.scanlocal.ui.components.ScanDocUi
import com.justin0.scanlocal.ui.components.SourceBottomSheet
import com.justin0.scanlocal.ui.screens.HomeScreen
import com.justin0.scanlocal.ui.screens.PdfReaderScreen
import com.justin0.scanlocal.ui.screens.PdfReaderUi
import com.justin0.scanlocal.ui.theme.ScanLocalTheme
import com.justin0.scanlocal.util.PdfExportHelper
import com.justin0.scanlocal.util.PdfShareHelper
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
                var openDocumentId by remember { mutableStateOf<Long?>(null) }
                val readerDocument = remember(openDocumentId, entities) {
                    val id = openDocumentId ?: return@remember null
                    val entity = entities.firstOrNull { it.id == id } ?: return@remember null
                    PdfReaderUi(
                        id = entity.id,
                        title = entity.title,
                        file = File(entity.filePath),
                        pageCount = entity.pageCount,
                        sizeLabel = formatFileSize(entity.sizeBytes)
                    )
                }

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
                                        openDocumentId = newId
                                    }
                                }
                            }

                        }

                    }
                }
                var targetDocumentId by remember { mutableStateOf<Long?>(null) }
                var pendingExportDocId by rememberSaveable { mutableStateOf<Long?>(null) }
                var showOptionsSheet by remember { mutableStateOf(false) }
                var showRenameSheet by remember { mutableStateOf(false) }
                var showExportSheet by remember { mutableStateOf(false) }
                var isRenaming by remember { mutableStateOf(false) }
                var isExportingDownloads by remember { mutableStateOf(false) }
                var isSharing by remember { mutableStateOf(false) }
                var showDeleteSheet by remember { mutableStateOf(false) }
                val activeTarget = remember(targetDocumentId, entities) {
                    val id = targetDocumentId ?: return@remember null
                    entities.firstOrNull { it.id == id }
                }

                fun saveDocumentToDownloads(docId: Long) {
                    isExportingDownloads = true
                    lifecycleScope.launch(Dispatchers.IO) {
                        val entity = db.scanDocumentDao().getById(docId)
                        val result = if (entity != null) {
                            PdfExportHelper.saveToDownloads(
                                context = applicationContext,
                                sourceFile = File(entity.filePath),
                                rawTitle = entity.title,
                            )
                        } else {
                            Result.failure(IllegalStateException("Documento não encontrado."))
                        }
                        withContext(Dispatchers.Main) {
                            isExportingDownloads = false
                            showExportSheet = false
                            targetDocumentId = null
                            pendingExportDocId = null
                            result.onSuccess { savedName ->
                                Toast.makeText(
                                    this@MainActivity,
                                    "Salvo em Downloads/$savedName",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }.onFailure { error ->
                                Toast.makeText(
                                    this@MainActivity,
                                    error.localizedMessage ?: "Erro ao exportar para Downloads",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                }

                val exportDocumentLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.CreateDocument("application/pdf"),
                ) { uri ->
                    val docId = pendingExportDocId
                    pendingExportDocId = null
                    if (uri == null || docId == null) return@rememberLauncherForActivityResult

                    lifecycleScope.launch(Dispatchers.IO) {
                        val entity = db.scanDocumentDao().getById(docId)
                        val result = if (entity != null) {
                            PdfExportHelper.copyToUri(
                                context = applicationContext,
                                sourceFile = File(entity.filePath),
                                destinationUri = uri,
                            )
                        } else {
                            Result.failure(IllegalStateException("Documento não encontrado."))
                        }
                        withContext(Dispatchers.Main) {
                            result.onSuccess {
                                Toast.makeText(
                                    this@MainActivity,
                                    "PDF exportado com sucesso",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }.onFailure { error ->
                                Toast.makeText(
                                    this@MainActivity,
                                    error.localizedMessage ?: "Erro ao exportar PDF",
                                    Toast.LENGTH_LONG,
                                ).show()
                            }
                        }
                    }
                }

                val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    val docId = pendingExportDocId
                    if (granted && docId != null) {
                        saveDocumentToDownloads(docId)
                    } else {
                        pendingExportDocId = null
                        Toast.makeText(
                            this@MainActivity,
                            "Permissão negada. Use \"Escolher pasta\" para salvar o PDF.",
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }
                val currentDoc = readerDocument
                if (currentDoc != null) {
                    BackHandler { openDocumentId = null }

                    PdfReaderScreen(
                        document = currentDoc,
                        onBackClick = { openDocumentId = null },
                        onMoreClick = {
                            targetDocumentId = currentDoc.id
                            showOptionsSheet = true
                        },
                        onShareClick = {
                            if (isSharing) return@PdfReaderScreen
                            isSharing = true
                            lifecycleScope.launch(Dispatchers.IO) {
                                val result = PdfShareHelper.prepareShareUri(
                                    context = applicationContext,
                                    sourceFile = currentDoc.file,
                                    rawTitle = currentDoc.title,
                                )
                                withContext(Dispatchers.Main) {
                                    isSharing = false
                                    result.onSuccess { uri ->
                                        runCatching {
                                            startActivity(
                                                PdfShareHelper.createShareIntent(
                                                    uri = uri,
                                                    title = currentDoc.title,
                                                ),
                                            )
                                        }.onFailure {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "Nenhum app disponível para compartilhar PDF",
                                                Toast.LENGTH_LONG,
                                            ).show()
                                        }
                                    }.onFailure { error ->
                                        Toast.makeText(
                                            this@MainActivity,
                                            error.localizedMessage ?: "Erro ao compartilhar PDF",
                                            Toast.LENGTH_LONG,
                                        ).show()
                                    }
                                }
                            }
                        },
                        onExportClick = {
                            targetDocumentId = currentDoc.id
                            showExportSheet = true
                        },
                        onRenameClick = {
                            targetDocumentId = currentDoc.id
                            showRenameSheet = true
                        },
                        onDeleteClick = {
                            targetDocumentId = currentDoc.id
                            showOptionsSheet = false
                            showDeleteSheet = true
                        }
                    )
                } else {
                    HomeScreen(
                        documents = documents,
                        onNewScanClick = { showSourceSheet = true },
                        onMenuClick = {
                            Toast.makeText(this, "Ordenação em breve", Toast.LENGTH_SHORT).show()
                        },
                        onDocumentClick = { doc ->
                            openDocumentId = doc.id
                        },
                        onDocumentMoreClick = { doc ->
                            targetDocumentId = doc.id
                            showOptionsSheet = true
                        }
                    )
                }

                if (showOptionsSheet && activeTarget != null) {
                    PdfOptionsBottomSheet(
                        documentTitle = activeTarget.title,
                        onRenameClick = {
                            showOptionsSheet = false
                            showRenameSheet = true
                        },
                        onDeleteClick = {
                            showOptionsSheet = false
                            showDeleteSheet = true
                        },
                        onExportClick = {
                            showOptionsSheet = false
                            showExportSheet = true
                        },
                        onDismiss = {
                            showOptionsSheet = false
                            targetDocumentId = null
                        }
                    )
                }

                if (showRenameSheet && activeTarget != null) {
                    RenamePdfBottomSheet(
                        documentTitle = activeTarget.title,
                        isSaving = isRenaming,
                        onConfirmRename = { newTitle ->
                            val docId = activeTarget.id
                            isRenaming = true
                            lifecycleScope.launch(Dispatchers.IO) {
                                val result = runCatching {
                                    db.scanDocumentDao().updateTitle(docId, newTitle)
                                }
                                withContext(Dispatchers.Main) {
                                    isRenaming = false
                                    if (result.isSuccess) {
                                        showRenameSheet = false
                                        targetDocumentId = null
                                    } else {
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Erro ao renomear documento",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                            }
                        },
                        onDismiss = {
                            if (!isRenaming) {
                                showRenameSheet = false
                                targetDocumentId = null
                            }
                        }
                    )
                }

                if (showExportSheet && activeTarget != null) {
                    ExportPdfBottomSheet(
                        isExportingDownloads = isExportingDownloads,
                        onDownloadsClick = {
                            val docId = activeTarget.id
                            val needsLegacyPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                                ContextCompat.checkSelfPermission(
                                    this@MainActivity,
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                ) != PackageManager.PERMISSION_GRANTED

                            if (needsLegacyPermission) {
                                pendingExportDocId = docId
                                showExportSheet = false
                                targetDocumentId = null
                                legacyStoragePermissionLauncher.launch(
                                    Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                )
                            } else {
                                saveDocumentToDownloads(docId)
                            }
                        },
                        onChooseFolderClick = {
                            val suggestedName = PdfExportHelper.buildExportFileName(activeTarget.title)
                            pendingExportDocId = activeTarget.id
                            showExportSheet = false
                            targetDocumentId = null
                            exportDocumentLauncher.launch(suggestedName)
                        },
                        onDismiss = {
                            if (!isExportingDownloads) {
                                showExportSheet = false
                                targetDocumentId = null
                            }
                        },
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
                                    if (openDocumentId == docToDelete.id) {
                                        openDocumentId = null
                                    }
                                    targetDocumentId = null
                                    showOptionsSheet = false
                                    showDeleteSheet = false
                                }
                            }
                        },
                        onDismiss = {
                            showDeleteSheet = false
                            targetDocumentId = null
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
            val targetFile = java.io.File(scansDir, "ScanLocal_${System.currentTimeMillis()}.pdf")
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