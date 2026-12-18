package com.example.ui

import android.content.res.Configuration
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.audio.EqualizerBandInfo
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.model.VisualizerMode
import com.example.data.usb.UsbStorageDevice
import com.example.ui.LibrarySourceFilter
import com.example.ui.components.EqualizerView
import com.example.ui.components.LibraryView
import com.example.ui.components.PersistentMiniPlayerOverlay
import com.example.ui.components.SettingsView
import com.example.ui.components.SkinPlayerView
import com.example.ui.theme.PlayerSkinTheme

@Composable
fun RockPlayerApp(
    viewModel: MainViewModel,
    onCloseApp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    val currentScreen by viewModel.currentScreen.collectAsState()
    val currentSkin by viewModel.currentSkin.collectAsState()

    var showExitConfirmDialog by remember { mutableStateOf(false) }

    // System Back Handler: Return to Player screen if in other tabs, or confirm exit if on Player screen
    BackHandler {
        if (currentScreen != AppScreen.PLAYER) {
            viewModel.navigateTo(AppScreen.PLAYER)
        } else {
            showExitConfirmDialog = true
        }
    }

    val currentSong by viewModel.audioEngine.currentSong.collectAsState()
    val isPlaying by viewModel.audioEngine.isPlaying.collectAsState()
    val durationMs by viewModel.audioEngine.durationMs.collectAsState()
    val repeatMode by viewModel.audioEngine.repeatMode.collectAsState()
    val isShuffle by viewModel.audioEngine.isShuffle.collectAsState()

    val equalizerBands by viewModel.audioEngine.equalizerBands.collectAsState()
    val currentPreset by viewModel.audioEngine.currentPreset.collectAsState()
    val visualizerMode by viewModel.visualizerMode.collectAsState()

    val filteredSongs by viewModel.filteredSongs.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val autoPlayOnStart by viewModel.autoPlayOnStart.collectAsState()
    val rememberedFolderUri by viewModel.rememberedFolderUri.collectAsState()
    val rememberedFolderName by viewModel.rememberedFolderName.collectAsState()
    val isFolderAuthorized by viewModel.isFolderAuthorized.collectAsState()
    val lockScreenPlayerEnabled by viewModel.lockScreenPlayerEnabled.collectAsState()
    val wakeScreenOnTrackChange by viewModel.wakeScreenOnTrackChange.collectAsState()
    val showSongQualityAndType by viewModel.showSongQualityAndType.collectAsState()

    val connectedUsbDevices by viewModel.connectedUsbDevices.collectAsState()
    val usbStatusMessage by viewModel.usbStatusMessage.collectAsState()
    val sourceFilter by viewModel.sourceFilter.collectAsState()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(currentSkin.backgroundColor)
    ) {
        val isExpandedWidth = maxWidth >= 720.dp
        val isMediumWidth = maxWidth in 540.dp..719.dp
        val isCompactLandscape = isLandscape && maxHeight < 500.dp
        val useSideNav = isExpandedWidth || isMediumWidth || isCompactLandscape

        if (useSideNav) {
            // Side NavigationRail for Tablets, Foldables, Landscape, and Desktop
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(currentSkin.backgroundColor)
            ) {
                NavigationRail(
                    windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical),
                    containerColor = currentSkin.surfaceColor,
                    contentColor = Color.White,
                    header = {
                        Image(
                            painter = painterResource(id = R.drawable.ic_rock_medallion),
                            contentDescription = "Rock Player",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 4.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                        )
                    },
                    modifier = Modifier.testTag("bottom_nav_bar")
                ) {
                    NavigationRailItem(
                        selected = currentScreen == AppScreen.PLAYER,
                        onClick = { viewModel.navigateTo(AppScreen.PLAYER) },
                        icon = {
                            Image(
                                painter = painterResource(id = R.drawable.ic_rock_medallion),
                                contentDescription = "Player",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .alpha(if (currentScreen == AppScreen.PLAYER) 1f else 0.55f)
                            )
                        },
                        label = { Text("Player", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = currentSkin.albumFrameColor,
                            selectedTextColor = currentSkin.albumFrameColor,
                            indicatorColor = currentSkin.albumFrameColor.copy(alpha = 0.15f),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        ),
                        modifier = Modifier.testTag("nav_tab_player")
                    )

                    NavigationRailItem(
                        selected = currentScreen == AppScreen.EQUALIZER,
                        onClick = { viewModel.navigateTo(AppScreen.EQUALIZER) },
                        icon = {
                            Icon(
                                Icons.Default.Equalizer,
                                contentDescription = "Equalizer",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("EQ & Viz", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = currentSkin.albumFrameColor,
                            selectedTextColor = currentSkin.albumFrameColor,
                            indicatorColor = currentSkin.albumFrameColor.copy(alpha = 0.15f),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        ),
                        modifier = Modifier.testTag("nav_tab_equalizer")
                    )

                    NavigationRailItem(
                        selected = currentScreen == AppScreen.LIBRARY,
                        onClick = { viewModel.navigateTo(AppScreen.LIBRARY) },
                        icon = {
                            Icon(
                                Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = "Library",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Tracks", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = currentSkin.textCyanColor,
                            selectedTextColor = currentSkin.textCyanColor,
                            indicatorColor = currentSkin.textCyanColor.copy(alpha = 0.15f),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        ),
                        modifier = Modifier.testTag("nav_tab_library")
                    )

                    NavigationRailItem(
                        selected = currentScreen == AppScreen.SETTINGS,
                        onClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                        icon = {
                            Icon(
                                Icons.Default.Settings,
                                contentDescription = "Settings",
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Settings", fontSize = 10.sp, fontFamily = FontFamily.Monospace) },
                        colors = NavigationRailItemDefaults.colors(
                            selectedIconColor = currentSkin.controlIconsColor,
                            selectedTextColor = currentSkin.controlIconsColor,
                            indicatorColor = currentSkin.controlIconsColor.copy(alpha = 0.15f),
                            unselectedIconColor = Color.Gray,
                            unselectedTextColor = Color.Gray
                        ),
                        modifier = Modifier.testTag("nav_tab_settings")
                    )

                    NavigationRailItem(
                        selected = false,
                        onClick = { showExitConfirmDialog = true },
                        icon = {
                            Icon(
                                Icons.Default.PowerSettingsNew,
                                contentDescription = "Close App",
                                tint = Color(0xFFFF5252),
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        label = { Text("Exit", fontSize = 10.sp, color = Color(0xFFFF5252), fontFamily = FontFamily.Monospace) },
                        colors = NavigationRailItemDefaults.colors(
                            unselectedIconColor = Color(0xFFFF5252),
                            unselectedTextColor = Color(0xFFFF5252)
                        ),
                        modifier = Modifier.testTag("nav_tab_exit")
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                ) {
                    // Persistent Mini-Player Overlay (Visible in wide layouts when in Equalizer, Library or Settings)
                    AnimatedVisibility(
                        visible = currentScreen != AppScreen.PLAYER && currentSong != null,
                        enter = slideInVertically { -it } + fadeIn(),
                        exit = slideOutVertically { -it } + fadeOut(),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    ) {
                        PersistentMiniPlayerOverlay(
                            audioEngine = viewModel.audioEngine,
                            skin = currentSkin,
                            showSongQualityAndType = showSongQualityAndType,
                            onBarClick = { viewModel.navigateTo(AppScreen.PLAYER) },
                            onPlayPause = { viewModel.togglePlayPause() },
                            onNext = { viewModel.playNext() },
                            onPrevious = { viewModel.playPrevious() }
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        AppScreenContent(
                            currentScreen = currentScreen,
                            viewModel = viewModel,
                            currentSkin = currentSkin,
                            currentSong = currentSong,
                            isPlaying = isPlaying,
                            durationMs = durationMs,
                            repeatMode = repeatMode,
                            isShuffle = isShuffle,
                            equalizerBands = equalizerBands,
                            currentPreset = currentPreset,
                            visualizerMode = visualizerMode,
                            filteredSongs = filteredSongs,
                            searchQuery = searchQuery,
                            isScanning = isScanning,
                            statusMessage = statusMessage,
                            autoPlayOnStart = autoPlayOnStart,
                            rememberedFolderUri = rememberedFolderUri,
                            rememberedFolderName = rememberedFolderName,
                            isFolderAuthorized = isFolderAuthorized,
                            lockScreenPlayerEnabled = lockScreenPlayerEnabled,
                            wakeScreenOnTrackChange = wakeScreenOnTrackChange,
                            showSongQualityAndType = showSongQualityAndType,
                            connectedUsbDevices = connectedUsbDevices,
                            usbStatusMessage = usbStatusMessage,
                            sourceFilter = sourceFilter,
                            onCloseApp = { showExitConfirmDialog = true }
                        )
                    }
                }
            }
        } else {
            // Portrait Mode: Standard Scaffold with Bottom Navigation
            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                modifier = Modifier.fillMaxSize(),
                containerColor = currentSkin.backgroundColor,
                bottomBar = {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Persistent Mini-Player Overlay (Visible when in Equalizer, Library or Settings)
                        AnimatedVisibility(
                            visible = currentScreen != AppScreen.PLAYER && currentSong != null,
                            enter = slideInVertically { it } + fadeIn(),
                            exit = slideOutVertically { it } + fadeOut()
                        ) {
                            PersistentMiniPlayerOverlay(
                                audioEngine = viewModel.audioEngine,
                                skin = currentSkin,
                                showSongQualityAndType = showSongQualityAndType,
                                onBarClick = { viewModel.navigateTo(AppScreen.PLAYER) },
                                onPlayPause = { viewModel.togglePlayPause() },
                                onNext = { viewModel.playNext() },
                                onPrevious = { viewModel.playPrevious() }
                            )
                        }

                        // Bottom Navigation
                        NavigationBar(
                            windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                            containerColor = currentSkin.surfaceColor,
                            contentColor = Color.White,
                            tonalElevation = 8.dp,
                            modifier = Modifier.testTag("bottom_nav_bar")
                        ) {
                            NavigationBarItem(
                                selected = currentScreen == AppScreen.PLAYER,
                                onClick = { viewModel.navigateTo(AppScreen.PLAYER) },
                                icon = {
                                    Image(
                                        painter = painterResource(id = R.drawable.ic_rock_medallion),
                                        contentDescription = "Player",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .alpha(if (currentScreen == AppScreen.PLAYER) 1f else 0.55f)
                                    )
                                },
                                label = { Text("Player", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = currentSkin.albumFrameColor,
                                    selectedTextColor = currentSkin.albumFrameColor,
                                    indicatorColor = currentSkin.albumFrameColor.copy(alpha = 0.15f),
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                ),
                                modifier = Modifier.testTag("nav_tab_player")
                            )

                            NavigationBarItem(
                                selected = currentScreen == AppScreen.EQUALIZER,
                                onClick = { viewModel.navigateTo(AppScreen.EQUALIZER) },
                                icon = {
                                    Icon(
                                        Icons.Default.Equalizer,
                                        contentDescription = "Equalizer",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text("EQ & Viz", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = currentSkin.albumFrameColor,
                                    selectedTextColor = currentSkin.albumFrameColor,
                                    indicatorColor = currentSkin.albumFrameColor.copy(alpha = 0.15f),
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                ),
                                modifier = Modifier.testTag("nav_tab_equalizer")
                            )

                            NavigationBarItem(
                                selected = currentScreen == AppScreen.LIBRARY,
                                onClick = { viewModel.navigateTo(AppScreen.LIBRARY) },
                                icon = {
                                    Icon(
                                        Icons.AutoMirrored.Filled.QueueMusic,
                                        contentDescription = "Library",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text("Tracks", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = currentSkin.textCyanColor,
                                    selectedTextColor = currentSkin.textCyanColor,
                                    indicatorColor = currentSkin.textCyanColor.copy(alpha = 0.15f),
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                ),
                                modifier = Modifier.testTag("nav_tab_library")
                            )

                            NavigationBarItem(
                                selected = currentScreen == AppScreen.SETTINGS,
                                onClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                                icon = {
                                    Icon(
                                        Icons.Default.Settings,
                                        contentDescription = "Settings",
                                        modifier = Modifier.size(22.dp)
                                    )
                                },
                                label = { Text("Settings", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = currentSkin.controlIconsColor,
                                    selectedTextColor = currentSkin.controlIconsColor,
                                    indicatorColor = currentSkin.controlIconsColor.copy(alpha = 0.15f),
                                    unselectedIconColor = Color.Gray,
                                    unselectedTextColor = Color.Gray
                                ),
                                modifier = Modifier.testTag("nav_tab_settings")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    AppScreenContent(
                        currentScreen = currentScreen,
                        viewModel = viewModel,
                        currentSkin = currentSkin,
                        currentSong = currentSong,
                        isPlaying = isPlaying,
                        durationMs = durationMs,
                        repeatMode = repeatMode,
                        isShuffle = isShuffle,
                        equalizerBands = equalizerBands,
                        currentPreset = currentPreset,
                        visualizerMode = visualizerMode,
                        filteredSongs = filteredSongs,
                        searchQuery = searchQuery,
                        isScanning = isScanning,
                        statusMessage = statusMessage,
                        autoPlayOnStart = autoPlayOnStart,
                        rememberedFolderUri = rememberedFolderUri,
                        rememberedFolderName = rememberedFolderName,
                        isFolderAuthorized = isFolderAuthorized,
                        lockScreenPlayerEnabled = lockScreenPlayerEnabled,
                        wakeScreenOnTrackChange = wakeScreenOnTrackChange,
                        showSongQualityAndType = showSongQualityAndType,
                        connectedUsbDevices = connectedUsbDevices,
                        usbStatusMessage = usbStatusMessage,
                        sourceFilter = sourceFilter,
                        onCloseApp = { showExitConfirmDialog = true }
                    )
                }
            }
        }

        // Close Application Confirmation Dialog
        if (showExitConfirmDialog) {
            AlertDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = Color(0xFFFF5252),
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Exit Rock Player?",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                },
                text = {
                    Text(
                        text = "Current track and exact playback position will be remembered when you reopen the app.",
                        color = Color(0xFFCCCCCC),
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showExitConfirmDialog = false
                            onCloseApp()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F)),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("confirm_exit_button")
                    ) {
                        Icon(
                            Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Close App", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showExitConfirmDialog = false }) {
                        Text("Cancel", color = Color.LightGray)
                    }
                },
                containerColor = Color(0xFF1E2026),
                shape = RoundedCornerShape(16.dp)
            )
        }
    }
}

@Composable
private fun AppScreenContent(
    currentScreen: AppScreen,
    viewModel: MainViewModel,
    currentSkin: PlayerSkinTheme,
    currentSong: Song?,
    isPlaying: Boolean,
    durationMs: Long,
    repeatMode: RepeatMode,
    isShuffle: Boolean,
    equalizerBands: List<EqualizerBandInfo>,
    currentPreset: String,
    visualizerMode: VisualizerMode,
    filteredSongs: List<Song>,
    searchQuery: String,
    isScanning: Boolean,
    statusMessage: String?,
    autoPlayOnStart: Boolean,
    rememberedFolderUri: String? = null,
    rememberedFolderName: String? = null,
    isFolderAuthorized: Boolean = false,
    lockScreenPlayerEnabled: Boolean = true,
    wakeScreenOnTrackChange: Boolean = false,
    connectedUsbDevices: List<UsbStorageDevice> = emptyList(),
    usbStatusMessage: String? = null,
    sourceFilter: LibrarySourceFilter = LibrarySourceFilter.ALL,
    showSongQualityAndType: Boolean = false,
    onCloseApp: () -> Unit = {}
) {
    when (currentScreen) {
        AppScreen.PLAYER -> {
            val emptyBars = remember { FloatArray(0) }
            val emptyWave = remember { FloatArray(0) }

            SkinPlayerView(
                currentSong = currentSong,
                isPlaying = isPlaying,
                currentPositionMs = 0L,
                durationMs = durationMs,
                repeatMode = repeatMode,
                isShuffle = isShuffle,
                skin = currentSkin,
                visualizerBars = emptyBars,
                waveform = emptyWave,
                visualizerMode = visualizerMode,
                onPlayPause = { viewModel.togglePlayPause() },
                onNext = { viewModel.playNext() },
                onPrevious = { viewModel.playPrevious() },
                onSeek = { viewModel.seekTo(it) },
                onToggleShuffle = { viewModel.toggleShuffle() },
                onCycleRepeat = { viewModel.cycleRepeatMode() },
                onOpenEqualizer = { viewModel.navigateTo(AppScreen.EQUALIZER) },
                onOpenLibrary = { viewModel.navigateTo(AppScreen.LIBRARY) },
                onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                onVisualizerModeChange = { viewModel.setVisualizerMode(it) },
                visualizerPeaks = null,
                onCloseApp = onCloseApp,
                positionFlow = viewModel.audioEngine.currentPositionMs,
                barsFlow = viewModel.audioEngine.visualizerBars,
                peaksFlow = viewModel.audioEngine.visualizerPeaks,
                waveformFlow = viewModel.audioEngine.waveformPoints
            )
        }

        AppScreen.EQUALIZER -> {
            val customPresets by viewModel.customPresets.collectAsState()
            val emptyBars = remember { FloatArray(0) }
            val emptyWave = remember { FloatArray(0) }

            EqualizerView(
                bands = equalizerBands,
                currentPreset = currentPreset,
                visualizerBars = emptyBars,
                waveform = emptyWave,
                visualizerMode = visualizerMode,
                isPlaying = isPlaying,
                skin = currentSkin,
                onBandChange = { bandIndex, db -> viewModel.setEqualizerBand(bandIndex, db) },
                onPresetSelect = { viewModel.applyEqualizerPreset(it) },
                onVisualizerModeChange = { viewModel.setVisualizerMode(it) },
                albumArtUri = currentSong?.albumArtUri,
                visualizerPeaks = null,
                customPresets = customPresets,
                onSavePersonalPreset = { viewModel.savePersonalPreset(it) },
                onDeletePersonalPreset = { viewModel.deletePersonalPreset(it) },
                onApplyPersonalPreset = { viewModel.applyPersonalPreset(it) },
                barsFlow = viewModel.audioEngine.visualizerBars,
                peaksFlow = viewModel.audioEngine.visualizerPeaks,
                waveformFlow = viewModel.audioEngine.waveformPoints
            )
        }

        AppScreen.LIBRARY -> {
            LibraryView(
                songs = filteredSongs,
                currentSong = currentSong,
                isPlaying = isPlaying,
                isScanning = isScanning,
                statusMessage = statusMessage,
                searchQuery = searchQuery,
                skin = currentSkin,
                rememberedFolderName = rememberedFolderName,
                rememberedFolderUri = rememberedFolderUri,
                isFolderAuthorized = isFolderAuthorized,
                connectedUsbDevices = connectedUsbDevices,
                usbStatusMessage = usbStatusMessage,
                sourceFilter = sourceFilter,
                showSongQualityAndType = showSongQualityAndType,
                onSourceFilterChange = { viewModel.setSourceFilter(it) },
                onRefreshUsbDevices = { viewModel.refreshUsbDevices() },
                onExploreUsbDirectory = { device, path, uri ->
                    viewModel.exploreUsbDirectory(device, path, uri)
                },
                onPlayUsbFileDirect = { fileItem, device ->
                    viewModel.playUsbFileDirect(fileItem, device)
                },
                onScanUsbDevice = { device, uri ->
                    viewModel.scanUsbDevice(device, uri)
                },
                onSongClick = { viewModel.playSong(it) },
                onFolderPicked = { viewModel.scanFolderUri(it) },
                onRescanFolder = { viewModel.rescanRememberedFolder() },
                onClearFolder = { viewModel.clearRememberedFolder() },
                onScanDevice = { viewModel.scanDeviceMediaStore() },
                onSearchChange = { viewModel.onSearchQueryChange(it) },
                onClearStatus = { viewModel.clearStatusMessage() }
            )
        }

        AppScreen.SETTINGS -> {
            val cachedTrackCount by viewModel.cachedTrackCount.collectAsState()
            val customThemes by viewModel.customThemes.collectAsState()
            SettingsView(
                autoPlayOnStart = autoPlayOnStart,
                currentSkin = currentSkin,
                rememberedFolderName = rememberedFolderName,
                isFolderAuthorized = isFolderAuthorized,
                lockScreenPlayerEnabled = lockScreenPlayerEnabled,
                wakeScreenOnTrackChange = wakeScreenOnTrackChange,
                cachedTrackCount = cachedTrackCount,
                showSongQualityAndType = showSongQualityAndType,
                onShowSongQualityAndTypeChange = { viewModel.setShowSongQualityAndType(it) },
                onClearScanCache = { viewModel.clearMusicScanCache() },
                customThemes = customThemes,
                onSaveCustomTheme = { viewModel.saveCustomTheme(it) },
                onDeleteCustomTheme = { viewModel.deleteCustomTheme(it) },
                onAutoPlayChange = { viewModel.setAutoPlayOnStart(it) },
                onSelectSkin = { viewModel.setSkinTheme(it) },
                onLockScreenPlayerChange = { viewModel.setLockScreenPlayerEnabled(it) },
                onWakeScreenOnTrackChange = { viewModel.setWakeScreenOnTrackChange(it) },
                onPreviewLockScreenPlayer = { viewModel.launchLockScreenPlayerPreview() },
                onFolderPicked = { viewModel.scanFolderUri(it) },
                onRescanFolder = { viewModel.rescanRememberedFolder() },
                onClearFolder = { viewModel.clearRememberedFolder() },
                onCloseApp = onCloseApp
            )
        }
    }
}
