package com.md16.politics.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.md16.politics.audio.AudioPlaybackManager
import com.md16.politics.data.StudyStore
import com.md16.politics.model.CustomTTSConfig
import com.md16.politics.model.CustomTTSProtocol
import com.md16.politics.ui.theme.EditorialCard
import com.md16.politics.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTTSSettingsSheet(
    store: StudyStore,
    audioManager: AudioPlaybackManager,
    onDismiss: () -> Unit
) {
    val palette = LocalAppPalette.current
    val scope = rememberCoroutineScope()

    var draft by remember { mutableStateOf(store.currentState.settings.customTTS) }
    var showApiKey by remember { mutableStateOf(false) }
    var isTesting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var cacheCount by remember { mutableIntStateOf(0) }
    var cacheBytes by remember { mutableLongStateOf(0L) }

    val azureVoices = listOf(
        "晓晓(女)" to "zh-CN-XiaoxiaoNeural",
        "晓伊(女)" to "zh-CN-XiaoyiNeural",
        "云希(男)" to "zh-CN-YunxiNeural",
        "云健(播音)" to "zh-CN-YunjianNeural"
    )
    val cosyVoices = listOf(
        "安娜(女)" to "FunAudioLLM/CosyVoice2-0.5B:anna",
        "贝拉(女)" to "FunAudioLLM/CosyVoice2-0.5B:bella",
        "克莱尔(女)" to "FunAudioLLM/CosyVoice2-0.5B:claire",
        "亚历克斯(男)" to "FunAudioLLM/CosyVoice2-0.5B:alex"
    )

    suspend fun refreshCacheStats() {
        val (cnt, bytes) = audioManager.customClient.cacheStatsAsync()
        cacheCount = cnt
        cacheBytes = bytes
    }

    LaunchedEffect(Unit) { refreshCacheStats() }
    DisposableEffect(Unit) { onDispose { audioManager.stopPreview() } }

    ModalBottomSheet(
        onDismissRequest = {
            audioManager.stopPreview()
            onDismiss()
        },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 30.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "自定义在线语音接口",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.primaryText,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "保存",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.accent,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            store.updateSettings { it.copy(customTTS = draft) }
                            audioManager.refreshCustomVoiceAvailability(selectCustomIfReady = draft.isReady)
                            onDismiss()
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Quick Presets Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = palette.gold, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("一键填入常用官方模板", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.gold)
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetPill("Azure 晓晓", Modifier.weight(1f)) {
                        draft = CustomTTSConfig.azureXiaoxiaoPreset(existingKey = draft.apiKey)
                        statusMessage = "已填入微软 Azure 东亚节点（免费层每月 50 万字），填入 Key 即可试听。"
                        isErrorStatus = false
                    }
                    PresetPill("硅基 CosyVoice2", Modifier.weight(1f)) {
                        draft = CustomTTSConfig.siliconFlowCosyVoicePreset(existingKey = draft.apiKey)
                        statusMessage = "已填入硅基流动 CosyVoice2（国内直连），填入 Key 即可试听。"
                        isErrorStatus = false
                    }
                    PresetPill("OpenAI TTS", Modifier.weight(1f)) {
                        draft = CustomTTSConfig.openAIPreset(existingKey = draft.apiKey)
                        statusMessage = "已填入 OpenAI 官方接口（也兼容各类自建代理）。"
                        isErrorStatus = false
                    }
                }
            }

            // Config Form Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Text("接口协议", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
                Spacer(Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomTTSProtocol.entries.forEach { proto ->
                        val selected = draft.protocolType == proto
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) palette.accent else palette.elevatedSurface)
                                .clickable { draft = draft.copy(protocolType = proto) }
                                .padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = proto.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else palette.primaryText
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                ConfigInputField(
                    label = "接口地址（Endpoint URL）",
                    value = draft.endpointURL,
                    placeholder = if (draft.protocolType == CustomTTSProtocol.AZURE_SPEECH) {
                        "https://eastasia.tts.speech.microsoft.com/cognitiveservices/v1"
                    } else {
                        "https://api.siliconflow.cn/v1/audio/speech"
                    },
                    onValueChange = { draft = draft.copy(endpointURL = it) }
                )

                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (draft.protocolType == CustomTTSProtocol.AZURE_SPEECH) "Azure Subscription Key" else "API Key（自建无鉴权可留空）",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.secondaryText
                )
                Spacer(Modifier.height(4.dp))
                OutlinedTextField(
                    value = draft.apiKey,
                    onValueChange = { draft = draft.copy(apiKey = it) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showApiKey) VisualTransformation.None else PasswordVisualTransformation(),
                    placeholder = { Text("sk-... 或 Azure Key", fontSize = 13.sp, color = palette.secondaryText) },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = palette.secondaryText
                            )
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.accent,
                        unfocusedBorderColor = palette.border,
                        focusedTextColor = palette.primaryText,
                        unfocusedTextColor = palette.primaryText,
                        cursorColor = palette.accent
                    )
                )

                if (draft.protocolType == CustomTTSProtocol.OPENAI_COMPATIBLE) {
                    Spacer(Modifier.height(10.dp))
                    ConfigInputField(
                        label = "模型名称（Model）",
                        value = draft.model,
                        placeholder = "FunAudioLLM/CosyVoice2-0.5B 或 tts-1",
                        onValueChange = { draft = draft.copy(model = it) }
                    )
                }

                Spacer(Modifier.height(10.dp))
                ConfigInputField(
                    label = "音色标识（Voice ID）",
                    value = draft.voice,
                    placeholder = if (draft.protocolType == CustomTTSProtocol.AZURE_SPEECH) "zh-CN-XiaoxiaoNeural" else "FunAudioLLM/CosyVoice2-0.5B:anna",
                    onValueChange = { draft = draft.copy(voice = it) }
                )

                val chips = when {
                    draft.protocolType == CustomTTSProtocol.AZURE_SPEECH -> azureVoices
                    draft.endpointURL.contains("siliconflow", ignoreCase = true) -> cosyVoices
                    else -> emptyList()
                }
                if (chips.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        chips.forEach { (label, id) ->
                            val active = draft.trimmedVoice == id
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (active) Color.White else palette.primaryText,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(if (active) palette.accent else palette.elevatedSurface)
                                    .clickable { draft = draft.copy(voice = id) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                ConfigInputField(
                    label = "显示名称（选填）",
                    value = draft.displayLabel,
                    placeholder = "例如：Azure 晓晓 · 真人女声",
                    onValueChange = { draft = draft.copy(displayLabel = it) }
                )
            }

            // Test & Enable Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (draft.isReady && !isTesting) palette.accent else palette.secondaryText.copy(alpha = 0.4f))
                            .clickable(enabled = draft.isReady && !isTesting) {
                                isTesting = true
                                statusMessage = null
                                scope.launch {
                                    val res = audioManager.previewCustomConfig(draft)
                                    isTesting = false
                                    refreshCacheStats()
                                    res.onSuccess {
                                        statusMessage = "连接成功，正在播放试听句（已自动写入本地缓存）。"
                                        isErrorStatus = false
                                    }.onFailure { err ->
                                        statusMessage = err.message ?: "测试失败"
                                        isErrorStatus = true
                                    }
                                }
                            }
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isTesting) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                        } else {
                            Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                        }
                        Spacer(Modifier.width(5.dp))
                        Text(if (isTesting) "合成中…" else "试听测试", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accentSoft)
                            .clickable(enabled = draft.isReady) {
                                store.updateSettings { it.copy(customTTS = draft) }
                                audioManager.refreshCustomVoiceAvailability(selectCustomIfReady = true)
                                statusMessage = "已保存并切换为当前磨耳朵音色！"
                                isErrorStatus = false
                            }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "保存并启用",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (draft.isReady) palette.accent else palette.secondaryText
                        )
                    }
                }

                if (statusMessage != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = statusMessage!!,
                        fontSize = 12.sp,
                        color = if (isErrorStatus) palette.danger else palette.success,
                        lineHeight = 17.sp
                    )
                }
            }

            // Local Cache Card
            EditorialCard(cornerRadius = 15.dp, padding = 13.dp) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Storage, contentDescription = null, tint = palette.primaryText, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("本地离线缓存（自动复用）", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.primaryText)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "$cacheCount 条 · ${formatCacheBytes(cacheBytes)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "在线合成过的每一句都会按 SHA-256 缓存在本地（上限 100 MB），播过一次后断网也能零延迟离线听背，并自动预加载下一句。",
                    fontSize = 11.5.sp,
                    color = palette.secondaryText,
                    lineHeight = 16.sp
                )
                if (cacheCount > 0) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(palette.danger.copy(alpha = 0.12f))
                            .clickable {
                                scope.launch {
                                    audioManager.customClient.clearCacheAsync()
                                    refreshCacheStats()
                                    statusMessage = "已清空本地在线语音缓存。"
                                    isErrorStatus = false
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("清空语音缓存", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = palette.danger)
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetPill(title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.accentSoft)
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(title, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accent, maxLines = 1)
    }
}

@Composable
private fun ConfigInputField(
    label: String,
    value: String,
    placeholder: String,
    onValueChange: (String) -> Unit
) {
    val palette = LocalAppPalette.current
    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.secondaryText)
    Spacer(Modifier.height(4.dp))
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        placeholder = { Text(placeholder, fontSize = 12.5.sp, color = palette.secondaryText) },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.primaryText,
            unfocusedTextColor = palette.primaryText,
            cursorColor = palette.accent
        )
    )
}

private fun formatCacheBytes(bytes: Long): String {
    val mb = bytes / (1024.0 * 1024.0)
    return if (mb >= 1.0) String.format("%.1f MB", mb) else "${maxOf(0L, bytes / 1024L)} KB"
}
