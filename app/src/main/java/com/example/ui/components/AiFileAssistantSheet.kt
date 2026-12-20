package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Hearing
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ai.AiChatTurn
import com.example.data.ai.AiFileAction
import com.example.data.ai.SmartClassifySuggestion
import com.example.data.local.FileEntity
import com.example.data.model.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.DangerRed
import com.example.ui.theme.LocalDesignTokens

data class AiSheetState(
    val isVisible: Boolean = false,
    val file: FileEntity? = null, // null means Drive-wide AI Storage Audit
    val isLoading: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val selectedTargetLanguage: AppLanguage = AppLanguage.ZH_TW,
    val activeAction: AiFileAction? = null,
    val classification: SmartClassifySuggestion? = null,
    val chatHistory: List<AiChatTurn> = emptyList()
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiFileAssistantSheet(
    state: AiSheetState,
    onDismiss: () -> Unit,
    onTargetLanguageChange: (AppLanguage) -> Unit,
    onRunAction: (AiFileAction) -> Unit,
    onRunDriveInsight: () -> Unit,
    onApplyCategory: (String, String) -> Unit,
    onApplyFileName: (String) -> Unit,
    onSendChat: (String) -> Unit,
    onClearOutput: () -> Unit
) {
    if (!state.isVisible) return
    val strings = LocalAppStrings.current
    val tokens = LocalDesignTokens.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var chatInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = tokens.cardCorner, topEnd = tokens.cardCorner)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(if (tokens.isWinUi3) 8.dp else 14.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF4F46E5), Color(0xFF0282C1))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = strings.aiAssistant,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = state.file?.name ?: strings.aiAnalyzeDrive,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = strings.aiPoweredBy,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.cancelWord)
                }
            }

            // Target Language Selector (繁體中文 / 简体中文 / 日本語 / English)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppLanguage.entries.forEach { lang ->
                    val active = state.selectedTargetLanguage == lang
                    Surface(
                        onClick = { onTargetLanguageChange(lang) },
                        shape = RoundedCornerShape(tokens.chipCorner),
                        color = if (active) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("ai_lang_${lang.name.lowercase()}")
                    ) {
                        Text(
                            text = lang.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // AI Action Buttons
            if (state.file != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    FilledTonalButton(
                        onClick = { onRunAction(AiFileAction.SUMMARIZE) },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(tokens.buttonCorner),
                        modifier = Modifier.testTag("ai_summarize_btn")
                    ) {
                        Icon(Icons.Rounded.Summarize, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiSummary)
                    }
                    FilledTonalButton(
                        onClick = { onRunAction(AiFileAction.TRANSLATE) },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(tokens.buttonCorner),
                        modifier = Modifier.testTag("ai_translate_btn")
                    ) {
                        Icon(Icons.Rounded.Translate, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiTranslate)
                    }
                    FilledTonalButton(
                        onClick = { onRunAction(AiFileAction.AUDIO_LISTEN) },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(tokens.buttonCorner),
                        modifier = Modifier.testTag("ai_audio_listen_btn")
                    ) {
                        Icon(Icons.Rounded.Hearing, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiAudioListen)
                    }
                    FilledTonalButton(
                        onClick = { onRunAction(AiFileAction.SMART_CLASSIFY) },
                        enabled = !state.isLoading,
                        shape = RoundedCornerShape(tokens.buttonCorner),
                        modifier = Modifier.testTag("ai_classify_btn")
                    ) {
                        Icon(Icons.Rounded.FolderCopy, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.aiSmartClassify)
                    }
                }
            } else {
                Button(
                    onClick = onRunDriveInsight,
                    enabled = !state.isLoading,
                    shape = RoundedCornerShape(tokens.buttonCorner),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.aiAnalyzeDrive)
                }
            }

            // Loading / Error / Streaming Output Card
            if (state.isLoading && state.streamingText.isBlank()) {
                Surface(
                    shape = RoundedCornerShape(tokens.cardCorner),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text("Gemini AI 正在分析中...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            state.errorMessage?.let { err ->
                Surface(
                    shape = RoundedCornerShape(tokens.cardCorner),
                    color = DangerRed.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = DangerRed,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // Smart Classify Structured Card
            state.classification?.let { cls ->
                Card(
                    shape = RoundedCornerShape(tokens.cardCorner),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "推薦分類：${cls.suggestedCategoryName}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "建議檔名：${cls.suggestedFileName}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = cls.reason,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (cls.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                cls.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(tokens.chipCorner),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Text(
                                            text = "#$tag",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApplyCategory(cls.suggestedCategoryId, cls.suggestedCategoryName) },
                                shape = RoundedCornerShape(tokens.buttonCorner)
                            ) {
                                Icon(Icons.Rounded.Check, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.aiApplyCategory)
                            }
                            FilledTonalButton(
                                onClick = { onApplyFileName(cls.suggestedFileName) },
                                shape = RoundedCornerShape(tokens.buttonCorner)
                            ) {
                                Icon(Icons.Rounded.DriveFileRenameOutline, null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(strings.aiApplyName)
                            }
                        }
                    }
                }
            }

            // Streaming / Result Text
            if (state.streamingText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(tokens.cardCorner),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AI 分析結果",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            TextButton(onClick = onClearOutput) {
                                Text(strings.aiClear)
                            }
                        }
                        Text(
                            text = state.streamingText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Multi-turn Chat History
            if (state.chatHistory.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.chatHistory.forEach { turn ->
                        Surface(
                            shape = RoundedCornerShape(if (tokens.isWinUi3) 8.dp else 16.dp),
                            color = if (turn.isUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = (if (turn.isUser) "你：" else "Gemini：") + turn.text,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }

            // Chat Input Bar (for selected file)
            if (state.file != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = { chatInput = it },
                        placeholder = { Text(strings.aiChatPlaceholder) },
                        singleLine = true,
                        shape = RoundedCornerShape(tokens.buttonCorner),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input")
                    )
                    IconButton(
                        onClick = {
                            val q = chatInput.trim()
                            if (q.isNotEmpty() && !state.isLoading) {
                                chatInput = ""
                                onSendChat(q)
                            }
                        },
                        enabled = chatInput.isNotBlank() && !state.isLoading,
                        modifier = Modifier.testTag("ai_send_chat_btn")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "送出提問",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
