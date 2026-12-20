package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.data.model.ViewMode
import com.example.ui.DriveUiState
import com.example.ui.components.CategoryQuickCardsRow
import com.example.ui.components.FileGridCard
import com.example.ui.components.FileListRow
import com.example.ui.components.StorageHeroCard
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalDesignTokens

@Composable
fun DriveScreen(
    uiState: DriveUiState,
    isExpandedDesktop: Boolean,
    isStarredOnly: Boolean,
    onSelectCategory: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDriveAi: () -> Unit,
    onPreview: (FileEntity) -> Unit,
    onAiAnalyze: (FileEntity) -> Unit,
    onToggleStar: (FileEntity) -> Unit,
    onRename: (FileEntity) -> Unit,
    onMove: (FileEntity) -> Unit,
    onDownload: (FileEntity) -> Unit,
    onShare: (FileEntity) -> Unit,
    onDeleteToTrash: (FileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDesignTokens.current
    val catMap = remember(uiState.categories) { uiState.categories.associateBy { it.id } }
    val selectedCat = uiState.selectedCategoryId?.let { catMap[it] }

    if (isExpandedDesktop && !isStarredOnly) {
        Row(
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(350.dp)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(top = 12.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StorageHeroCard(
                    totalQuotaBytes = uiState.config.totalQuotaBytes,
                    usedBytes = uiState.totalUsedBytes,
                    freeBytes = uiState.freeBytes,
                    usedRatio = uiState.usedRatio,
                    categoryStats = uiState.categoryStats,
                    config = uiState.config,
                    trashedCount = uiState.trashedFiles.size,
                    selectedCategoryId = uiState.selectedCategoryId,
                    onSelectCategory = onSelectCategory,
                    onOpenSettings = onOpenSettings,
                    onOpenTrash = onOpenTrash,
                    onOpenDriveAi = onOpenDriveAi,
                    compactMode = true
                )

                Text(
                    text = LocalAppStrings.current.fileCategories,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    uiState.categoryStats.forEach { stat ->
                        val active = uiState.selectedCategoryId == stat.category.id
                        val c = androidx.compose.ui.graphics.Color(stat.category.colorHex)
                        Surface(
                            onClick = { onSelectCategory(if (active) null else stat.category.id) },
                            shape = RoundedCornerShape(if (tokens.isWinUi3) 6.dp else 14.dp),
                            color = if (active) c.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (active) c else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(c)
                                )
                                Text(
                                    text = stat.category.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "${stat.fileCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            FileBrowserGrid(
                uiState = uiState,
                isStarredOnly = false,
                showInlineDashboard = false,
                selectedCatName = selectedCat?.name,
                columns = if (uiState.config.viewMode == ViewMode.GRID) {
                    GridCells.Adaptive(minSize = 192.dp)
                } else {
                    GridCells.Fixed(1)
                },
                catMap = catMap,
                onSelectCategory = onSelectCategory,
                onSearchChange = onSearchChange,
                onToggleViewMode = onToggleViewMode,
                onOpenSort = onOpenSort,
                onOpenUpload = onOpenUpload,
                onOpenSettings = onOpenSettings,
                onOpenTrash = onOpenTrash,
                onOpenDriveAi = onOpenDriveAi,
                onPreview = onPreview,
                onAiAnalyze = onAiAnalyze,
                onToggleStar = onToggleStar,
                onRename = onRename,
                onMove = onMove,
                onDownload = onDownload,
                onShare = onShare,
                onDeleteToTrash = onDeleteToTrash,
                modifier = Modifier.weight(1f)
            )
        }
    } else {
        FileBrowserGrid(
            uiState = uiState,
            isStarredOnly = isStarredOnly,
            showInlineDashboard = !isStarredOnly,
            selectedCatName = selectedCat?.name,
            columns = if (uiState.config.viewMode == ViewMode.GRID) {
                GridCells.Adaptive(minSize = 160.dp)
            } else {
                GridCells.Fixed(1)
            },
            catMap = catMap,
            onSelectCategory = onSelectCategory,
            onSearchChange = onSearchChange,
            onToggleViewMode = onToggleViewMode,
            onOpenSort = onOpenSort,
            onOpenUpload = onOpenUpload,
            onOpenSettings = onOpenSettings,
            onOpenTrash = onOpenTrash,
            onOpenDriveAi = onOpenDriveAi,
            onPreview = onPreview,
            onAiAnalyze = onAiAnalyze,
            onToggleStar = onToggleStar,
            onRename = onRename,
            onMove = onMove,
            onDownload = onDownload,
            onShare = onShare,
            onDeleteToTrash = onDeleteToTrash,
            modifier = modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp)
        )
    }
}

@Composable
private fun FileBrowserGrid(
    uiState: DriveUiState,
    isStarredOnly: Boolean,
    showInlineDashboard: Boolean,
    selectedCatName: String?,
    columns: GridCells,
    catMap: Map<String, CategoryEntity>,
    onSelectCategory: (String?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenUpload: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDriveAi: () -> Unit,
    onPreview: (FileEntity) -> Unit,
    onAiAnalyze: (FileEntity) -> Unit,
    onToggleStar: (FileEntity) -> Unit,
    onRename: (FileEntity) -> Unit,
    onMove: (FileEntity) -> Unit,
    onDownload: (FileEntity) -> Unit,
    onShare: (FileEntity) -> Unit,
    onDeleteToTrash: (FileEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tokens = LocalDesignTokens.current

    LazyVerticalGrid(
        columns = columns,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 10.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (showInlineDashboard) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                StorageHeroCard(
                    totalQuotaBytes = uiState.config.totalQuotaBytes,
                    usedBytes = uiState.totalUsedBytes,
                    freeBytes = uiState.freeBytes,
                    usedRatio = uiState.usedRatio,
                    categoryStats = uiState.categoryStats,
                    config = uiState.config,
                    trashedCount = uiState.trashedFiles.size,
                    selectedCategoryId = uiState.selectedCategoryId,
                    onSelectCategory = onSelectCategory,
                    onOpenSettings = onOpenSettings,
                    onOpenTrash = onOpenTrash,
                    onOpenDriveAi = onOpenDriveAi
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.fileCategories,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (selectedCatName != null) {
                            Surface(
                                onClick = { onSelectCategory(null) },
                                shape = RoundedCornerShape(tokens.chipCorner),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = selectedCatName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    }
                    CategoryQuickCardsRow(
                        categoryStats = uiState.categoryStats,
                        selectedCategoryId = uiState.selectedCategoryId,
                        onSelectCategory = onSelectCategory
                    )
                }
            }
        } else if (isStarredOnly) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    Text(
                        text = strings.starredFiles,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text(strings.searchPlaceholder) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Rounded.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(if (tokens.isWinUi3) 6.dp else 18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = buildString {
                            append(
                                when {
                                    isStarredOnly -> strings.starredFiles
                                    selectedCatName != null -> selectedCatName
                                    else -> strings.allFiles
                                }
                            )
                            append(" (${uiState.displayedFiles.size})")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            onClick = onOpenSort,
                            shape = RoundedCornerShape(if (tokens.isWinUi3) 6.dp else 12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.testTag("sort_btn")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Sort,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "${uiState.config.sortField.label}${if (uiState.config.sortAscending) "↑" else "↓"}",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }

                        IconButton(
                            onClick = onToggleViewMode,
                            modifier = Modifier.testTag("view_mode_toggle_btn")
                        ) {
                            Icon(
                                imageVector = if (uiState.config.viewMode == ViewMode.GRID) {
                                    Icons.AutoMirrored.Rounded.ViewList
                                } else {
                                    Icons.Rounded.GridView
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }

        if (uiState.displayedFiles.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_drive),
                        contentDescription = strings.emptyDriveTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth(0.78f)
                            .height(190.dp)
                            .clip(RoundedCornerShape(tokens.cardCorner))
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = strings.emptyDriveTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.emptyDriveDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!isStarredOnly && uiState.searchQuery.isBlank() && uiState.selectedCategoryId == null) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onUploadClick(onOpenUpload),
                                shape = RoundedCornerShape(tokens.buttonCorner),
                                modifier = Modifier.testTag("empty_upload_btn")
                            ) {
                                Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.uploadFile)
                            }
                            if (!uiState.config.isConnected) {
                                OutlinedButton(
                                    onClick = onOpenSettings,
                                    shape = RoundedCornerShape(tokens.buttonCorner),
                                    modifier = Modifier.testTag("empty_settings_btn")
                                ) {
                                    Icon(Icons.Rounded.Settings, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.connectBot)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            items(uiState.displayedFiles, key = { it.id }) { file ->
                val cat = catMap[file.categoryId]
                if (uiState.config.viewMode == ViewMode.GRID) {
                    FileGridCard(
                        file = file,
                        category = cat,
                        onPreview = { onPreview(file) },
                        onToggleStar = { onToggleStar(file) },
                        onAiAnalyze = { onAiAnalyze(file) },
                        onRename = { onRename(file) },
                        onMove = { onMove(file) },
                        onDownload = { onDownload(file) },
                        onShare = { onShare(file) },
                        onDeleteToTrash = { onDeleteToTrash(file) }
                    )
                } else {
                    FileListRow(
                        file = file,
                        category = cat,
                        onPreview = { onPreview(file) },
                        onToggleStar = { onToggleStar(file) },
                        onAiAnalyze = { onAiAnalyze(file) },
                        onRename = { onRename(file) },
                        onMove = { onMove(file) },
                        onDownload = { onDownload(file) },
                        onShare = { onShare(file) },
                        onDeleteToTrash = { onDeleteToTrash(file) }
                    )
                }
            }
        }
    }
}

private fun onUploadClick(action: () -> Unit): () -> Unit = action
