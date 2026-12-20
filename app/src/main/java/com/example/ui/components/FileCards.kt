package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.RestoreFromTrash
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.data.local.CategoryEntity
import com.example.data.local.FileEntity
import com.example.data.model.CategoryIcons
import com.example.data.model.PreviewKind
import com.example.data.util.FileUtils
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.StarGold
import com.example.ui.theme.SuccessGreen
import java.io.File

@Composable
fun FileGridCard(
    file: FileEntity,
    category: CategoryEntity?,
    onPreview: () -> Unit,
    onToggleStar: () -> Unit,
    onAiAnalyze: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onDeleteToTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDesignTokens.current
    val catColor = Color(category?.colorHex ?: 0xFF0282C1)
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview)
            .testTag("file_grid_card_${file.id}"),
        shape = RoundedCornerShape(if (tokens.isWinUi3) 8.dp else 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isWinUi3) 0.dp else 0.5.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Thumbnail Preview Area
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.22f)
                    .background(catColor.copy(alpha = 0.08f))
            ) {
                FileThumbnailContent(
                    file = file,
                    catColor = catColor,
                    iconKey = category?.iconKey ?: "other"
                )

                // Sync Badge (Top Left)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = if (file.isSyncedToTelegram) Icons.Rounded.CloudDone else Icons.Outlined.CloudOff,
                            contentDescription = if (file.isSyncedToTelegram) "已同步 Telegram" else "本地暫存",
                            tint = if (file.isSyncedToTelegram) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = file.extension.uppercase().ifBlank { "FILE" }.take(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Star button (Top Right, full 48dp touch target)
                IconButton(
                    onClick = onToggleStar,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .testTag("star_btn_${file.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (file.isStarred) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                            contentDescription = if (file.isStarred) "取消星號" else "加入星號",
                            tint = if (file.isStarred) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Metadata
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 10.dp)
            ) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    minLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(catColor)
                    )
                    Text(
                        text = category?.name ?: "其他",
                        style = MaterialTheme.typography.labelSmall,
                        color = catColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Text(
                        text = "· ${FileUtils.formatBytes(file.sizeBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }

            // Direct Action Bar: Prominent Delete + Download + Overflow Menu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Directly visible Prominent Delete Button (48dp target!)
                IconButton(
                    onClick = onDeleteToTrash,
                    modifier = Modifier.testTag("delete_btn_${file.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DangerRed.copy(alpha = 0.11f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = "刪除 ${file.name}",
                            tint = DangerRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onAiAnalyze,
                        modifier = Modifier.testTag("ai_btn_${file.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Gemini AI 分析 ${file.name}",
                            tint = Color(0xFF4F46E5),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier.testTag("download_btn_${file.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "下載 ${file.name}",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box {
                        IconButton(
                            onClick = { menuExpanded = true },
                            modifier = Modifier.testTag("more_btn_${file.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MoreVert,
                                contentDescription = "更多操作",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        FileOverflowMenu(
                            expanded = menuExpanded,
                            onDismiss = { menuExpanded = false },
                            onAiAnalyze = {
                                menuExpanded = false
                                onAiAnalyze()
                            },
                            onShare = {
                                menuExpanded = false
                                onShare()
                            },
                            onRename = {
                                menuExpanded = false
                                onRename()
                            },
                            onMove = {
                                menuExpanded = false
                                onMove()
                            },
                            onDownload = {
                                menuExpanded = false
                                onDownload()
                            },
                            onDelete = {
                                menuExpanded = false
                                onDeleteToTrash()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FileListRow(
    file: FileEntity,
    category: CategoryEntity?,
    onPreview: () -> Unit,
    onToggleStar: () -> Unit,
    onAiAnalyze: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDownload: () -> Unit,
    onShare: () -> Unit,
    onDeleteToTrash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDesignTokens.current
    val catColor = Color(category?.colorHex ?: 0xFF0282C1)
    var menuExpanded by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onPreview)
            .testTag("file_list_row_${file.id}"),
        shape = RoundedCornerShape(if (tokens.isWinUi3) 8.dp else 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                FileThumbnailContent(
                    file = file,
                    catColor = catColor,
                    iconKey = category?.iconKey ?: "other",
                    compact = true
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = catColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = category?.name ?: "其他",
                            style = MaterialTheme.typography.labelSmall,
                            color = catColor,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = FileUtils.formatBytes(file.sizeBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "· ${FileUtils.formatShortDate(file.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onAiAnalyze,
                modifier = Modifier.testTag("list_ai_btn_${file.id}")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = "Gemini AI 分析",
                    tint = Color(0xFF4F46E5),
                    modifier = Modifier.size(19.dp)
                )
            }

            IconButton(
                onClick = onToggleStar,
                modifier = Modifier.testTag("list_star_btn_${file.id}")
            ) {
                Icon(
                    imageVector = if (file.isStarred) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (file.isStarred) "取消星號" else "加入星號",
                    tint = if (file.isStarred) StarGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Directly visible Prominent Delete Button
            IconButton(
                onClick = onDeleteToTrash,
                modifier = Modifier.testTag("list_delete_btn_${file.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DangerRed.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = "刪除 ${file.name}",
                        tint = DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "更多操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                FileOverflowMenu(
                    expanded = menuExpanded,
                    onDismiss = { menuExpanded = false },
                    onAiAnalyze = {
                        menuExpanded = false
                        onAiAnalyze()
                    },
                    onShare = {
                        menuExpanded = false
                        onShare()
                    },
                    onRename = {
                        menuExpanded = false
                        onRename()
                    },
                    onMove = {
                        menuExpanded = false
                        onMove()
                    },
                    onDownload = {
                        menuExpanded = false
                        onDownload()
                    },
                    onDelete = {
                        menuExpanded = false
                        onDeleteToTrash()
                    }
                )
            }
        }
    }
}

@Composable
fun TrashFileRow(
    file: FileEntity,
    category: CategoryEntity?,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    modifier: Modifier = Modifier
) {
    val catColor = Color(category?.colorHex ?: 0xFF64748B)
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("trash_file_row_${file.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(catColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                FileThumbnailContent(
                    file = file,
                    catColor = catColor,
                    iconKey = category?.iconKey ?: "other",
                    compact = true
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${FileUtils.formatBytes(file.sizeBytes)} · 刪除於 ${
                        FileUtils.formatShortDate(file.trashedAt ?: file.updatedAt)
                    }",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onRestore,
                modifier = Modifier.testTag("restore_btn_${file.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SuccessGreen.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestoreFromTrash,
                        contentDescription = "還原 ${file.name}",
                        tint = SuccessGreen,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            IconButton(
                onClick = onDeletePermanently,
                modifier = Modifier.testTag("perm_delete_btn_${file.id}")
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DangerRed.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteForever,
                        contentDescription = "永久刪除 ${file.name}",
                        tint = DangerRed,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FileThumbnailContent(
    file: FileEntity,
    catColor: Color,
    iconKey: String,
    compact: Boolean = false
) {
    val previewKind = FileUtils.resolvePreviewKind(file.mimeType, file.extension)
    val localExists = remember(file.localPath) {
        val f = File(file.localPath)
        f.exists() && f.length() > 0L
    }

    if (previewKind == PreviewKind.IMAGE && localExists) {
        val ctx = LocalContext.current
        AsyncImage(
            model = ImageRequest.Builder(ctx)
                .data(File(file.localPath))
                .crossfade(true)
                .build(),
            contentDescription = file.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(
                            catColor.copy(alpha = 0.18f),
                            catColor.copy(alpha = 0.06f)
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            val icon = when (previewKind) {
                PreviewKind.PDF -> Icons.Rounded.PictureAsPdf
                PreviewKind.VIDEO -> Icons.Rounded.PlayCircleFilled
                else -> CategoryIcons.resolve(iconKey)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = icon,
                    contentDescription = file.name,
                    tint = catColor,
                    modifier = Modifier.size(if (compact) 26.dp else 44.dp)
                )
                if (!compact && file.extension.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = ".${file.extension.lowercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMono,
                            fontWeight = FontWeight.Bold
                        ),
                        color = catColor.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun FileOverflowMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    onAiAnalyze: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMove: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss
    ) {
        DropdownMenuItem(
            text = { Text("Gemini AI 分析 / 翻譯") },
            leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF4F46E5)) },
            onClick = onAiAnalyze
        )
        DropdownMenuItem(
            text = { Text("下載到裝置") },
            leadingIcon = { Icon(Icons.Rounded.Download, null) },
            onClick = onDownload
        )
        DropdownMenuItem(
            text = { Text("分享檔案") },
            leadingIcon = { Icon(Icons.Rounded.Share, null) },
            onClick = onShare
        )
        DropdownMenuItem(
            text = { Text("重新命名") },
            leadingIcon = { Icon(Icons.Rounded.Edit, null) },
            onClick = onRename
        )
        DropdownMenuItem(
            text = { Text("移動分類") },
            leadingIcon = { Icon(Icons.Rounded.DriveFileMove, null) },
            onClick = onMove
        )
        DropdownMenuItem(
            text = { Text("移至回收桶", color = DangerRed) },
            leadingIcon = { Icon(Icons.Rounded.Delete, null, tint = DangerRed) },
            onClick = onDelete
        )
    }
}
