package com.justin0.scanlocal.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CropFree
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.justin0.scanlocal.ui.theme.AccentBlue
import com.justin0.scanlocal.ui.theme.BgPrimary
import com.justin0.scanlocal.R
import com.justin0.scanlocal.ui.theme.BorderHairline
import com.justin0.scanlocal.ui.theme.SurfaceCard
import com.justin0.scanlocal.ui.theme.SurfaceElevated
import com.justin0.scanlocal.ui.theme.TextPrimary
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanTopBar(
    showMenu: Boolean,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TopAppBar(
        modifier = modifier,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(34.dp),
                    shape = RoundedCornerShape(10.dp),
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
                        modifier = Modifier.padding(7.dp)
                    )*/
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "ScanLocal",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))

            }
        },
        actions = {
            OfflineBadge(modifier = Modifier.padding(end = if (showMenu) 4.dp else 12.dp))
            if (showMenu) {
                IconButton(onClick = onMenuClick) {
                    Icon(
                        painter = painterResource(id = R.drawable.sort),
                        contentDescription = "Ordenar ou opções",
                        tint = TextPrimary
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = BgPrimary)
    )
}

@Composable
private fun OfflineBadge(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = SurfaceCard,
        border = BorderStroke(1.dp, BorderHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(Color(0xFF22C55E), CircleShape)
            )
            Text(
                text = "Offline",
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary
            )
        }
    }
}