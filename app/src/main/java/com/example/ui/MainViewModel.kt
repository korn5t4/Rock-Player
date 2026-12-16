package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.BuiltInRockAudio
import com.example.data.audio.EqualizerBandInfo
import com.example.data.audio.RockAudioEngine
import com.example.data.model.CustomEqualizerPreset
import com.example.data.model.CustomThemeConfig
import com.example.data.model.RepeatMode
import com.example.data.model.Song
import com.example.data.model.VisualizerMode
import com.example.data.preferences.PlayerPreferences
import com.example.data.repository.MusicCacheRepository
import com.example.data.repository.MusicScanner
import com.example.data.repository.TrackCache
import com.example.data.usb.UsbDeviceManager
import com.example.data.usb.UsbFileItem
import com.example.data.usb.UsbStorageDevice
import com.example.ui.theme.PlayerSkinTheme
import com.example.ui.theme.PlayerSkins
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibrarySourceFilter {
    ALL,
    USB_ONLY,
    LOCAL_ONLY
}

enum class AppScreen {
    PLAYER,
    EQUALIZER,
    LIBRARY,
    SETTINGS
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PlayerPreferences(application)
    val audioEngine = RockAudioEngine.getInstance(application)
    val musicCache = MusicCacheRepository(application)

    // Room SQLite Cache Statistics
    val cachedTrackCount: StateFlow<Int> = musicCache.getTrackCountFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // Current Screen
    private val _currentScreen = MutableStateFlow(AppScreen.PLAYER)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    // Library
    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    // Remembered Folder State & Authorization
    private val _rememberedFolderUri = MutableStateFlow<String?>(prefs.savedFolderUri)
    val rememberedFolderUri: StateFlow<String?> = _rememberedFolderUri.asStateFlow()

    private val _rememberedFolderName = MutableStateFlow<String?>(prefs.savedFolderName)
    val rememberedFolderName: StateFlow<String?> = _rememberedFolderName.asStateFlow()

    private val _isFolderAuthorized = MutableStateFlow(
        prefs.savedFolderUri?.let { uriStr ->
            try {
                MusicScanner.isFolderPermissionGranted(application, Uri.parse(uriStr))
            } catch (e: Exception) {
                false
            }
        } ?: false
    )
    val isFolderAuthorized: StateFlow<Boolean> = _isFolderAuthorized.asStateFlow()

    // External USB Device Exploration & Detection
    val usbManager = UsbDeviceManager(application)
    val connectedUsbDevices: StateFlow<List<UsbStorageDevice>> = usbManager.connectedUsbDevices
    val usbStatusMessage: StateFlow<String?> = usbManager.usbStatusMessage

    // Source Filter (All / USB Only / Local Only)
    private val _sourceFilter = MutableStateFlow(LibrarySourceFilter.ALL)
    val sourceFilter: StateFlow<LibrarySourceFilter> = _sourceFilter.asStateFlow()

    fun setSourceFilter(filter: LibrarySourceFilter) {
        _sourceFilter.value = filter
    }

    // Filtered songs computed off the main thread
    val filteredSongs: StateFlow<List<Song>> = combine(_songs, _searchQuery, _sourceFilter) { list, query, filter ->
        val sourceFiltered = when (filter) {
            LibrarySourceFilter.ALL -> list
            LibrarySourceFilter.USB_ONLY -> list.filter { it.isUsb || it.folderName?.startsWith("USB", ignoreCase = true) == true }
            LibrarySourceFilter.LOCAL_ONLY -> list.filter { !it.isUsb && it.folderName?.startsWith("USB", ignoreCase = true) != true }
        }
        if (query.isBlank()) sourceFiltered
        else sourceFiltered.filter {
            it.title.contains(query, ignoreCase = true) ||
            it.artist.contains(query, ignoreCase = true) ||
            it.album.contains(query, ignoreCase = true) ||
            (it.folderName?.contains(query, ignoreCase = true) == true)
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Visualizer Mode
    private val _visualizerMode = MutableStateFlow(VisualizerMode.SPECTRUM_BARS)
    val visualizerMode: StateFlow<VisualizerMode> = _visualizerMode.asStateFlow()

    // Skin Theme & Personal Color Themes
    private val _customThemes = MutableStateFlow<List<CustomThemeConfig>>(prefs.getCustomThemes())
    val customThemes: StateFlow<List<CustomThemeConfig>> = _customThemes.asStateFlow()

    private val _currentSkin = MutableStateFlow(prefs.getActiveSkin())
    val currentSkin: StateFlow<PlayerSkinTheme> = _currentSkin.asStateFlow()

    // Settings
    private val _autoPlayOnStart = MutableStateFlow(prefs.autoPlayOnStart)
    val autoPlayOnStart: StateFlow<Boolean> = _autoPlayOnStart.asStateFlow()

    private val _lockScreenPlayerEnabled = MutableStateFlow(prefs.lockScreenPlayerEnabled)
    val lockScreenPlayerEnabled: StateFlow<Boolean> = _lockScreenPlayerEnabled.asStateFlow()

    private val _wakeScreenOnTrackChange = MutableStateFlow(prefs.wakeScreenOnTrackChange)
    val wakeScreenOnTrackChange: StateFlow<Boolean> = _wakeScreenOnTrackChange.asStateFlow()

    private val _showSongQualityAndType = MutableStateFlow(prefs.showSongQualityAndType)
    val showSongQualityAndType: StateFlow<Boolean> = _showSongQualityAndType.asStateFlow()

    // Personal / Custom Equalizer Presets
    private val _customPresets = MutableStateFlow<List<CustomEqualizerPreset>>(prefs.getCustomPresets())
    val customPresets: StateFlow<List<CustomEqualizerPreset>> = _customPresets.asStateFlow()

    init {
        // Load initial playback preferences
        audioEngine.setShuffle(prefs.shuffleEnabled)
        audioEngine.setRepeatMode(prefs.repeatMode)

        loadInitialMusicLibrary()
    }

    private fun loadInitialMusicLibrary() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                // 1 & 2. Run built-in demo generation and Room SQLite cache load concurrently
                val demoDeferred = async(Dispatchers.IO) { BuiltInRockAudio.getOrGenerateDemoTracks(getApplication()) }
                val cachedDeferred = async(Dispatchers.IO) { musicCache.getAllCachedSongs() }

                val demoSongs = demoDeferred.await()
                val cachedTracks = cachedDeferred.await()
                val currentList = demoSongs.toMutableList()

                if (cachedTracks.isNotEmpty()) {
                    val existingIds = currentList.mapTo(HashSet(currentList.size)) { it.id }
                    val newTracks = cachedTracks.filter { it.id !in existingIds }
                    currentList.addAll(newTracks)
                    _statusMessage.value = "⚡ Instant Cache: Loaded ${newTracks.size} tracks from Room SQLite DB"
                }

                val savedFolderUriStr = prefs.savedFolderUri
                var folderName = prefs.savedFolderName
                if (!savedFolderUriStr.isNullOrBlank()) {
                    val treeUri = Uri.parse(savedFolderUriStr)
                    val isAuth = MusicScanner.isFolderPermissionGranted(getApplication(), treeUri)
                    _isFolderAuthorized.value = isAuth
                    if (folderName == null) {
                        folderName = MusicScanner.getFolderDisplayName(getApplication(), treeUri)
                        prefs.savedFolderName = folderName
                    }
                    _rememberedFolderName.value = folderName
                }

                // 3. Fast device media store check if not already in cache
                if (cachedTracks.none { it.id.startsWith("mediastore_") }) {
                    try {
                        val mediaStoreSongs = MusicScanner.scanDeviceMediaStore(getApplication(), useCache = true)
                        val existingIds = currentList.map { it.id }.toSet()
                        currentList.addAll(mediaStoreSongs.filter { it.id !in existingIds })
                    } catch (e: Exception) {}
                }

                // Determine remembered song and playback time when app was closed
                val savedLastId = prefs.lastSongId
                val savedLastPos = prefs.lastPositionMs
                val targetIndex = if (savedLastId != null) {
                    val idx = currentList.indexOfFirst { it.id == savedLastId }
                    if (idx >= 0) idx else 0
                } else 0

                // Set songs immediately and restore the exact track and time played when closed!
                _songs.value = currentList
                audioEngine.setPlaylist(
                    songs = currentList,
                    startIndex = targetIndex,
                    startPlaying = _autoPlayOnStart.value,
                    savedPositionMs = savedLastPos
                )

                // 4. Background Fast Differential Sync: verify remembered folder for additions/removals
                if (!savedFolderUriStr.isNullOrBlank()) {
                    val treeUri = Uri.parse(savedFolderUriStr)
                    launch(Dispatchers.IO) {
                        try {
                            val cachedMap = _songs.value.associateBy { it.uriString }
                            val freshScanned = MusicScanner.scanDocumentTreeUri(
                                context = getApplication(),
                                treeUri = treeUri,
                                cachedTracksMap = cachedMap,
                                isUsbDevice = false
                            )
                            if (freshScanned.isNotEmpty()) {
                                val demoAndMedia = _songs.value.filter { it.isBuiltIn || it.id.startsWith("mediastore_") }
                                val merged = (demoAndMedia + freshScanned).distinctBy { it.id }
                                if (merged.size != _songs.value.size) {
                                    _songs.value = merged
                                    audioEngine.updatePlaylist(merged)
                                    prefs.savedFolderTrackCount = freshScanned.size
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                }

                // Restore saved EQ levels and preset name cleanly without overwriting preset to Custom
                val savedBands = prefs.getBandLevels()
                val preset = prefs.equalizerPreset
                if (preset.equals("Custom", ignoreCase = true) || savedBands != RockAudioEngine.PHOTO_ROCK_SETUP_DB) {
                    audioEngine.applyCustomPresetLevels(savedBands, preset)
                } else {
                    audioEngine.applyPreset(preset)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun savePlaybackState() {
        audioEngine.savePlaybackState()
    }

    fun closeApp() {
        audioEngine.savePlaybackState()
        audioEngine.stopAndRelease()
        try {
            com.example.data.service.RockPlaybackService.stop(getApplication())
        } catch (e: Exception) {}
    }

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    fun scanFolderUri(treeUri: Uri) {
        viewModelScope.launch {
            _isScanning.value = true
            _statusMessage.value = "Scanning folder (Fast Scan)..."
            val startTime = System.currentTimeMillis()
            try {
                // Ensure and remember persistable permission across restarts
                val granted = MusicScanner.takeAndPersistFolderPermission(getApplication(), treeUri)
                _isFolderAuthorized.value = granted
                prefs.isFolderAuthorized = granted

                val folderName = MusicScanner.getFolderDisplayName(getApplication(), treeUri)

                // Persist folder in preferences so app remembers it on restart!
                prefs.savedFolderUri = treeUri.toString()
                prefs.savedFolderName = folderName
                _rememberedFolderUri.value = treeUri.toString()
                _rememberedFolderName.value = folderName

                val currentSongList = ArrayList(_songs.value)
                val knownIds = currentSongList.mapTo(HashSet(currentSongList.size + 128)) { it.id }
                var lastEmitTime = System.currentTimeMillis()
                var newlyAddedCount = 0

                // Execute ultra-fast scan with Room database cache lookup and progressive live streaming
                val cachedMap = musicCache.getCachedSongsMap()
                val scanned = MusicScanner.scanDocumentTreeUri(
                    context = getApplication(),
                    treeUri = treeUri,
                    cachedTracksMap = cachedMap,
                    isUsbDevice = false,
                    onProgress = { batch, subFolderName ->
                        val fresh = batch.filter { knownIds.add(it.id) }
                        if (fresh.isNotEmpty()) {
                            currentSongList.addAll(fresh)
                            newlyAddedCount += fresh.size
                            val now = System.currentTimeMillis()
                            if (now - lastEmitTime > 250 || newlyAddedCount >= 50) {
                                lastEmitTime = now
                                newlyAddedCount = 0
                                _songs.value = ArrayList(currentSongList)
                                _statusMessage.value = "⚡ Scanning '${subFolderName}': ${currentSongList.size} tracks indexed..."
                            }
                        }
                    }
                )
                val durationMs = System.currentTimeMillis() - startTime

                if (scanned.isNotEmpty()) {
                    prefs.savedFolderTrackCount = scanned.size

                    // Incorporate any remaining scanned tracks not yet added
                    val finalFresh = scanned.filter { knownIds.add(it.id) }
                    if (finalFresh.isNotEmpty()) {
                        currentSongList.addAll(finalFresh)
                    }
                    _songs.value = currentSongList
                    audioEngine.updatePlaylist(currentSongList)
                    _statusMessage.value = "⚡ Fast Cache: Scanned ${scanned.size} tracks in ${durationMs}ms (Indexed in Room DB)!"
                } else {
                    _statusMessage.value = "Authorized '$folderName' (no audio files found inside)."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Error scanning folder: ${e.message}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun rescanRememberedFolder() {
        val uriStr = _rememberedFolderUri.value ?: return
        scanFolderUri(Uri.parse(uriStr))
    }

    fun clearRememberedFolder() {
        val uriStr = _rememberedFolderUri.value
        if (!uriStr.isNullOrBlank()) {
            try {
                getApplication<Application>().contentResolver.releasePersistableUriPermission(
                    Uri.parse(uriStr),
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                // Ignore if not held
            }
            viewModelScope.launch {
                musicCache.removeFolderTracks(uriStr)
            }
        }
        TrackCache.clearCache(getApplication())
        prefs.clearSavedFolder()
        _rememberedFolderUri.value = null
        _rememberedFolderName.value = null
        _isFolderAuthorized.value = false
        _statusMessage.value = "Remembered folder cleared."
        loadInitialMusicLibrary()
    }

    fun clearMusicScanCache() {
        viewModelScope.launch {
            _isScanning.value = true
            try {
                musicCache.clearCache()
                TrackCache.clearCache(getApplication())
                _statusMessage.value = "Music scan cache cleared from Room database."
                loadInitialMusicLibrary()
            } catch (e: Exception) {
                _statusMessage.value = "Error clearing cache: ${e.message}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun scanDeviceMediaStore() {
        viewModelScope.launch {
            _isScanning.value = true
            _statusMessage.value = "Scanning device music..."
            val startTime = System.currentTimeMillis()
            try {
                val scanned = MusicScanner.scanDeviceMediaStore(getApplication(), useCache = false)
                val durationMs = System.currentTimeMillis() - startTime
                val currentSongList = ArrayList(_songs.value)
                val knownIds = currentSongList.mapTo(HashSet(currentSongList.size + scanned.size)) { it.id }
                val newTracks = scanned.filter { knownIds.add(it.id) }
                if (newTracks.isNotEmpty()) {
                    currentSongList.addAll(newTracks)
                    _songs.value = currentSongList
                    if (audioEngine.currentSong.value != null) {
                        audioEngine.updatePlaylist(currentSongList)
                    } else {
                        audioEngine.setPlaylist(currentSongList, startIndex = 0, startPlaying = false)
                    }
                }
                _statusMessage.value = "⚡ Synced ${newTracks.size} songs from device storage in ${durationMs}ms (Saved in Room Cache)."
            } catch (e: Exception) {
                _statusMessage.value = "Scan error: ${e.message}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onAudioPermissionGranted() {
        audioEngine.retryVisualizerIfPermitted()
    }

    fun playSong(song: Song) {
        audioEngine.playSong(song, autoStart = true)
        prefs.lastSongId = song.id

        // Lazily enrich metadata in background without blocking playback
            if (!song.isBuiltIn && !song.uriString.startsWith("content://media/external/audio/")) {
                viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val enriched = MusicScanner.enrichMetadata(getApplication(), song)
                        if (enriched != song) {
                            val updated = _songs.value.map { if (it.id == song.id) enriched else it }
                            _songs.value = updated
                            audioEngine.updatePlaylist(updated)
                        }
                    } catch (e: Exception) {
                        // Keep fast values
                    }
                }
            }
    }

    fun togglePlayPause() {
        audioEngine.togglePlayPause()
        audioEngine.currentSong.value?.let {
            prefs.lastSongId = it.id
        }
    }

    fun playNext() {
        audioEngine.playNext()
        audioEngine.currentSong.value?.let {
            prefs.lastSongId = it.id
        }
    }

    fun playPrevious() {
        audioEngine.playPrevious()
        audioEngine.currentSong.value?.let {
            prefs.lastSongId = it.id
        }
    }

    fun seekTo(positionMs: Long) {
        audioEngine.seekTo(positionMs)
    }

    fun toggleShuffle() {
        val enabled = audioEngine.toggleShuffle()
        prefs.shuffleEnabled = enabled
    }

    fun cycleRepeatMode() {
        val mode = audioEngine.cycleRepeatMode()
        prefs.repeatMode = mode
    }

    fun setVisualizerMode(mode: VisualizerMode) {
        _visualizerMode.value = mode
    }

    fun setSkinTheme(skin: PlayerSkinTheme) {
        _currentSkin.value = skin
        prefs.selectedThemeId = skin.id
    }

    fun saveCustomTheme(config: CustomThemeConfig) {
        val updated = prefs.saveCustomTheme(config)
        _customThemes.value = updated
        val savedItem = updated.firstOrNull { it.name.equals(config.name, ignoreCase = true) } ?: config
        val skin = savedItem.toPlayerSkinTheme()
        _currentSkin.value = skin
        prefs.selectedThemeId = skin.id
        _statusMessage.value = "🎨 Applied personal theme '${savedItem.name}'"
    }

    fun deleteCustomTheme(id: String) {
        val target = _customThemes.value.firstOrNull { it.id == id }
        val updated = prefs.deleteCustomTheme(id)
        _customThemes.value = updated
        if (_currentSkin.value.id == id) {
            setSkinTheme(PlayerSkins.ClassicSfondo)
        }
        if (target != null) {
            _statusMessage.value = "Deleted theme '${target.name}'"
        }
    }

    fun setAutoPlayOnStart(enabled: Boolean) {
        _autoPlayOnStart.value = enabled
        prefs.autoPlayOnStart = enabled
    }

    fun setLockScreenPlayerEnabled(enabled: Boolean) {
        _lockScreenPlayerEnabled.value = enabled
        prefs.lockScreenPlayerEnabled = enabled
    }

    fun setWakeScreenOnTrackChange(enabled: Boolean) {
        _wakeScreenOnTrackChange.value = enabled
        prefs.wakeScreenOnTrackChange = enabled
    }

    fun setShowSongQualityAndType(enabled: Boolean) {
        _showSongQualityAndType.value = enabled
        prefs.showSongQualityAndType = enabled
    }

    fun launchLockScreenPlayerPreview() {
        com.example.ui.lockscreen.LockScreenPlayerActivity.launch(getApplication())
    }

    fun setEqualizerBand(bandIndex: Short, dbLevel: Int) {
        audioEngine.setBandLevel(bandIndex, dbLevel)
        val levels = audioEngine.equalizerBands.value.map { it.levelDb }
        prefs.saveBandLevels(levels)
        prefs.equalizerPreset = "Custom"
    }

    fun applyEqualizerPreset(presetName: String) {
        audioEngine.applyPreset(presetName)
        val levels = audioEngine.equalizerBands.value.map { it.levelDb }
        prefs.saveBandLevels(levels)
        prefs.equalizerPreset = presetName
    }

    fun savePersonalPreset(name: String) {
        val trimmed = name.trim()
        if (trimmed.isBlank()) return
        val currentLevels = audioEngine.equalizerBands.value.map { it.levelDb }
        val newPreset = CustomEqualizerPreset(
            name = trimmed,
            levels = currentLevels
        )
        val updatedList = prefs.saveCustomPreset(newPreset)
        _customPresets.value = updatedList
        prefs.saveBandLevels(currentLevels)
        prefs.equalizerPreset = trimmed
        audioEngine.applyCustomPresetLevels(currentLevels, trimmed)
        _statusMessage.value = "💾 Saved personal preset '$trimmed'"
    }

    fun deletePersonalPreset(id: String) {
        val presetToDelete = _customPresets.value.find { it.id == id }
        val updatedList = prefs.deleteCustomPreset(id)
        _customPresets.value = updatedList
        if (presetToDelete != null) {
            _statusMessage.value = "Deleted preset '${presetToDelete.name}'"
            if (audioEngine.currentPreset.value.equals(presetToDelete.name, ignoreCase = true)) {
                applyEqualizerPreset("Classic Rock")
            }
        }
    }

    fun applyPersonalPreset(preset: CustomEqualizerPreset) {
        audioEngine.applyCustomPresetLevels(preset.levels, preset.name)
        prefs.saveBandLevels(preset.levels)
        prefs.equalizerPreset = preset.name
    }

    fun refreshUsbDevices() {
        usbManager.refreshDevices()
    }

    suspend fun exploreUsbDirectory(
        device: UsbStorageDevice,
        currentPath: String? = null,
        treeUri: Uri? = null
    ): List<UsbFileItem> {
        return usbManager.exploreDirectory(device, currentPath, treeUri)
    }

    fun scanUsbDevice(device: UsbStorageDevice, treeUri: Uri? = null) {
        viewModelScope.launch {
            _isScanning.value = true
            _statusMessage.value = "Scanning USB Storage '${device.name}'..."
            try {
                if (treeUri != null) {
                    MusicScanner.takeAndPersistFolderPermission(getApplication(), treeUri)
                }
                val scanned = usbManager.scanUsbDeviceTracks(device, treeUri)
                if (scanned.isNotEmpty()) {
                    musicCache.saveScannedSongs(scanned, folderUri = "USB: ${device.name}", sourceType = "USB")
                    val existing = _songs.value.toMutableList()
                    val existingIds = existing.map { it.id }.toSet()
                    val newTracks = scanned.filter { it.id !in existingIds }
                    existing.addAll(newTracks)
                    _songs.value = existing
                    audioEngine.updatePlaylist(existing)
                    _statusMessage.value = "⚡ Explored '${device.name}' • Added ${newTracks.size} rock tracks from USB!"
                } else {
                    _statusMessage.value = "Explored '${device.name}' • No compatible audio files found."
                }
            } catch (e: Exception) {
                _statusMessage.value = "Error scanning USB device: ${e.message}"
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun playUsbFileDirect(item: UsbFileItem, device: UsbStorageDevice) {
        val (artist, title) = MusicScanner.fastParseTrackDetails(item.name, device.name)
        val ext = item.name.substringAfterLast('.', "").uppercase()
        val isHiRes = ext == "FLAC" || ext == "WAV"
        val song = Song(
            id = "usb_direct_${item.uriString.hashCode()}",
            title = title,
            artist = artist,
            album = device.name,
            durationMs = 210000L,
            uriString = item.uriString,
            format = ext,
            isHiRes = isHiRes,
            folderName = "USB: ${device.name}",
            bitrateKbps = if (isHiRes) 1411 else 320,
            sampleRateHz = if (isHiRes) 48000 else 44100,
            isUsb = true
        )
        val current = _songs.value.toMutableList()
        if (current.none { it.id == song.id || it.uriString == song.uriString }) {
            current.add(0, song)
            _songs.value = current
            audioEngine.updatePlaylist(current)
        }
        audioEngine.playSong(song, autoStart = true)
        _statusMessage.value = "Playing directly from USB: ${song.title}"
    }

    override fun onCleared() {
        super.onCleared()
        usbManager.unregisterUsbReceiver()
        audioEngine.release()
    }
}
