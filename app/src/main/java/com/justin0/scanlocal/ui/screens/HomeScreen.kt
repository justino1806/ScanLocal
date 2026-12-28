package com.justin0.scanlocal.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.justin0.scanlocal.R
import com.justin0.scanlocal.ui.components.DocCard
import com.justin0.scanlocal.ui.components.LocalStorageBanner
import com.justin0.scanlocal.ui.components.ScanDocUi
import com.justin0.scanlocal.ui.components.ScanTopBar
import com.justin0.scanlocal.ui.theme.AccentBlue
import com.justin0.scanlocal.ui.theme.BgPrimary
import com.justin0.scanlocal.ui.theme.BorderHairline
import com.justin0.scanlocal.ui.theme.SurfaceCard
import com.justin0.scanlocal.ui.theme.SurfaceElevated
import com.justin0.scanlocal.ui.theme.TextPrimary
import com.justin0.scanlocal.ui.theme.TextSecondary

@Composable
fun HomeScreen(
    documents: List<ScanDocUi>,
    onNewScanClick: () -> Unit,
    onMenuClick: () -> Unit,
    onDocumentClick: (ScanDocUi) -> Unit,
    onDocumentMoreClick: (ScanDocUi) -> Unit,
    modifier: Modifier = Modifier
) {
    val isEmpty = documents.isEmpty()

    Scaffold(
        modifier = modifier,
        containerColor = BgPrimary,
        topBar = {
            ScanTopBar(
                showMenu = !isEmpty,
                onMenuClick = onMenuClick
            )
        },
        floatingActionButton = {
            if (!isEmpty) {
                ExtendedFloatingActionButton(
                    onClick = onNewScanClick,
                    containerColor = AccentBlue,
                    contentColor = TextPrimary,
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text("Novo Scan", fontWeight = FontWeight.Medium) }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (isEmpty) 24.dp else 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LibraryHeader(isEmpty = isEmpty)
            }

            if (isEmpty) {
                item {
                    EmptyLibraryCard(onNewScanClick = onNewScanClick)
                }
            } else {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Recentes",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "${documents.size} PDFs",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                items(documents, key = { it.id }) { doc ->
                    DocCard(
                        doc = doc,
                        onClick = { onDocumentClick(doc) },
                        onMoreClick = { onDocumentMoreClick(doc) }
                    )
                }
            }

            item {
                LocalStorageBanner()
            }
        }
    }
}

@Composable
private fun LibraryHeader(isEmpty: Boolean) {
    Column(modifier = Modifier.padding(bottom = 4.dp)) {
        Text(
            text = "BIBLIOTECA LOCAL",
            style = MaterialTheme.typography.labelSmall.copy(
                letterSpacing = 1.6.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = TextSecondary
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Meus documentos",
            style = MaterialTheme.typography.headlineMedium,
            color = TextPrimary,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = if (isEmpty) {
                "Seus PDFs aparecem aqui."
            } else {
                "Seus PDFs, só neste dispositivo."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    onNewScanClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderHairline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(16.dp),
                color = SurfaceElevated,
                border = BorderStroke(1.dp, AccentBlue.copy(alpha = 0.45f))
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_scanlocal3),
                    contentDescription = "ScanLocal",
                    tint = Color.Unspecified,
                    modifier = Modifier.padding(7.dp)
                )
                /*Icon(
                    imageVector = Icons.Outlined.CropFree,
                    contentDescription = null,
                    tint = AccentBlue,
                    modifier = Modifier.padding(16.dp)
                )*/
            }
            Text(
                text = "Nenhum PDF salvo ainda",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Escaneie recibos, RG ou folhas sem internet.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onNewScanClick,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentBlue,
                    contentColor = TextPrimary
                )
            ) {
                Text("Novo Scan", fontWeight = FontWeight.Medium)
            }
        }
    }
}