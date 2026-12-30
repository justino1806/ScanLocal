package com.justin0.scanlocal.ui.screens

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.justin0.scanlocal.ui.components.ReaderBottomBar
import com.justin0.scanlocal.ui.theme.AccentBlue
import com.justin0.scanlocal.ui.theme.BgPrimary
import com.justin0.scanlocal.ui.theme.BorderHairline
import com.justin0.scanlocal.ui.theme.SurfaceCard
import com.justin0.scanlocal.ui.theme.TextPrimary
import com.justin0.scanlocal.ui.theme.TextSecondary
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PdfReaderUi(
    val id: Long,
    val title: String,
    val file: File,
    val pageCount: Int,
    val sizeLabel: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfReaderScreen(
    document: PdfReaderUi,
    onBackClick: () -> Unit,
    onMoreClick: () -> Unit,
    onShareClick: () -> Unit,
    onExportClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val renderMutex = remember { Mutex() }
    var rendererHolder by remember(document.file.absolutePath) {
        mutableStateOf<PdfRendererHolder?>(null)
    }
    var pageCount by remember(document.file.absolutePath, document.pageCount) {
        mutableIntStateOf(document.pageCount)
    }
    var loadError by remember(document.file.absolutePath) {
        mutableStateOf(false)
    }

    DisposableEffect(document.file.absolutePath) {
        var holder: PdfRendererHolder? = null
        try {
            if (document.file.exists()) {
                val pfd = ParcelFileDescriptor.open(
                    document.file,
                    ParcelFileDescriptor.MODE_READ_ONLY
                )
                val renderer = PdfRenderer(pfd)
                holder = PdfRendererHolder(pfd = pfd, renderer = renderer)
                rendererHolder = holder
                pageCount = renderer.pageCount
                loadError = false
            } else {
                loadError = true
            }
        } catch (_: Exception) {
            loadError = true
        }

        onDispose {
            rendererHolder = null
            holder?.close()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = BgPrimary,
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        Surface(
                            modifier = Modifier
                                .padding(start = 12.dp)
                                .size(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, BorderHairline)
                        ) {
                            IconButton(onClick = onBackClick) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "Voltar",
                                    tint = TextPrimary
                                )
                            }
                        }
                    },
                    title = {
                        Column(modifier = Modifier.padding(start = 8.dp)) {
                            Text(
                                text = document.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$pageCount páginas · ${document.sizeLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    actions = {
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceCard,
                            border = BorderStroke(1.dp, BorderHairline)
                        ) {
                            IconButton(onClick = onMoreClick) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "Mais opções",
                                    tint = TextPrimary
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = BgPrimary)
                )
                HorizontalDivider(thickness = 1.dp, color = BorderHairline)
            }
        },
        bottomBar = {
            ReaderBottomBar(
                onShareClick = onShareClick,
                onExportClick = onExportClick,
                onRenameClick = onRenameClick,
                onDeleteClick = onDeleteClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PDF LOCAL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = AccentBlue
                    )
                    Text(
                        text = "$pageCount páginas",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            if (loadError || rendererHolder == null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderHairline)
                    ) {
                        Text(
                            text = "Não foi possível abrir este PDF local.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(20.dp)
                        )
                    }
                }
            } else {
                items(count = pageCount, key = { index -> index }) { index ->
                    PdfPageCard(
                        pageIndex = index,
                        pageCount = pageCount,
                        holder = rendererHolder!!,
                        mutex = renderMutex
                    )
                }
            }
        }
    }
}

@Composable
private fun PdfPageCard(
    pageIndex: Int,
    pageCount: Int,
    holder: PdfRendererHolder,
    mutex: Mutex
) {
    var bitmap by remember(holder, pageIndex) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(holder, pageIndex) {
        bitmap = withContext(Dispatchers.IO) {
            mutex.withLock {
                holder.renderer.openPage(pageIndex).use { page ->
                    val widthPx = 1080
                    val scale = widthPx.toFloat() / page.width.toFloat()
                    val heightPx = (page.height * scale).toInt().coerceAtLeast(1)
                    val out = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                    page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out
                }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            color = SurfaceCard,
            border = BorderStroke(1.dp, BorderHairline)
        ) {
            val currentBitmap = bitmap
            if (currentBitmap != null) {
                Image(
                    bitmap = currentBitmap.asImageBitmap(),
                    contentDescription = "Página ${pageIndex + 1} de $pageCount",
                    contentScale = ContentScale.FillWidth,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(0.72f),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = AccentBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Página ${pageIndex + 1} de $pageCount",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

private class PdfRendererHolder(
    private val pfd: ParcelFileDescriptor,
    val renderer: PdfRenderer
) {
    fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
    }
}