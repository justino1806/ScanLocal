package com.justin0.scanlocal.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.justin0.scanlocal.ui.theme.BorderHairline
import com.justin0.scanlocal.ui.theme.SurfaceCard
import com.justin0.scanlocal.ui.theme.TextPrimary

private val DangerRed = Color(0xFFEF4444)

@Composable
fun ReaderBottomBar(
    onShareClick: () -> Unit,
    onExportClick: () -> Unit,
    onRenameClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SurfaceCard
    ) {
        Column {
            HorizontalDivider(thickness = 1.dp, color = BorderHairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReaderActionItem(
                    icon = Icons.Outlined.IosShare,
                    label = "Compartilhar",
                    tint = TextPrimary,
                    onClick = onShareClick,
                    modifier = Modifier.weight(1f)
                )
                ReaderActionItem(
                    icon = Icons.Outlined.FileDownload,
                    label = "Exportar",
                    tint = TextPrimary,
                    onClick = onExportClick,
                    modifier = Modifier.weight(1f)
                )
                ReaderActionItem(
                    icon = Icons.Outlined.DriveFileRenameOutline,
                    label = "Renomear",
                    tint = TextPrimary,
                    onClick = onRenameClick,
                    modifier = Modifier.weight(1f)
                )
                ReaderActionItem(
                    icon = Icons.Outlined.DeleteOutline,
                    label = "Excluir",
                    tint = DangerRed,
                    onClick = onDeleteClick,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ReaderActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}