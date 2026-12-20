package com.example.ui

import android.app.Activity
import android.content.ClipDescription
import android.content.Context
import android.content.ContextWrapper
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.toAndroidDragEvent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FileEntity
import com.example.data.model.AppLanguage
import com.example.data.model.AppTab
import com.example.ui.components.AiFileAssistantSheet
import com.example.ui.components.FilePreviewOverlay
import com.example.ui.components.MoveCategorySheet
import com.example.ui.components.RenameFileDialog
import com.example.ui.components.SortOptionsSheet
import com.example.ui.components.UploadBottomSheet
import com.example.ui.components.UploadProgressDialog
import com.example.ui.i18n.AppStrings
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DriveScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TrashScreen
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalDesignTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeleDriveRoot(viewModel: DriveViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current
    val tokens = LocalDesignTokens.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingUploadCategoryId by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<FileEntity?>(null) }
    var moveTarget by remember { mutableStateOf<FileEntity?>(null) }
    var showSortSheet by remember { mutableStateOf(false) }
    var langMenuOpen by remember { mutableStateOf(false) }

    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.uploadUris(uris, pendingUploadCategoryId)
        pendingUploadCategoryId = null
    }

    val multiMediaLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.uploadUris(uris, pendingUploadCategoryId)
        pendingUploadCategoryId = null
    }

    BackHandler(enabled = uiState.activeTab != AppTab.DRIVE) {
        viewModel.selectTab(AppTab.DRIVE)
    }

    LaunchedEffect(uiState.snackbar) {
        val msg = uiState.snackbar ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = msg.text,
            actionLabel = msg.actionLabel,
            duration = if (msg.actionLabel != null) SnackbarDuration.Long else SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed && msg.undoTrashFile != null) {
            viewModel.restoreFromTrash(msg.undoTrashFile)
        }
        viewModel.consumeSnackbar()
    }

    val dndTarget = remember(context) {
        object : DragAndDropTarget {
            override fun onStarted(event: DragAndDropEvent) = viewModel.setDraggingOver(true)
            override fun onEntered(event: DragAndDropEvent) = viewModel.setDraggingOver(true)
            override fun onExited(event: DragAndDropEvent) = viewModel.setDraggingOver(false)
            override fun onEnded(event: DragAndDropEvent) = viewModel.setDraggingOver(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                viewModel.setDraggingOver(false)
                val androidEvent = event.toAndroidDragEvent()
                val clip = androidEvent.clipData ?: return false
                val activity = context.findActivity()
                val dropPerm = activity?.requestDragAndDropPermissions(androidEvent)
                val uris = mutableListOf<Uri>()
                for (i in 0 until clip.itemCount) {
                    clip.getItemAt(i)?.uri?.let { uris.add(it) }
                }
                if (uris.isNotEmpty()) {
                    viewModel.uploadUris(uris, onFinished = { dropPerm?.release() })
                } else {
                    dropPerm?.release()
                }
                return uris.isNotEmpty()
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .dragAndDropTarget(
                shouldStartDragAndDrop = { event ->
                    val desc = event.toAndroidDragEvent().clipDescription ?: return@dragAndDropTarget false
                    desc.hasMimeType(ClipDescription.MIMETYPE_TEXT_URILIST) || desc.mimeTypeCount > 0
                },
                target = dndTarget
            )
    ) {
        val isMediumOrWide = maxWidth >= 600.dp
        val isExpandedDesktop = maxWidth >= 920.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (!isMediumOrWide) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            scrolledContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(if (tokens.isWinUi3) 6.dp else 11.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Cloud,
                                        contentDescription = strings.appTitle,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = viewModel::openDriveAiInsight,
                                modifier = Modifier.testTag("topbar_ai_btn")
                            ) {
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = strings.aiAssistant,
                                    tint = Color(0xFF4F46E5)
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { langMenuOpen = true },
                                    modifier = Modifier.testTag("topbar_lang_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.Language,
                                        contentDescription = strings.languageSection,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = langMenuOpen,
                                    onDismissRequest = { langMenuOpen = false }
                                ) {
                                    AppLanguage.entries.forEach { lang ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    lang.label,
                                                    fontWeight = if (uiState.config.appLanguage == lang) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                langMenuOpen = false
                                                viewModel.updateAppLanguage(lang)
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { viewModel.selectTab(AppTab.TRASH) },
                                modifier = Modifier.testTag("topbar_trash_btn")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (uiState.trashedFiles.isNotEmpty()) {
                                            Badge(containerColor = DangerRed) {
                                                Text("${uiState.trashedFiles.size}")
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (uiState.activeTab == AppTab.TRASH) Icons.Rounded.Delete
                                        else Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.tabTrash,
                                        tint = if (uiState.trashedFiles.isNotEmpty()) DangerRed
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (!isMediumOrWide) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = uiState.activeTab == tab
                            val label = tabLabel(tab, strings)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                label = { Text(label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                                icon = {
                                    val iconVec = tabIcon(tab, selected)
                                    if (tab == AppTab.TRASH && uiState.trashedFiles.isNotEmpty()) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = DangerRed) {
                                                    Text("${uiState.trashedFiles.size}")
                                                }
                                            }
                                        ) {
                                            Icon(iconVec, contentDescription = label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = label)
                                    }
                                }
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (!isMediumOrWide && (uiState.activeTab == AppTab.DRIVE || uiState.activeTab == AppTab.STARRED)) {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.setShowUploadSheet(true) },
                        shape = RoundedCornerShape(if (tokens.isWinUi3) 8.dp else 20.dp),
                        icon = { Icon(Icons.Rounded.CloudUpload, contentDescription = null) },
                        text = { Text(strings.uploadFile) },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_upload")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Desktop / Tablet Navigation (WinUI 3 Fluent NavigationView vs M3 Rail)
                if (isMediumOrWide) {
                    if (tokens.isWinUi3) {
                        // Authentic Windows 11 WinUI 3 Fluent NavigationView Sidebar
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .width(220.dp)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(6.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                    Column {
                                        Text(strings.appTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("WinUI 3 Fluent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }

                                Button(
                                    onClick = { viewModel.setShowUploadSheet(true) },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                        .testTag("winui_upload_btn")
                                ) {
                                    Icon(Icons.Rounded.CloudUpload, null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(strings.uploadFile)
                                }

                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.activeTab == tab
                                    val label = tabLabel(tab, strings)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(
                                                if (selected) MaterialTheme.colorScheme.surface
                                                else Color.Transparent
                                            )
                                            .clickable { viewModel.selectTab(tab) }
                                            .padding(vertical = 10.dp, horizontal = 8.dp)
                                            .testTag("winui_tab_${tab.name.lowercase()}"),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Signature WinUI 3 Left Vertical Pill Indicator
                                        Box(
                                            modifier = Modifier
                                                .width(3.dp)
                                                .height(18.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary
                                                    else Color.Transparent
                                                )
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = label,
                                            tint = if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(19.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (tab == AppTab.TRASH && uiState.trashedFiles.isNotEmpty()) {
                                            Badge(containerColor = DangerRed) {
                                                Text("${uiState.trashedFiles.size}")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                header = {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                        modifier = Modifier.padding(top = 8.dp, bottom = 8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Cloud, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                        }
                                        FloatingActionButton(
                                            onClick = { viewModel.setShowUploadSheet(true) },
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                        ) {
                                            Icon(Icons.Rounded.CloudUpload, contentDescription = strings.uploadFile)
                                        }
                                    }
                                }
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.activeTab == tab
                                    val label = tabLabel(tab, strings)
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        label = { Text(label) },
                                        icon = {
                                            val iconVec = tabIcon(tab, selected)
                                            if (tab == AppTab.TRASH && uiState.trashedFiles.isNotEmpty()) {
                                                BadgedBox(
                                                    badge = {
                                                        Badge(containerColor = DangerRed) {
                                                            Text("${uiState.trashedFiles.size}")
                                                        }
                                                    }
                                                ) {
                                                    Icon(iconVec, contentDescription = label)
                                                }
                                            } else {
                                                Icon(iconVec, contentDescription = label)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // Content Area (with optional WinUI 3 Command Bar on wide screens)
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isMediumOrWide) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${strings.appTitle} · ${tokens.badgeName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalIconButton(onClick = viewModel::openDriveAiInsight) {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = strings.aiAssistant, tint = Color(0xFF4F46E5))
                                    }
                                    Box {
                                        IconButton(onClick = { langMenuOpen = true }) {
                                            Icon(Icons.Rounded.Language, contentDescription = strings.languageSection)
                                        }
                                        DropdownMenu(
                                            expanded = langMenuOpen,
                                            onDismissRequest = { langMenuOpen = false }
                                        ) {
                                            AppLanguage.entries.forEach { lang ->
                                                DropdownMenuItem(
                                                    text = { Text(lang.label) },
                                                    onClick = {
                                                        langMenuOpen = false
                                                        viewModel.updateAppLanguage(lang)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when (uiState.activeTab) {
                            AppTab.DRIVE -> DriveScreen(
                                uiState = uiState,
                                isExpandedDesktop = isExpandedDesktop,
                                isStarredOnly = false,
                                onSelectCategory = viewModel::selectCategoryFilter,
                                onSearchChange = viewModel::updateSearchQuery,
                                onToggleViewMode = viewModel::toggleViewMode,
                                onOpenSort = { showSortSheet = true },
                                onOpenUpload = { viewModel.setShowUploadSheet(true) },
                                onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                                onOpenTrash = { viewModel.selectTab(AppTab.TRASH) },
                                onOpenDriveAi = viewModel::openDriveAiInsight,
                                onPreview = viewModel::openPreview,
                                onAiAnalyze = viewModel::openFileAi,
                                onToggleStar = viewModel::toggleStar,
                                onRename = { renameTarget = it },
                                onMove = { moveTarget = it },
                                onDownload = viewModel::downloadFile,
                                onShare = { viewModel.shareFile(context, it) },
                                onDeleteToTrash = viewModel::moveToTrash
                            )

                            AppTab.STARRED -> DriveScreen(
                                uiState = uiState,
                                isExpandedDesktop = false,
                                isStarredOnly = true,
                                onSelectCategory = viewModel::selectCategoryFilter,
                                onSearchChange = viewModel::updateSearchQuery,
                                onToggleViewMode = viewModel::toggleViewMode,
                                onOpenSort = { showSortSheet = true },
                                onOpenUpload = { viewModel.setShowUploadSheet(true) },
                                onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) },
                                onOpenTrash = { viewModel.selectTab(AppTab.TRASH) },
                                onOpenDriveAi = viewModel::openDriveAiInsight,
                                onPreview = viewModel::openPreview,
                                onAiAnalyze = viewModel::openFileAi,
                                onToggleStar = viewModel::toggleStar,
                                onRename = { renameTarget = it },
                                onMove = { moveTarget = it },
                                onDownload = viewModel::downloadFile,
                                onShare = { viewModel.shareFile(context, it) },
                                onDeleteToTrash = viewModel::moveToTrash
                            )

                            AppTab.CATEGORIES -> CategoriesScreen(
                                stats = uiState.categoryStats,
                                totalUsedBytes = uiState.totalUsedBytes,
                                isWideScreen = isMediumOrWide,
                                onSelectCategory = { cat -> viewModel.selectCategoryFilter(cat.id) },
                                onCreateCategory = viewModel::createCategory,
                                onUpdateCategory = viewModel::updateCategory,
                                onDeleteCategory = viewModel::deleteCustomCategory
                            )

                            AppTab.TRASH -> TrashScreen(
                                trashedFiles = uiState.trashedFiles,
                                categories = uiState.categories,
                                onRestore = viewModel::restoreFromTrash,
                                onRestoreAll = viewModel::restoreAllFromTrash,
                                onDeletePermanently = viewModel::deletePermanently,
                                onEmptyTrash = viewModel::emptyTrash
                            )

                            AppTab.SETTINGS -> SettingsScreen(
                                config = uiState.config,
                                isVerifying = uiState.isVerifyingTelegram,
                                categoryStats = uiState.categoryStats,
                                categories = uiState.categories,
                                recentFiles = uiState.allActiveFiles.take(3),
                                totalUsedBytes = uiState.totalUsedBytes,
                                freeBytes = uiState.freeBytes,
                                usedRatio = uiState.usedRatio,
                                onConnectTelegram = viewModel::connectTelegram,
                                onDisconnectTelegram = viewModel::disconnectTelegram,
                                onUpdateQuotaGb = viewModel::updateQuotaGb,
                                onUpdateUnlimitedQuota = viewModel::updateUnlimitedQuota,
                                onUpdateTheme = viewModel::updateThemeMode,
                                onUpdateLanguage = viewModel::updateAppLanguage,
                                onUpdateDesignLanguage = viewModel::updateDesignLanguage,
                                onRefreshWidget = viewModel::refreshWidget,
                                onOpenDriveAi = viewModel::openDriveAiInsight
                            )
                        }
                    }
                }
            }
        }

        // Drag-and-Drop Visual Overlay
        AnimatedVisibility(
            visible = uiState.isDraggingOver,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            val borderColor = MaterialTheme.colorScheme.primary
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .padding(24.dp)
                    .drawBehind {
                        drawRoundRect(
                            color = borderColor,
                            cornerRadius = CornerRadius(tokens.cardCorner.toPx()),
                            style = Stroke(
                                width = 3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f)
                            )
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(tokens.cardCorner),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 8.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(54.dp)
                        )
                        Text(
                            text = strings.dropHintTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${strings.singleFileLimitPrefix} ${uiState.config.maxUploadLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    // Bottom Sheets & Dialogs
    if (uiState.showUploadSheet) {
        UploadBottomSheet(
            config = uiState.config,
            categories = uiState.categories,
            initialCategoryId = uiState.selectedCategoryId,
            onDismiss = { viewModel.setShowUploadSheet(false) },
            onPickFiles = { catId ->
                pendingUploadCategoryId = catId
                viewModel.setShowUploadSheet(false)
                multiFileLauncher.launch(arrayOf("*/*"))
            },
            onPickMedia = { catId ->
                pendingUploadCategoryId = catId
                viewModel.setShowUploadSheet(false)
                multiMediaLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                )
            }
        )
    }

    UploadProgressDialog(state = uiState.uploadState)

    if (showSortSheet) {
        SortOptionsSheet(
            currentField = uiState.config.sortField,
            ascending = uiState.config.sortAscending,
            onDismiss = { showSortSheet = false },
            onSelect = viewModel::updateSort
        )
    }

    renameTarget?.let { target ->
        RenameFileDialog(
            file = target,
            onDismiss = { renameTarget = null },
            onConfirm = { newName ->
                viewModel.renameFile(target, newName)
                renameTarget = null
            }
        )
    }

    moveTarget?.let { target ->
        MoveCategorySheet(
            file = target,
            categories = uiState.categories,
            onDismiss = { moveTarget = null },
            onSelectCategory = { cat ->
                viewModel.moveFileCategory(target, cat)
                moveTarget = null
            }
        )
    }

    // Gemini AI Assistant Sheet
    AiFileAssistantSheet(
        state = uiState.aiSheet,
        onDismiss = viewModel::closeAiSheet,
        onTargetLanguageChange = viewModel::setAiTargetLanguage,
        onRunAction = viewModel::runAiAction,
        onRunDriveInsight = viewModel::runDriveAiInsight,
        onApplyCategory = viewModel::applyAiCategory,
        onApplyFileName = viewModel::applyAiFileName,
        onSendChat = viewModel::sendAiChat,
        onClearOutput = viewModel::clearAiOutput
    )

    // Full-screen Multi-Format Preview Overlay
    uiState.previewFile?.let { file ->
        FilePreviewOverlay(
            file = file,
            localPath = uiState.previewLocalPath,
            isLoading = uiState.previewLoading,
            errorMessage = uiState.previewError,
            onClose = viewModel::closePreview,
            onToggleStar = { viewModel.toggleStar(file) },
            onAiAnalyze = { viewModel.openFileAi(file) },
            onDownload = { viewModel.downloadFile(file) },
            onShare = { viewModel.shareFile(context, file) },
            onRename = { renameTarget = file },
            onMove = { moveTarget = file },
            onDeleteToTrash = { viewModel.moveToTrash(file) }
        )
    }
}

private fun tabLabel(tab: AppTab, strings: AppStrings) = when (tab) {
    AppTab.DRIVE -> strings.tabDrive
    AppTab.CATEGORIES -> strings.tabCategories
    AppTab.STARRED -> strings.tabStarred
    AppTab.TRASH -> strings.tabTrash
    AppTab.SETTINGS -> strings.tabSettings
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.DRIVE -> if (selected) Icons.Rounded.Cloud else Icons.Outlined.Cloud
    AppTab.CATEGORIES -> if (selected) Icons.Rounded.Category else Icons.Outlined.Category
    AppTab.STARRED -> if (selected) Icons.Rounded.Star else Icons.Outlined.StarOutline
    AppTab.TRASH -> if (selected) Icons.Rounded.Delete else Icons.Outlined.DeleteOutline
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
