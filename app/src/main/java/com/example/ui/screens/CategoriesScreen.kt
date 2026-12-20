package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.CategoryEntity
import com.example.data.model.CategoryIcons
import com.example.data.util.FileUtils
import com.example.ui.CategoryStats
import com.example.ui.components.CategoryEditorDialog
import com.example.ui.components.ConfirmDangerDialog
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDesignTokens

@Composable
fun CategoriesScreen(
    stats: List<CategoryStats>,
    totalUsedBytes: Long,
    isWideScreen: Boolean,
    onSelectCategory: (CategoryEntity) -> Unit,
    onCreateCategory: (name: String, colorHex: Long, iconKey: String) -> Unit,
    onUpdateCategory: (CategoryEntity, name: String, colorHex: Long, iconKey: String) -> Unit,
    onDeleteCategory: (CategoryEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tokens = LocalDesignTokens.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var deletingCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val columns = if (isWideScreen) GridCells.Adaptive(minSize = 230.dp) else GridCells.Fixed(2)

    LazyVerticalGrid(
        columns = columns,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.categoriesTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.categoriesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    modifier = Modifier.testTag("create_category_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.createCategory)
                }
            }
        }

        items(stats, key = { it.category.id }) { stat ->
            val cat = stat.category
            val catColor = Color(cat.colorHex)
            val pct = if (totalUsedBytes > 0L) stat.shareOfUsed else 0f

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectCategory(cat) }
                    .testTag("manage_cat_card_${cat.id}"),
                shape = RoundedCornerShape(tokens.cardCorner),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(catColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIcons.resolve(cat.iconKey),
                                contentDescription = cat.name,
                                tint = catColor,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (cat.isSystem) MaterialTheme.colorScheme.surfaceVariant
                            else catColor.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (cat.isSystem) "系統" else "自訂",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cat.isSystem) MaterialTheme.colorScheme.onSurfaceVariant else catColor,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = cat.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${stat.fileCount} 個檔案 · ${FileUtils.formatBytes(stat.totalBytes)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        if (pct > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(pct.coerceIn(0.05f, 1f))
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(catColor)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "佔已用空間 ${FileUtils.formatPercent(pct)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
                        color = catColor
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = { editingCategory = cat },
                            modifier = Modifier.testTag("edit_cat_btn_${cat.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "編輯 ${cat.name}",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (!cat.isSystem) {
                            IconButton(
                                onClick = { deletingCategory = cat },
                                modifier = Modifier.testTag("delete_cat_btn_${cat.id}")
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = "刪除 ${cat.name}",
                                    tint = DangerRed,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CategoryEditorDialog(
            onDismiss = { showCreateDialog = false },
            onSave = { name, color, icon ->
                onCreateCategory(name, color, icon)
                showCreateDialog = false
            }
        )
    }

    editingCategory?.let { target ->
        CategoryEditorDialog(
            existing = target,
            onDismiss = { editingCategory = null },
            onSave = { name, color, icon ->
                onUpdateCategory(target, name, color, icon)
                editingCategory = null
            }
        )
    }

    deletingCategory?.let { target ->
        ConfirmDangerDialog(
            title = "刪除自訂分類？",
            message = "確定要刪除「${target.name}」嗎？此分類內的檔案不會消失，會自動移動到「其他」分類。",
            confirmText = "確定刪除",
            onDismiss = { deletingCategory = null },
            onConfirm = {
                onDeleteCategory(target)
                deletingCategory = null
            }
        )
    }
}
