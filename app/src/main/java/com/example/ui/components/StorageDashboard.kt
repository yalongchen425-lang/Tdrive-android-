package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryIcons
import com.example.data.model.TelegramConfig
import com.example.data.util.FileUtils
import com.example.ui.CategoryStats
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.LocalDesignTokens
import com.example.ui.theme.SuccessGreen

@Composable
fun StorageHeroCard(
    totalQuotaBytes: Long,
    usedBytes: Long,
    freeBytes: Long,
    usedRatio: Float,
    categoryStats: List<CategoryStats>,
    config: TelegramConfig,
    trashedCount: Int,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenDriveAi: () -> Unit = {},
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val tokens = LocalDesignTokens.current
    val effectiveRatio = if (config.unlimitedQuota && usedBytes > 0L) 1f else usedRatio
    val animatedRatio by animateFloatAsState(
        targetValue = effectiveRatio,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "ring_ratio"
    )

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("storage_hero_card"),
        shape = RoundedCornerShape(tokens.cardCorner),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        elevation = CardDefaults.cardElevation(defaultElevation = if (tokens.isWinUi3) 0.dp else 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (tokens.isWinUi3) {
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surface
                            )
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surface
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(620f, 420f)
                        )
                    }
                )
                .padding(18.dp)
        ) {
            // Top Status Row: Connection + Limit + Platform/Design Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(tokens.chipCorner),
                    color = if (config.isConnected) SuccessGreen.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.dp,
                        if (config.isConnected) SuccessGreen.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.testTag("connection_status_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (config.isConnected) Icons.Rounded.CloudDone else Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = if (config.isConnected) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (config.isConnected) {
                                config.chatTitle.ifBlank { strings.connectedPrefix }
                            } else {
                                strings.disconnectedBadge
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = if (config.isConnected) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(tokens.chipCorner),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${strings.singleFileLimitPrefix} ${config.maxUploadLabel} · ${strings.downloadLimitLabel} ${config.maxDownloadLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(tokens.chipCorner),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${strings.platformBadge} · ${tokens.badgeName}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Storage Ring + Metrics
            if (compactMode) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StorageDonutRing(
                        usedRatio = animatedRatio,
                        usedBytes = usedBytes,
                        unlimited = config.unlimitedQuota,
                        categoryStats = categoryStats,
                        ringSize = 132.dp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    StorageMetricsRow(
                        totalQuotaBytes = totalQuotaBytes,
                        usedBytes = usedBytes,
                        freeBytes = freeBytes,
                        unlimited = config.unlimitedQuota
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    StorageDonutRing(
                        usedRatio = animatedRatio,
                        usedBytes = usedBytes,
                        unlimited = config.unlimitedQuota,
                        categoryStats = categoryStats,
                        ringSize = 108.dp
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.cloudStorage,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (config.unlimitedQuota) {
                                        "${strings.usedSpace} ${FileUtils.formatBytes(usedBytes)} / ∞"
                                    } else {
                                        "${strings.usedSpace} ${FileUtils.formatBytes(usedBytes)} / ${FileUtils.formatBytes(totalQuotaBytes)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenDriveAi,
                                shape = RoundedCornerShape(tokens.buttonCorner),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("hero_ai_audit_btn")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("AI", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        StorageMetricsRow(
                            totalQuotaBytes = totalQuotaBytes,
                            usedBytes = usedBytes,
                            freeBytes = freeBytes,
                            unlimited = config.unlimitedQuota
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Segmented Horizontal Progress Bar
            SegmentedStorageBar(
                totalQuotaBytes = totalQuotaBytes,
                usedBytes = usedBytes,
                unlimited = config.unlimitedQuota,
                categoryStats = categoryStats
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category Share Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryStats.forEach { stat ->
                    val isSelected = selectedCategoryId == stat.category.id
                    val catColor = Color(stat.category.colorHex)
                    val pctText = if (usedBytes > 0L && stat.totalBytes > 0L) {
                        FileUtils.formatPercent(stat.shareOfUsed)
                    } else "0%"

                    Surface(
                        onClick = { onSelectCategory(if (isSelected) null else stat.category.id) },
                        shape = RoundedCornerShape(tokens.chipCorner),
                        color = if (isSelected) catColor.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (isSelected) catColor else Color.Transparent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(catColor)
                            )
                            Text(
                                text = stat.category.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = "${FileUtils.formatBytes(stat.totalBytes)} ($pctText)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            if (compactMode) {
                Spacer(modifier = Modifier.height(10.dp))
                FilledTonalButton(
                    onClick = onOpenDriveAi,
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.aiAnalyzeDrive)
                }
            }

            // Prominent Trash Quick-Access Banner
            if (trashedCount > 0) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    onClick = onOpenTrash,
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    color = DangerRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_trash_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = strings.tabTrash,
                                tint = DangerRed,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${strings.quickTrashPrefix} $trashedCount",
                                style = MaterialTheme.typography.labelLarge,
                                color = DangerRed
                            )
                        }
                        Text(
                            text = strings.goToTrash,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = DangerRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StorageDonutRing(
    usedRatio: Float,
    usedBytes: Long,
    categoryStats: List<CategoryStats>,
    ringSize: Dp = 112.dp,
    unlimited: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(ringSize)) {
            val strokePx = 12.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val activeStats = categoryStats.filter { it.totalBytes > 0L }
                .sortedByDescending { it.totalBytes }

            if (activeStats.isNotEmpty() && usedBytes > 0L) {
                var startAngle = -90f
                val totalSweep = if (unlimited) 360f else (usedRatio * 360f).coerceIn(10f, 360f)
                val gap = if (activeStats.size > 1) 3f else 0f
                val availableSweep = (totalSweep - gap * activeStats.size).coerceAtLeast(4f)
                activeStats.forEach { stat ->
                    val segSweep = (stat.shareOfUsed * availableSweep).coerceAtLeast(2.5f)
                    drawArc(
                        color = Color(stat.category.colorHex),
                        startAngle = startAngle,
                        sweepAngle = segSweep.coerceAtMost(360f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    )
                    startAngle += segSweep + gap
                }
            } else if (unlimited) {
                drawArc(
                    color = primaryColor.copy(alpha = 0.25f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (unlimited) "∞" else FileUtils.formatPercent(usedRatio),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = if (unlimited) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (unlimited) FileUtils.formatBytes(usedBytes) else strings.usedPctLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StorageMetricsRow(
    totalQuotaBytes: Long,
    usedBytes: Long,
    freeBytes: Long,
    unlimited: Boolean
) {
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MetricPill(
            label = strings.totalSpace,
            value = if (unlimited) "∞" else FileUtils.formatBytes(totalQuotaBytes),
            accent = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        MetricPill(
            label = strings.usedSpace,
            value = FileUtils.formatBytes(usedBytes),
            accent = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f)
        )
        MetricPill(
            label = strings.freeSpace,
            value = if (unlimited) strings.unlimitedFreeLabel else FileUtils.formatBytes(freeBytes),
            accent = SuccessGreen,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDesignTokens.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (tokens.isWinUi3) 6.dp else 12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold
                ),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SegmentedStorageBar(
    totalQuotaBytes: Long,
    usedBytes: Long,
    categoryStats: List<CategoryStats>,
    unlimited: Boolean = false,
    modifier: Modifier = Modifier
) {
    val activeStats = categoryStats.filter { it.totalBytes > 0L }
        .sortedByDescending { it.totalBytes }
    val denom = if (unlimited) usedBytes.coerceAtLeast(1L).toFloat()
    else totalQuotaBytes.coerceAtLeast(1L).toFloat()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        if (usedBytes > 0L && activeStats.isNotEmpty()) {
            Row(modifier = Modifier.fillMaxWidth()) {
                activeStats.forEach { stat ->
                    val weight = (stat.totalBytes.toFloat() / denom).coerceAtLeast(0.02f)
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .height(10.dp)
                            .background(Color(stat.category.colorHex))
                    )
                }
                if (!unlimited) {
                    val usedFractionSum = activeStats.sumOf {
                        (it.totalBytes.toFloat() / denom).coerceAtLeast(0.02f).toDouble()
                    }.toFloat()
                    val freeWeight = (1f - usedFractionSum).coerceAtLeast(0f)
                    if (freeWeight > 0.001f) {
                        Spacer(modifier = Modifier.weight(freeWeight))
                    }
                }
            }
        }
    }
}

@Composable
fun CategoryQuickCardsRow(
    categoryStats: List<CategoryStats>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalDesignTokens.current
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(categoryStats, key = { it.category.id }) { stat ->
            val isSelected = selectedCategoryId == stat.category.id
            val catColor = Color(stat.category.colorHex)
            Surface(
                onClick = { onSelectCategory(if (isSelected) null else stat.category.id) },
                shape = RoundedCornerShape(if (tokens.isWinUi3) 8.dp else 18.dp),
                color = if (isSelected) catColor.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) catColor else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .width(122.dp)
                    .testTag("category_card_${stat.category.id}")
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(if (tokens.isWinUi3) 6.dp else 12.dp))
                                .background(catColor.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = CategoryIcons.resolve(stat.category.iconKey),
                                contentDescription = stat.category.name,
                                tint = catColor,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Text(
                            text = "${stat.fileCount}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold
                            ),
                            color = catColor
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stat.category.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FileUtils.formatBytes(stat.totalBytes),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
