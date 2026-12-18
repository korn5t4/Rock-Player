package com.example.ui.components

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.net.Uri
import android.os.Build
import android.widget.Toast
import com.example.ui.widget.RockPlayerWidgetProvider
import com.example.ui.widget.RockPlayerWidget4x2Provider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FolderSpecial
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircleFilled
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.image.AlbumArtDiskCache
import com.example.data.model.CustomThemeConfig
import com.example.data.repository.MusicScanner
import com.example.ui.theme.PlayerSkinTheme
import com.example.ui.theme.PlayerSkins

@Composable
fun SettingsView(
    autoPlayOnStart: Boolean,
    currentSkin: PlayerSkinTheme,
    rememberedFolderName: String? = null,
    isFolderAuthorized: Boolean = false,
    lockScreenPlayerEnabled: Boolean = true,
    wakeScreenOnTrackChange: Boolean = false,
    onAutoPlayChange: (Boolean) -> Unit,
    onSelectSkin: (PlayerSkinTheme) -> Unit,
    onLockScreenPlayerChange: (Boolean) -> Unit = {},
    onWakeScreenOnTrackChange: (Boolean) -> Unit = {},
    onPreviewLockScreenPlayer: () -> Unit = {},
    onFolderPicked: (Uri) -> Unit = {},
    onRescanFolder: () -> Unit = {},
    onClearFolder: () -> Unit = {},
    cachedTrackCount: Int = 0,
    showSongQualityAndType: Boolean = false,
    onShowSongQualityAndTypeChange: (Boolean) -> Unit = {},
    onClearScanCache: () -> Unit = {},
    customThemes: List<CustomThemeConfig> = emptyList(),
    onSaveCustomTheme: (CustomThemeConfig) -> Unit = {},
    onDeleteCustomTheme: (String) -> Unit = {},
    onCloseApp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    var showThemeCustomizer by remember { mutableStateOf(false) }
    var editingThemeConfig by remember { mutableStateOf<CustomThemeConfig?>(null) }
    var themeToDelete by remember { mutableStateOf<CustomThemeConfig?>(null) }

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            MusicScanner.takeAndPersistFolderPermission(context, uri)
            onFolderPicked(uri)
        }
    }

    if (showThemeCustomizer) {
        ThemeCustomizerDialog(
            initialTheme = editingThemeConfig,
            existingCustomThemes = customThemes,
            onDismiss = {
                showThemeCustomizer = false
                editingThemeConfig = null
            },
            onSaveTheme = { config ->
                showThemeCustomizer = false
                editingThemeConfig = null
                onSaveCustomTheme(config)
            }
        )
    }

    themeToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { themeToDelete = null },
            title = {
                Text(
                    text = "Delete Personal Theme?",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            },
            text = {
                Text(
                    text = "Remove '${target.name}' from your personal themes?",
                    color = Color(0xFFCCCCCC),
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val id = target.id
                        themeToDelete = null
                        onDeleteCustomTheme(id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.testTag("confirm_delete_theme_button")
                ) {
                    Text("Delete", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { themeToDelete = null }) {
                    Text("Cancel", color = Color.LightGray)
                }
            },
            containerColor = Color(0xFF1E2026),
            shape = RoundedCornerShape(16.dp)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(currentSkin.backgroundColor),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
        // Header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(currentSkin.albumFrameColor.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = null,
                    tint = currentSkin.albumFrameColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "ROCK SETTINGS",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 1.sp
                )
                Text(
                    text = "Player options & customizable dark themes",
                    color = currentSkin.textSecondaryColor,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // SECTION 1: PLAYBACK OPTIONS (Auto Play on Start)
        Text(
            text = "PLAYBACK AUTOMATION",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier.fillMaxWidth().testTag("auto_play_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(currentSkin.playButtonColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.PlayCircleFilled,
                            contentDescription = null,
                            tint = currentSkin.playButtonColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Auto-play on App Start",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Automatically start playing songs as soon as Rock Player opens",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Switch(
                    checked = autoPlayOnStart,
                    onCheckedChange = onAutoPlayChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = currentSkin.playButtonColor,
                        checkedTrackColor = currentSkin.albumFrameColor,
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color(0xFF2A2A32)
                    ),
                    modifier = Modifier.testTag("auto_play_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Display Song Quality & Type Toggle
        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("song_quality_display_card")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(currentSkin.albumFrameColor.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.HighQuality,
                            contentDescription = null,
                            tint = currentSkin.albumFrameColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Display Song Quality & Type",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Show audio format badges (MP3, FLAC, HI-RES) on tracks",
                            color = Color.Gray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Switch(
                    checked = showSongQualityAndType,
                    onCheckedChange = onShowSongQualityAndTypeChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = currentSkin.playButtonColor,
                        checkedTrackColor = currentSkin.albumFrameColor,
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color(0xFF2A2A32)
                    ),
                    modifier = Modifier.testTag("song_quality_switch")
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION: REMEMBERED MUSIC FOLDER
        Text(
            text = "MUSIC FOLDER MEMORY",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_remembered_folder_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(currentSkin.albumFrameColor.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.FolderSpecial,
                                contentDescription = null,
                                tint = currentSkin.albumFrameColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Selected Folder",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (rememberedFolderName != null) rememberedFolderName else "No folder remembered yet",
                                color = if (rememberedFolderName != null) currentSkin.albumFrameColor else Color.Gray,
                                fontSize = 12.sp,
                                fontWeight = if (rememberedFolderName != null) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (rememberedFolderName != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (isFolderAuthorized) Color(0xFF00E676) else currentSkin.albumFrameColor)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = if (isFolderAuthorized) "✓ AUTHORIZED" else "REMEMBERED",
                                    color = Color.Black,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(currentSkin.textCyanColor.copy(alpha = 0.2f))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "FAST CACHE",
                                    color = currentSkin.textCyanColor,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (isFolderAuthorized)
                        "Folder permission is permanently remembered. Tracks are indexed into local cache for instant launch with zero waiting time."
                    else
                        "The app remembers this folder and caches all your audio tracks for instant playback on start.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentSkin.albumFrameColor,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (rememberedFolderName != null) "Change Folder" else "Select Folder",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    if (rememberedFolderName != null) {
                        OutlinedButton(
                            onClick = onRescanFolder,
                            shape = RoundedCornerShape(8.dp),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = androidx.compose.ui.graphics.SolidColor(currentSkin.textCyanColor.copy(alpha = 0.7f))
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = currentSkin.textCyanColor)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Rescan", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = onClearFolder,
                            shape = RoundedCornerShape(8.dp),
                            border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
                                brush = androidx.compose.ui.graphics.SolidColor(Color.Gray.copy(alpha = 0.5f))
                            ),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.LightGray)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Forget", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION: FAST MUSIC SCAN CACHE (ROOM SQLITE)
        Text(
            text = "FAST MUSIC SCAN CACHE (ROOM SQLITE)",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_music_cache_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF00E5FF).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Bolt,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Zero-Latency Music Scanning",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "High-speed Room SQLite local persistent index",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF00E676))
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "⚡ ACTIVE",
                            color = Color.Black,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Scanned tracks from your folders, device MediaStore, and USB OTG drives are indexed directly into a local SQLite database. Subsequent scans and app launches load in milliseconds with zero perceptible wait time.",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Cache Stats Row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF16161D))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Cached Tracks in Database",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                        Text(
                            text = if (cachedTrackCount > 0) "$cachedTrackCount tracks indexed" else "Ready to index tracks",
                            color = currentSkin.albumFrameColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF232530))
                            .border(1.dp, Color(0xFF383C4A), RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Storage,
                                contentDescription = null,
                                tint = Color(0xFF00E5FF),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "SQLITE",
                                color = Color(0xFF00E5FF),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        onClearScanCache()
                        Toast.makeText(context, "Music scan cache cleared from Room database", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_clear_music_cache"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFFF5252)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f))
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clear Music Scan Cache",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION: HOME SCREEN MINI PLAYER WIDGET
        Text(
            text = "HOME SCREEN MINI PLAYER",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_home_widget_card")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Widgets,
                        contentDescription = null,
                        tint = currentSkin.albumFrameColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Android Home Screen Widget",
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Control rock playback, view album art, track duration, and adjust playback directly from your home screen without opening the app.",
                    color = Color.LightGray,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 4x2 Studio Deck Widget Preview Mockup
                Text(
                    text = "STUDIO DECK (4x2)",
                    color = Color(0xFFFFD700),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFF141720))
                        .border(1.5.dp, Color(0xFF363E50), RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Column {
                        // Top Deck Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "⚡ ROCK STUDIO DECK",
                                color = Color(0xFFFFD700),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(Color(0xFF212735))
                                        .border(1.dp, Color(0xFF00E5FF), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "EQ: ROCK",
                                        color = Color(0xFF00E5FF),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Color(0xFF2A2F3D))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "HI-RES",
                                        color = Color(0xFFFFD700),
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Middle Content: Large Album Art + Info
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFF0A0C10))
                                    .border(1.5.dp, Color(0xFF4A5568), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.GraphicEq,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD700),
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Highway to Hell",
                                    color = Color(0xFF00E5FF),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "AC/DC • Rock Classics",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    maxLines = 1
                                )
                                Text(
                                    text = "FLAC • 1411 kbps • 24-bit/96kHz",
                                    color = Color(0xFF8E97A8),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(4.dp))

                                // Progress
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(Color(0xFF2A2F3D))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(0.42f)
                                            .height(3.dp)
                                            .background(Color(0xFF00E5FF))
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("01:28", color = Color(0xFF00E5FF), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                    Text("03:28", color = Color(0xFF8E97A8), fontSize = 9.sp, fontFamily = FontFamily.Monospace)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Controls Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, tint = Color(0xFF00E5FF), modifier = Modifier.size(18.dp))
                            Icon(Icons.Default.SkipPrevious, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE53935)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = Color(0xFF8E97A8), modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Pin 4x2 Widget Button
                Button(
                    onClick = {
                        val appWidgetManager = AppWidgetManager.getInstance(context)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                            val provider = ComponentName(context, RockPlayerWidget4x2Provider::class.java)
                            appWidgetManager.requestPinAppWidget(provider, null, null)
                        } else {
                            Toast.makeText(
                                context,
                                "Touch & hold your home screen, choose 'Widgets', and select Rock Player Deck (4x2)!",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentSkin.albumFrameColor,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_pin_home_widget_4x2")
                ) {
                    Icon(
                        Icons.Default.Widgets,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add 4x2 Studio Deck to Home Screen",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Also provide 4x1 Compact Mini Player
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "COMPACT MINI BAR (4x1)",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "Single-row compact mini player",
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            val appWidgetManager = AppWidgetManager.getInstance(context)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager != null && appWidgetManager.isRequestPinAppWidgetSupported) {
                                val provider = ComponentName(context, RockPlayerWidgetProvider::class.java)
                                appWidgetManager.requestPinAppWidget(provider, null, null)
                            } else {
                                Toast.makeText(
                                    context,
                                    "Touch & hold your home screen, choose 'Widgets', and select Rock Player Mini (4x1)!",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_pin_home_widget_4x1")
                    ) {
                        Text("Add 4x1 Mini", fontSize = 11.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 2: CUSTOMIZABLE DARK THEME
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CUSTOMIZABLE DARK THEMES",
                color = currentSkin.textCyanColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                letterSpacing = 1.sp
            )
            OutlinedButton(
                onClick = {
                    editingThemeConfig = null
                    showThemeCustomizer = true
                },
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.albumFrameColor.copy(alpha = 0.8f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = currentSkin.albumFrameColor,
                    containerColor = currentSkin.albumFrameColor.copy(alpha = 0.12f)
                ),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.testTag("btn_create_personal_theme")
            ) {
                Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("+ Personal Color", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(currentSkin.surfaceColor)
                .border(1.dp, currentSkin.cardBorderColor, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (customThemes.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = null,
                        tint = currentSkin.albumFrameColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "MY PERSONAL COLOR THEMES (${customThemes.size})",
                        color = currentSkin.albumFrameColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }

                customThemes.forEach { customConfig ->
                    val customSkin = customConfig.toPlayerSkinTheme()
                    val isSelected = currentSkin.id == customConfig.id
                    PersonalThemeOptionItem(
                        skin = customSkin,
                        isSelected = isSelected,
                        onSelect = { onSelectSkin(customSkin) },
                        onEdit = {
                            editingThemeConfig = customConfig
                            showThemeCustomizer = true
                        },
                        onDelete = { themeToDelete = customConfig }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "BUILT-IN ROCK THEMES",
                    color = Color.LightGray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            PlayerSkins.allSkins.forEach { skin ->
                val isSelected = currentSkin.id == skin.id
                SkinThemeOptionItem(
                    skin = skin,
                    isSelected = isSelected,
                    onSelect = { onSelectSkin(skin) },
                    onCustomizeFromSkin = {
                        editingThemeConfig = CustomThemeConfig(
                            name = "${skin.name.substringBefore(" (")} Remix",
                            primaryColorArgb = skin.albumFrameColor.toArgb().toLong() and 0xFFFFFFFFL,
                            secondaryColorArgb = skin.textCyanColor.toArgb().toLong() and 0xFFFFFFFFL,
                            highlightColorArgb = skin.playButtonColor.toArgb().toLong() and 0xFFFFFFFFL,
                            backgroundColorArgb = skin.backgroundColor.toArgb().toLong() and 0xFFFFFFFFL,
                            surfaceColorArgb = skin.surfaceColor.toArgb().toLong() and 0xFFFFFFFFL,
                            autoHarmonize = false
                        )
                        showThemeCustomizer = true
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 3: HI-RES AUDIO FORMAT SUPPORT
        Text(
            text = "AUDIO ENGINE & HI-RES CAPABILITY",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.HighQuality,
                        contentDescription = null,
                        tint = currentSkin.albumFrameColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Lossless & Hi-Res Format Decoder",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                val formats = listOf(
                    "FLAC" to "24-bit / 96kHz Lossless",
                    "WAV" to "Uncompressed Linear PCM",
                    "MP3" to "MPEG-1 Layer 3 (up to 320kbps)",
                    "AAC / M4A" to "Advanced Audio Coding",
                    "OGG / OPUS" to "Low-latency Vorbis Stream"
                )

                formats.forEach { (fmt, desc) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = fmt,
                            color = currentSkin.textCyanColor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = desc,
                            color = Color.LightGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 4: LOCAL DISK CACHE & HARDWARE ACCELERATION
        Text(
            text = "ALBUM ARTWORK CACHE & PERFORMANCE",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        var cacheSizeBytes by remember {
            mutableStateOf(AlbumArtDiskCache.getCacheSizeBytes(context))
        }

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_album_art_cache")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Refresh,
                        contentDescription = null,
                        tint = currentSkin.albumFrameColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Coil Local Disk Cache",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "High-speed local disk caching with GPU hardware-bitmap decoding. Eliminates repeated ContentResolver and Storage Access Framework disk reads during list scrolling, saving battery and ensuring 60/120 FPS performance.",
                    color = Color(0xFFCCCCCC),
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                val cacheMb = "%.2f MB".format(cacheSizeBytes / (1024.0 * 1024.0))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF16161D))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Current Disk Cache Size",
                        color = Color.Gray,
                        fontSize = 12.sp
                    )
                    Text(
                        text = cacheMb,
                        color = currentSkin.albumFrameColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = {
                        AlbumArtDiskCache.clearCache(context)
                        cacheSizeBytes = AlbumArtDiskCache.getCacheSizeBytes(context)
                        Toast.makeText(context, "Album artwork disk cache cleared", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_clear_art_cache"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = currentSkin.albumFrameColor
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.albumFrameColor.copy(alpha = 0.5f))
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Clear Album Artwork Cache",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // SECTION 5: LOCK SCREEN MINI PLAYER
        Text(
            text = "LOCK SCREEN MINI PLAYER",
            color = currentSkin.textCyanColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp
        )
        Spacer(modifier = Modifier.height(8.dp))

        Card(
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.cardBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("card_lockscreen_settings")
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Show Mini Player When Device Is Locked",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Display playback controls, album cover, and real-time visualizer directly on the lock screen without unlocking your phone.",
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Switch(
                        checked = lockScreenPlayerEnabled,
                        onCheckedChange = onLockScreenPlayerChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = currentSkin.albumFrameColor,
                            checkedTrackColor = currentSkin.albumFrameColor.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("switch_lockscreen_player")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Wake Screen On Track Change",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Briefly illuminate the lock screen to preview album art and title when a new rock song begins.",
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                    Switch(
                        checked = wakeScreenOnTrackChange,
                        onCheckedChange = onWakeScreenOnTrackChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = currentSkin.albumFrameColor,
                            checkedTrackColor = currentSkin.albumFrameColor.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.testTag("switch_wake_screen")
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onPreviewLockScreenPlayer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_preview_lockscreen"),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = currentSkin.albumFrameColor
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, currentSkin.albumFrameColor)
                ) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Preview Lock Screen Mini Player",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Exit / Close Application Section
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_exit_card"),
            colors = CardDefaults.cardColors(containerColor = currentSkin.surfaceColor),
            shape = RoundedCornerShape(14.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFF5252).copy(alpha = 0.5f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.PowerSettingsNew,
                        contentDescription = "Exit Application",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Exit Rock Player",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Remembers exact track & time played, stops playback, and closes cleanly.",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onCloseApp,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("settings_close_app_button")
                ) {
                    Icon(
                        Icons.Default.PowerSettingsNew,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CLOSE APPLICATION",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Branding Footer
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_rock_medallion),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "Rock Player • Engineered for True Rock & Metal",
                color = Color.Gray,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
}

@Composable
private fun PersonalThemeOptionItem(
    skin: PlayerSkinTheme,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color(0x33FFFFFF) else Color(0x16FFFFFF))
            .border(
                1.dp,
                if (isSelected) skin.albumFrameColor else skin.albumFrameColor.copy(alpha = 0.35f),
                RoundedCornerShape(10.dp)
            )
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("personal_theme_option_${skin.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = skin.name,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(skin.albumFrameColor.copy(alpha = 0.22f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "PERSONAL",
                        color = skin.albumFrameColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeSwatchCircle(skin.albumFrameColor)
                ThemeSwatchCircle(skin.textCyanColor)
                ThemeSwatchCircle(skin.playButtonColor)
                ThemeSwatchCircle(skin.surfaceColor)
                ThemeSwatchCircle(skin.backgroundColor)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("btn_edit_theme_${skin.id}")
            ) {
                Icon(
                    Icons.Default.Edit,
                    contentDescription = "Edit personal theme",
                    tint = skin.textCyanColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("btn_delete_theme_${skin.id}")
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete personal theme",
                    tint = Color(0xFFFF6B6B),
                    modifier = Modifier.size(18.dp)
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(skin.albumFrameColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SkinThemeOptionItem(
    skin: PlayerSkinTheme,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onCustomizeFromSkin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (isSelected) Color(0x33FFFFFF) else Color(0x10FFFFFF))
            .border(
                1.dp,
                if (isSelected) skin.albumFrameColor else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .clickable { onSelect() }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("theme_option_${skin.id}"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = skin.name,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ThemeSwatchCircle(skin.albumFrameColor)
                ThemeSwatchCircle(skin.textCyanColor)
                ThemeSwatchCircle(skin.playButtonColor)
                ThemeSwatchCircle(skin.backgroundColor)
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onCustomizeFromSkin,
                modifier = Modifier.testTag("btn_remix_theme_${skin.id}")
            ) {
                Icon(
                    Icons.Default.ColorLens,
                    contentDescription = "Customize personal color from ${skin.name}",
                    tint = Color.LightGray,
                    modifier = Modifier.size(18.dp)
                )
            }
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(skin.albumFrameColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSwatchCircle(color: Color) {
    Box(
        modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.5f), CircleShape)
    )
}
