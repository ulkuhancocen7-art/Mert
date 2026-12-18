package com.example.ui.screens

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import android.os.StatFs
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddAlarm
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.ListeningStats
import com.example.data.db.ReminderEntity
import com.example.notifications.NotificationHelper
import com.example.ui.components.MetadataBadge
import com.example.ui.theme.LocalZonePalette
import com.example.ui.theme.ThemeMode
import com.example.widget.DalgaMusicWidgetProvider

@Composable
fun ProfileScreen(
    stats: ListeningStats,
    language: AppLanguage,
    themeMode: ThemeMode,
    reminders: List<ReminderEntity>,
    currentTrackTitle: String?,
    currentTrackArtist: String?,
    ownerName: String,
    hapticsEnabled: Boolean,
    keepScreenOn: Boolean,
    strings: AppStrings,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSaveOwnerName: (String) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleKeepScreenOn: (Boolean) -> Unit,
    onOpenColorStudio: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onAddReminder: (String, Int, Int) -> Unit,
    onToggleReminder: (ReminderEntity) -> Unit,
    onDeleteReminder: (ReminderEntity) -> Unit,
    onSendTestNotification: () -> Unit
) {
    val palette = LocalZonePalette.current
    val context = LocalContext.current
    var hasNotifPerm by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    var showAddReminderDialog by remember { mutableStateOf(false) }
    var reminderLabel by remember { mutableStateOf("") }
    var reminderHour by remember { mutableIntStateOf(18) }
    var reminderMinute by remember { mutableIntStateOf(30) }
    var draftOwnerName by remember(ownerName) { mutableStateOf(ownerName) }

    val deviceModel = remember {
        val mfg = Build.MANUFACTURER.orEmpty().replaceFirstChar { it.uppercase() }
        val mdl = Build.MODEL.orEmpty()
        if (mdl.startsWith(mfg, ignoreCase = true)) mdl else "$mfg $mdl".trim()
    }
    val freeStorageGb = remember {
        runCatching {
            val stat = StatFs(context.filesDir.absolutePath)
            val bytes = stat.availableBlocksLong * stat.blockSizeLong
            String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0))
        }.getOrDefault("—")
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPerm = granted
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.contentBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = strings.profileTitle,
                style = MaterialTheme.typography.headlineSmall,
                color = palette.contentFg
            )
        }

        // Real "My Device" phone adaptation & personalization card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, palette.accent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                    .testTag("my_device_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Smartphone, contentDescription = strings.myDeviceTitle, tint = palette.accent)
                        }
                        Column {
                            Text(strings.myDeviceTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.contentFg)
                            Text(strings.myDeviceSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.contentMuted)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1.3f)) {
                            Text(strings.deviceModelLabel, style = MaterialTheme.typography.labelSmall, color = palette.contentMuted)
                            Text(deviceModel, style = MaterialTheme.typography.labelLarge, color = palette.contentFg, maxLines = 1)
                        }
                        Column(modifier = Modifier.weight(0.9f)) {
                            Text(strings.androidVersionLabel, style = MaterialTheme.typography.labelSmall, color = palette.contentMuted)
                            Text("Android ${Build.VERSION.RELEASE}", style = MaterialTheme.typography.labelLarge, color = palette.contentFg, maxLines = 1)
                        }
                        Column(modifier = Modifier.weight(0.8f)) {
                            Text(strings.freeStorageLabel, style = MaterialTheme.typography.labelSmall, color = palette.contentMuted)
                            Text(freeStorageGb, style = MaterialTheme.typography.labelLarge, color = palette.accent, maxLines = 1)
                        }
                    }

                    // Personal owner name greeting
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = draftOwnerName,
                            onValueChange = { draftOwnerName = it },
                            label = { Text(strings.ownerNameLabel) },
                            placeholder = { Text(strings.ownerNameHint) },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("owner_name_input")
                        )
                        Button(
                            onClick = { onSaveOwnerName(draftOwnerName) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier.testTag("save_owner_name_btn")
                        ) {
                            Text(strings.save)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.hapticsLabel, style = MaterialTheme.typography.labelLarge, color = palette.contentFg)
                            Text(strings.hapticsDesc, style = MaterialTheme.typography.bodySmall, color = palette.contentMuted)
                        }
                        Switch(
                            checked = hapticsEnabled,
                            onCheckedChange = onToggleHaptics,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.keepScreenOnLabel, style = MaterialTheme.typography.labelLarge, color = palette.contentFg)
                            Text(strings.keepScreenOnDesc, style = MaterialTheme.typography.bodySmall, color = palette.contentMuted)
                        }
                        Switch(
                            checked = keepScreenOn,
                            onCheckedChange = onToggleKeepScreenOn,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onAccent,
                                checkedTrackColor = palette.accent
                            )
                        )
                    }
                }
            }
        }

        // User Listening Stats 2x2 grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = strings.statsPlays,
                        value = stats.totalPlays.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = strings.statsMinutes,
                        value = "${stats.totalMinutes} ${strings.minutes}",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = strings.statsDownloads,
                        value = "${stats.downloadedCount} • ${String.format("%.1f", stats.storageUsedMb)}${strings.mb}",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = strings.statsStreak,
                        value = "${stats.streakDays}d",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Weekly Activity Bar Chart
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.weeklyActivity,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.contentFg
                    )
                    val maxVal = (stats.weeklyMinutes.maxOrNull() ?: 1).coerceAtLeast(1)
                    val dayLabels = if (language == AppLanguage.TR) {
                        listOf("P", "S", "Ç", "P", "C", "C", "B")
                    } else {
                        listOf("6d", "5d", "4d", "3d", "2d", "Y", "T")
                    }
                    val animatedRatios = stats.weeklyMinutes.mapIndexed { idx, v ->
                        animateFloatAsState(
                            targetValue = v.toFloat() / maxVal.toFloat(),
                            animationSpec = spring(stiffness = 180f),
                            label = "bar_$idx"
                        ).value
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        val count = animatedRatios.size
                        val slotW = size.width / count
                        val barW = slotW * 0.56f
                        animatedRatios.forEachIndexed { i, ratio ->
                            val x = i * slotW + (slotW - barW) / 2f
                            // Background track
                            drawRoundRect(
                                color = palette.contentBorder,
                                topLeft = Offset(x, 0f),
                                size = Size(barW, size.height),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                            val h = (size.height * ratio).coerceAtLeast(8f)
                            drawRoundRect(
                                color = if (i == count - 1) palette.accent else palette.accent.copy(alpha = 0.55f),
                                topLeft = Offset(x, size.height - h),
                                size = Size(barW, h),
                                cornerRadius = CornerRadius(10f, 10f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        dayLabels.forEach { d ->
                            Text(d, style = MaterialTheme.typography.labelSmall, color = palette.contentMuted)
                        }
                    }

                    if (stats.topGenres.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = strings.topGenres,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.contentFg
                        )
                        val total = stats.topGenres.sumOf { it.second }.coerceAtLeast(1)
                        stats.topGenres.forEach { (genre, count) ->
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(genre, style = MaterialTheme.typography.bodySmall, color = palette.contentFg)
                                    Text("$count", style = MaterialTheme.typography.labelSmall, color = palette.contentMuted)
                                }
                                LinearProgressIndicator(
                                    progress = { count.toFloat() / total.toFloat() },
                                    color = palette.accent,
                                    trackColor = palette.contentBorder,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Appearance & Language Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Language, null, tint = palette.accent)
                        Text(strings.languageTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.contentFg)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = language == lang,
                                onClick = { onSelectLanguage(lang) },
                                label = { Text(lang.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    labelColor = palette.contentFg
                                ),
                                modifier = Modifier.testTag("lang_chip_${lang.code}")
                            )
                        }
                    }

                    Text(strings.themeModeTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.contentFg)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.SYSTEM to strings.themeSystem
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onSelectThemeMode(mode) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    labelColor = palette.contentFg
                                )
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onOpenColorStudio,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Palette, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.colorStudio, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onOpenEqualizer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Equalizer, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.equalizer, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Home Screen Widget Preview & Pin Card
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.Widgets, null, tint = palette.accent)
                        Column {
                            Text(strings.widgetTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.contentFg)
                            Text(strings.widgetSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.contentMuted)
                        }
                    }
                    // Visual mirror of the actual home widget
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0E1018))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(palette.accent),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("D", color = palette.onAccent, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(currentTrackTitle ?: strings.appName, color = Color.White, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            Text(currentTrackArtist ?: strings.selectTrackPrompt, color = Color.White.copy(alpha = 0.65f), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFFF5A36)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("▶", color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Button(
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val manager = AppWidgetManager.getInstance(context)
                                val provider = ComponentName(context, DalgaMusicWidgetProvider::class.java)
                                if (manager.isRequestPinAppWidgetSupported) {
                                    manager.requestPinAppWidget(provider, null, null)
                                    Toast.makeText(context, strings.widgetPinnedHint, Toast.LENGTH_SHORT).show()
                                } else {
                                    Toast.makeText(context, strings.widgetUnsupported, Toast.LENGTH_LONG).show()
                                }
                            } else {
                                Toast.makeText(context, strings.widgetUnsupported, Toast.LENGTH_LONG).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pin_widget_btn")
                    ) {
                        Text(strings.pinWidgetButton)
                    }
                }
            }
        }

        // Notifications & Listening Reminders
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, tint = palette.accent)
                            Column {
                                Text(strings.remindersTitle, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = palette.contentFg)
                                Text(strings.remindersSubtitle, style = MaterialTheme.typography.bodySmall, color = palette.contentMuted)
                            }
                        }
                        IconButton(
                            onClick = { showAddReminderDialog = true },
                            modifier = Modifier.testTag("add_reminder_btn")
                        ) {
                            Icon(Icons.Outlined.AddAlarm, contentDescription = strings.addReminder, tint = palette.accent)
                        }
                    }

                    if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent.copy(alpha = 0.12f))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.notificationPermissionHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.contentFg,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text(strings.grantPermission)
                            }
                        }
                    }

                    reminders.forEach { reminder ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.contentBg)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Schedule, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(reminder.label, style = MaterialTheme.typography.labelLarge, color = palette.contentFg)
                                Text(
                                    String.format("%02d:%02d", reminder.hour, reminder.minute),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.contentMuted
                                )
                            }
                            Switch(
                                checked = reminder.enabled,
                                onCheckedChange = { onToggleReminder(reminder) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                            IconButton(onClick = { onDeleteReminder(reminder) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = palette.contentMuted)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            if (!hasNotifPerm && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSendTestNotification()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("send_test_notif_btn")
                    ) {
                        Text(strings.sendTestNotification)
                    }
                }
            }
        }

        // Future Roadmap (Play-compliant preview — no ad SDKs or fake billing!)
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.roadmapTitle,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.contentFg
                    )
                    RoadmapRow(Icons.Rounded.QueueMusic, strings.roadmapOfflinePlaylists, strings.roadmapStatusReady, true)
                    RoadmapRow(Icons.Rounded.CloudQueue, strings.roadmapCloudSync, strings.roadmapStatusSoon, false)
                    RoadmapRow(Icons.Rounded.AutoAwesome, strings.roadmapPremium, strings.roadmapStatusSoon, false)
                }
            }
        }

        item { Spacer(Modifier.height(90.dp)) }
    }

    if (showAddReminderDialog) {
        AlertDialog(
            onDismissRequest = { showAddReminderDialog = false },
            title = { Text(strings.addReminder) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = reminderLabel,
                        onValueChange = { reminderLabel = it },
                        placeholder = { Text(strings.reminderLabelHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = String.format("%02d:%02d", reminderHour, reminderMinute),
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accent
                    )
                    Slider(
                        value = reminderHour.toFloat(),
                        onValueChange = { reminderHour = it.toInt() },
                        valueRange = 0f..23f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )
                    Slider(
                        value = reminderMinute.toFloat(),
                        onValueChange = { reminderMinute = it.toInt() },
                        valueRange = 0f..59f,
                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddReminder(reminderLabel, reminderHour, reminderMinute)
                        reminderLabel = ""
                        showAddReminderDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddReminderDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val palette = LocalZonePalette.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = palette.contentCard,
        modifier = modifier.border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = palette.contentMuted)
            Text(value, style = MaterialTheme.typography.titleLarge, color = palette.contentFg, maxLines = 1)
        }
    }
}

@Composable
private fun RoadmapRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    status: String,
    isReady: Boolean
) {
    val palette = LocalZonePalette.current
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
            Icon(
                imageVector = if (isReady) Icons.Rounded.CheckCircle else icon,
                contentDescription = null,
                tint = if (isReady) palette.accent else palette.contentMuted,
                modifier = Modifier.size(20.dp)
            )
            Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.contentFg)
        }
        MetadataBadge(
            text = status,
            bg = if (isReady) palette.accent.copy(alpha = 0.16f) else palette.contentBorder,
            fg = if (isReady) palette.accent else palette.contentMuted
        )
    }
}
