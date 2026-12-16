package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.audio.BuiltInRockAudio
import com.example.data.audio.RockAudioEngine
import com.example.data.image.AlbumArtDiskCache
import com.example.data.model.Song
import com.example.data.repository.AlbumArtResolver
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OptimizationTest {

    @Test
    fun builtInDemoTracksGenerateValidWavAndCoverInParallel() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val tracksDir = File(context.filesDir, "rock_tracks")
        if (tracksDir.exists()) {
            tracksDir.deleteRecursively()
        }

        val songs = BuiltInRockAudio.getOrGenerateDemoTracks(context)
        assertEquals(4, songs.size)

        songs.forEach { song ->
            val audioFile = File(java.net.URI(song.uriString))
            assertTrue("Generated WAV must exist: ${audioFile.name}", audioFile.exists())
            assertTrue("Generated WAV must be non-empty", audioFile.length() > 1000)

            // Verify RIFF/WAVE header integrity
            val headerBytes = audioFile.inputStream().use { input ->
                ByteArray(12).also { buf -> input.read(buf) }
            }
            assertEquals("RIFF", String(headerBytes, 0, 4))
            assertEquals("WAVE", String(headerBytes, 8, 4))

            assertNotNull("Companion cover URI should exist", song.albumArtUriString)
        }
    }

    @OptIn(coil.annotation.ExperimentalCoilApi::class)
    @Test
    fun albumArtDiskCacheSnapshotLookupFindsCommittedEntry() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AlbumArtDiskCache.clearCache(context)
        val diskCache = AlbumArtDiskCache.createDiskCache(context)

        val songId = "opt_test_song_1"
        val cacheKey = "album_art_song_$songId"
        val editor = diskCache.openEditor(cacheKey)
        assertNotNull(editor)
        editor!!.data.toFile().writeBytes(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte()))
        val snapshot = editor.commitAndOpenSnapshot()
        snapshot?.close()

        val found = AlbumArtDiskCache.getCachedArtworkFile(context, songId)
        assertNotNull("Coil DiskCache snapshot file should be resolved by getCachedArtworkFile", found)
        assertTrue(found!!.exists() && found.length() == 4L)
    }

    @Test
    fun albumArtResolverCachesWithinLruBounds() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        AlbumArtResolver.clearCaches()
        val dir = File(context.cacheDir, "lru_art_test_${System.currentTimeMillis()}").apply { mkdirs() }
        val audio = File(dir, "track.mp3").apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val cover = File(dir, "cover.jpg").apply { writeBytes(byteArrayOf(4, 5, 6)) }

        val song = Song(
            id = "lru_song_1",
            title = "Track",
            artist = "Artist",
            album = "Album",
            durationMs = 60000L,
            uriString = audio.toURI().toString(),
            format = "MP3",
            isHiRes = false
        )

        val resolved = AlbumArtResolver.resolveAlbumArt(context, song)
        assertNotNull(resolved)
        assertTrue(resolved.toString().endsWith(cover.name))
    }

    @Test
    fun audioEnginePrecomputesEqWithoutErrors() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = RockAudioEngine.getInstance(context)
        engine.applyPreset("Bass Boost")
        val bands = engine.equalizerBands.value
        assertEquals(10, bands.size)
        assertEquals(8, bands[0].levelDb)
        engine.applyPreset("Flat")
        assertEquals(0, engine.equalizerBands.value[0].levelDb)
    }
}
