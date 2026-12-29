package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.prefs.LiteSettings
import com.example.data.prefs.TelegramWebEngine
import com.example.data.prefs.ThemeMode
import com.example.ui.theme.LocalLiteColors
import com.example.ui.web.formatBytesShort
import java.util.Locale

data class RamStats(
    val usedHeapMb: Float = 0f,
    val maxHeapMb: Float = 1f,
    val cacheBytes: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EcoBottomSheet(
    settings: LiteSettings,
    stats: RamStats,
    onDismiss: () -> Unit,
    onEngineChange: (TelegramWebEngine) -> Unit,
    onDisableAnimationsChange: (Boolean) -> Unit,
    onBlockImagesChange: (Boolean) -> Unit,
    onAmoledBlackChange: (Boolean) -> Unit,
    onFullScreenChange: (Boolean) -> Unit,
    onTextZoomChange: (Int) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onClearCache: () -> Unit,
    onReload: () -> Unit,
    onResetSession: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val liteColors = LocalLiteColors.current
    var confirmLogout by remember { mutableStateOf(false) }

    val heapFraction = if (stats.maxHeapMb > 0f) {
        (stats.usedHeapMb / stats.maxHeapMb).coerceIn(0f, 1f)
    } else 0f

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "LiteGram · Еко-панель",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Live RAM & Cache Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ОЗП застосунку (JVM)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = String.format(
                                Locale.US,
                                "%.1f / %.0f МБ",
                                stats.usedHeapMb,
                                stats.maxHeapMb
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { heapFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (heapFraction > 0.78f) MaterialTheme.colorScheme.error else liteColors.ecoGood,
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Кеш на диску: ${formatBytesShort(stats.cacheBytes)} · Вхід за номером телефону",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Engine Switch (Web K / Web A)
            Column {
                Text(
                    text = "Версія Telegram Web",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelegramWebEngine.entries.forEach { engine ->
                        FilterChip(
                            selected = settings.webEngine == engine,
                            onClick = { onEngineChange(engine) },
                            label = {
                                Text(
                                    if (engine == TelegramWebEngine.WEB_K) "Web K (легка)"
                                    else "Web A"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("engine_chip_${engine.key}")
                        )
                    }
                }
            }

            // Eco Toggles
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, liteColors.divider),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    EcoSwitchRow(
                        title = "Без анімацій і розмиття",
                        subtitle = "Вищий FPS на слабкому CPU/GPU",
                        checked = settings.disableAnimations,
                        onCheckedChange = onDisableAnimationsChange,
                        testTag = "eco_disable_anim"
                    )
                    HorizontalDivider(color = liteColors.divider, thickness = 0.75.dp)
                    EcoSwitchRow(
                        title = "Не завантажувати картинки",
                        subtitle = "Економія трафіку та ОЗП на 2G/3G",
                        checked = settings.blockImages,
                        onCheckedChange = onBlockImagesChange,
                        testTag = "eco_block_images"
                    )
                    HorizontalDivider(color = liteColors.divider, thickness = 0.75.dp)
                    EcoSwitchRow(
                        title = "AMOLED чорний фон",
                        subtitle = "Економія батареї на OLED-екранах",
                        checked = settings.amoledBlack,
                        onCheckedChange = onAmoledBlackChange,
                        testTag = "eco_amoled"
                    )
                    HorizontalDivider(color = liteColors.divider, thickness = 0.75.dp)
                    EcoSwitchRow(
                        title = "Повний екран",
                        subtitle = "Приховати верхню панель (лише кнопка)",
                        checked = settings.fullScreenMode,
                        onCheckedChange = onFullScreenChange,
                        testTag = "eco_fullscreen"
                    )
                }
            }

            // Text zoom
            Column {
                Text(
                    text = "Масштаб тексту: ${settings.textZoomPercent}%",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(85, 100, 115, 130).forEach { zoom ->
                        FilterChip(
                            selected = settings.textZoomPercent == zoom,
                            onClick = { onTextZoomChange(zoom) },
                            label = { Text("$zoom%") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Theme selector
            Column {
                Text(
                    text = "Тема оболонки",
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onClearCache,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("eco_clear_cache_btn")
                ) {
                    Text("Очистити кеш")
                }
                OutlinedButton(
                    onClick = {
                        onReload()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Оновити")
                }
            }

            OutlinedButton(
                onClick = { confirmLogout = true },
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.error
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("eco_reset_session_btn")
            ) {
                Text("Скинути сесію (вийти з акаунта)")
            }
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Скинути сесію?") },
            text = { Text("Усі cookies та локальні дані Telegram Web буде видалено. Доведеться знову увійти за номером телефону.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        confirmLogout = false
                        onResetSession()
                        onDismiss()
                    }
                ) { Text("Вийти") }
            },
            dismissButton = {
                TextButton(onClick = { confirmLogout = false }) { Text("Скасувати") }
            }
        )
    }
}

@Composable
private fun EcoSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
