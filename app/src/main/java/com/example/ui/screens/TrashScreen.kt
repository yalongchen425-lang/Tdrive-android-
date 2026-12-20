package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.FileEntity
import com.example.data.util.FileUtils
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.components.TrashFileRow
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalDesignTokens

@Composable
fun TrashScreen(
    trashedFiles: List<FileEntity>,
    categories: List<CategoryEntity>,
    onRestore: (FileEntity) -> Unit,
    onRestoreAll: () -> Unit,
    onDeletePermanently: (FileEntity) -> Unit,
    onEmptyTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tokens = LocalDesignTokens.current
    val catMap = remember(categories) { categories.associateBy { it.id } }
    val trashBytes = remember(trashedFiles) { trashedFiles.sumOf { it.sizeBytes } }
    var pendingPermDelete by remember { mutableStateOf<FileEntity?>(null) }
    var showEmptyConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = strings.trashTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${trashedFiles.size} · ${FileUtils.formatBytes(trashBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "刪除的檔案會先移至此處，可隨時點擊綠色圖示還原，或點擊紅色圖示永久刪除（同時嘗試移除 Telegram 訊息）。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (trashedFiles.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onRestoreAll,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_all_btn"),
                            shape = RoundedCornerShape(tokens.buttonCorner)
                        ) {
                            Icon(Icons.Rounded.RestoreFromTrash, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.restoreAll)
                        }
                        Button(
                            onClick = { showEmptyConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = DangerRed),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("empty_trash_btn"),
                            shape = RoundedCornerShape(tokens.buttonCorner)
                        ) {
                            Icon(Icons.Rounded.DeleteForever, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.emptyTrash)
                        }
                    }
                }
            }
        }

        if (trashedFiles.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_trash),
                        contentDescription = strings.emptyTrashTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth(0.76f)
                            .height(210.dp)
                            .clip(RoundedCornerShape(tokens.cardCorner))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.emptyTrashTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.emptyTrashDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(trashedFiles, key = { it.id }) { file ->
                TrashFileRow(
                    file = file,
                    category = catMap[file.categoryId],
                    onRestore = { onRestore(file) },
                    onDeletePermanently = { pendingPermDelete = file }
                )
            }
        }
    }

    pendingPermDelete?.let { target ->
        ConfirmDangerDialog(
            title = "永久刪除檔案？",
            message = "「${target.name}」將被永久刪除且無法復原（若已同步至 Telegram 也會嘗試移除雲端訊息）。",
            confirmText = "永久刪除",
            onDismiss = { pendingPermDelete = null },
            onConfirm = {
                onDeletePermanently(target)
                pendingPermDelete = null
            }
        )
    }

    if (showEmptyConfirm) {
        ConfirmDangerDialog(
            title = "清空回收桶？",
            message = "即將永久刪除 ${trashedFiles.size} 個檔案（共 ${FileUtils.formatBytes(trashBytes)}），此操作無法復原。",
            confirmText = "全部永久刪除",
            onDismiss = { showEmptyConfirm = false },
            onConfirm = {
                onEmptyTrash()
                showEmptyConfirm = false
            }
        )
    }
}
