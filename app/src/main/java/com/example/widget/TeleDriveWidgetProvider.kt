package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.CategoryEntity
import com.example.data.local.FileEntity
import com.example.data.local.SettingsStore
import com.example.data.local.TeleDriveDatabase
import com.example.data.util.FileUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TeleDriveWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, TeleDriveWidgetProvider::class.java)
            )
            if (ids.isNotEmpty()) {
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        updateAllWidgets(context, manager, ids)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.aistudio.teledrive.ACTION_REFRESH_WIDGET"

        fun triggerUpdate(context: Context) {
            val intent = Intent(context, TeleDriveWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            context.sendBroadcast(intent)
        }

        private suspend fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val dao = TeleDriveDatabase.getInstance(context).dao()
            val settings = SettingsStore(context).getConfigOnce()
            val categories = dao.getCategoriesOnce()
            val activeFiles = dao.getActiveFilesOnce()

            val catMap = categories.associateBy { it.id }
            val usedBytes = activeFiles.sumOf { it.sizeBytes }
            val totalBytes = settings.totalQuotaBytes.coerceAtLeast(1L)
            val freeBytes = (totalBytes - usedBytes).coerceAtLeast(0L)

            val segments = activeFiles
                .groupBy { it.categoryId }
                .map { (catId, list) ->
                    val color = (catMap[catId]?.colorHex ?: 0xFF0282C1).toInt()
                    val size = list.sumOf { it.sizeBytes }
                    color to size
                }
                .sortedByDescending { it.second }

            val ringBitmap = renderStorageRingBitmap(
                sizePx = 260,
                usedBytes = usedBytes,
                totalBytes = totalBytes,
                segments = segments
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                0,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, TeleDriveWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val recent = activeFiles.take(3)

            for (widgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_teledrive)
                views.setOnClickPendingIntent(R.id.widget_root, openPending)
                views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

                views.setImageViewBitmap(R.id.widget_ring_image, ringBitmap)
                val storageText = if (settings.unlimitedQuota) {
                    "${FileUtils.formatBytes(usedBytes)} / ∞"
                } else {
                    "${FileUtils.formatBytes(usedBytes)} / ${FileUtils.formatBytes(totalBytes)}"
                }
                val freeText = if (settings.unlimitedQuota) {
                    "剩餘 ∞ 無限"
                } else {
                    "剩餘 ${FileUtils.formatBytes(freeBytes)}"
                }
                views.setTextViewText(R.id.widget_storage_label, storageText)
                views.setTextViewText(R.id.widget_free_label, freeText)

                if (recent.isEmpty()) {
                    views.setViewVisibility(R.id.widget_recent_empty, View.VISIBLE)
                    views.setViewVisibility(R.id.widget_recent_list, View.GONE)
                } else {
                    views.setViewVisibility(R.id.widget_recent_empty, View.GONE)
                    views.setViewVisibility(R.id.widget_recent_list, View.VISIBLE)

                    val rowIds = listOf(
                        Triple(R.id.widget_item_1, R.id.widget_item_1_dot, R.id.widget_item_1_name to R.id.widget_item_1_size),
                        Triple(R.id.widget_item_2, R.id.widget_item_2_dot, R.id.widget_item_2_name to R.id.widget_item_2_size),
                        Triple(R.id.widget_item_3, R.id.widget_item_3_dot, R.id.widget_item_3_name to R.id.widget_item_3_size)
                    )

                    rowIds.forEachIndexed { index, (containerId, dotId, textIds) ->
                        val file: FileEntity? = recent.getOrNull(index)
                        if (file != null) {
                            val cat: CategoryEntity? = catMap[file.categoryId]
                            val dotColor = (cat?.colorHex ?: 0xFF0282C1).toInt()
                            views.setViewVisibility(containerId, View.VISIBLE)
                            views.setImageViewBitmap(dotId, renderDotBitmap(24, dotColor))
                            views.setTextViewText(textIds.first, file.name)
                            views.setTextViewText(textIds.second, FileUtils.formatBytes(file.sizeBytes))
                        } else {
                            views.setViewVisibility(containerId, View.GONE)
                        }
                    }
                }

                manager.updateAppWidget(widgetId, views)
            }
        }

        private fun renderDotBitmap(sizePx: Int, colorInt: Int): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colorInt
                style = Paint.Style.FILL
            }
            val r = sizePx / 2f
            canvas.drawCircle(r, r, r, paint)
            return bmp
        }

        private fun renderStorageRingBitmap(
            sizePx: Int,
            usedBytes: Long,
            totalBytes: Long,
            segments: List<Pair<Int, Long>>
        ): Bitmap {
            val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val stroke = sizePx * 0.12f
            val pad = stroke * 0.7f
            val rect = RectF(pad, pad, sizePx - pad, sizePx - pad)

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FFE2E8F0")
                style = Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawArc(rect, 0f, 360f, false, trackPaint)

            val total = totalBytes.coerceAtLeast(1L).toFloat()
            val overallRatio = (usedBytes.toFloat() / total).coerceIn(0f, 1f)
            if (usedBytes > 0L && segments.isNotEmpty()) {
                var startAngle = -90f
                val minVisibleSweep = 6f
                val rawSweeps = segments.map { (_, bytes) ->
                    ((bytes.toFloat() / total) * 360f).coerceAtLeast(0f)
                }
                val sumRaw = rawSweeps.sum()
                val scale = if (sumRaw > 360f) 360f / sumRaw else 1f
                segments.forEachIndexed { i, (colorInt, bytes) ->
                    if (bytes > 0L) {
                        val sweep = (rawSweeps[i] * scale).coerceAtLeast(minVisibleSweep.coerceAtMost(360f / segments.size))
                        val segPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = colorInt
                            style = Paint.Style.STROKE
                            strokeWidth = stroke
                            strokeCap = Paint.Cap.BUTT
                        }
                        canvas.drawArc(rect, startAngle, sweep.coerceAtMost(360f - (startAngle + 90f)).coerceAtLeast(1f), false, segPaint)
                        startAngle += sweep
                    }
                }
            }

            val pctText = FileUtils.formatPercent(overallRatio)
            val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF0F172A")
                textAlign = Paint.Align.CENTER
                textSize = sizePx * 0.21f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#FF64748B")
                textAlign = Paint.Align.CENTER
                textSize = sizePx * 0.11f
            }
            val cx = sizePx / 2f
            val cy = sizePx / 2f
            canvas.drawText(pctText, cx, cy + sizePx * 0.04f, pctPaint)
            canvas.drawText("已用", cx, cy + sizePx * 0.19f, subPaint)

            return bmp
        }
    }
}
