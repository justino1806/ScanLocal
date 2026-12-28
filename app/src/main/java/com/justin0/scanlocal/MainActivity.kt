package com.justin0.scanlocal

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.justin0.scanlocal.scanner.DocumentScannerHelper
import com.justin0.scanlocal.ui.components.ScanDocUi
import com.justin0.scanlocal.ui.components.SourceBottomSheet
import com.justin0.scanlocal.ui.screens.HomeScreen
import com.justin0.scanlocal.ui.theme.ScanLocalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ScanLocalTheme {
                var documents by remember { mutableStateOf(emptyList<ScanDocUi>()) }
                var showSourceSheet by remember { mutableStateOf(false) }

                val scannerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartIntentSenderForResult()
                ) { result ->
                    if (result.resultCode == RESULT_OK) {
                        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
                        val pdfUri = scanResult?.pdf?.uri
                        val pageCount = scanResult?.pdf?.pageCount ?: 0

                        if (pdfUri != null) {
                            Toast.makeText(
                                this,
                                "PDF gerado ($pageCount pág.): ${pdfUri.lastPathSegment}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                HomeScreen(
                    documents = documents,
                    onNewScanClick = { showSourceSheet = true },
                    onMenuClick = {
                        Toast.makeText(this, "Ordenação em breve", Toast.LENGTH_SHORT).show()
                    },
                    onDocumentClick = { doc ->
                        Toast.makeText(this, "Abrir ${doc.title}", Toast.LENGTH_SHORT).show()
                    },
                    onDocumentMoreClick = { doc ->
                        Toast.makeText(this, "Opções de ${doc.title}", Toast.LENGTH_SHORT).show()
                    }
                )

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
}