package com.example.data.audio

import android.content.Context
import android.net.Uri
import com.example.R
import com.example.data.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin

object BuiltInRockAudio {

    private val CHORD_INTERVALS = doubleArrayOf(1.0, 1.5, 1.334, 1.2)

    suspend fun getOrGenerateDemoTracks(context: Context): List<Song> = withContext(Dispatchers.IO) {
        val tracksDir = File(context.filesDir, "rock_tracks")
        if (!tracksDir.exists()) {
            tracksDir.mkdirs()
        }

        val trackConfigs = listOf(
            RockTrackConfig(
                fileName = "electric_thunder.wav",
                title = "Electric Thunder",
                artist = "Iron Riff",
                album = "Hard Rock Anthems",
                baseBpm = 132,
                rootFreq = 110.0, // A2 power chord
                isHiRes = true,
                format = "FLAC/WAV",
                sampleRate = 48000,
                durationSeconds = 18,
                drawableResId = R.drawable.cover_electric_thunder
            ),
            RockTrackConfig(
                fileName = "highway_overdrive.wav",
                title = "Highway Overdrive",
                artist = "The Neon Skulls",
                album = "Speed & Gasoline",
                baseBpm = 144,
                rootFreq = 82.4, // E2 heavy metal riff
                isHiRes = true,
                format = "FLAC/WAV",
                sampleRate = 48000,
                durationSeconds = 16,
                drawableResId = R.drawable.cover_highway_overdrive
            ),
            RockTrackConfig(
                fileName = "midnight_stomp.wav",
                title = "Midnight Stomp",
                artist = "Black Velvet",
                album = "Dark Voltage",
                baseBpm = 118,
                rootFreq = 98.0, // G2 rock groove
                isHiRes = false,
                format = "MP3",
                sampleRate = 44100,
                durationSeconds = 20,
                drawableResId = R.drawable.cover_midnight_stomp
            ),
            RockTrackConfig(
                fileName = "rebel_screamer.wav",
                title = "Rebel Screamer",
                artist = "Thunderstruck",
                album = "Live at Arena",
                baseBpm = 150,
                rootFreq = 146.8, // D3 classic rock
                isHiRes = true,
                format = "FLAC/WAV",
                sampleRate = 48000,
                durationSeconds = 17,
                drawableResId = R.drawable.cover_rebel_screamer
            )
        )

        coroutineScope {
            trackConfigs.mapIndexed { index, config ->
                async(Dispatchers.Default) {
                    val file = File(tracksDir, config.fileName)
                    file.parentFile?.mkdirs()
                    if (!file.exists() || file.length() < 1000) {
                        generateRockWav(file, config)
                    }

                    // Copy companion *.jpg album cover alongside audio file
                    val jpgFileName = config.fileName.substringBeforeLast('.') + ".jpg"
                    val jpgFile = File(tracksDir, jpgFileName)
                    if (!jpgFile.exists() || jpgFile.length() < 1000) {
                        try {
                            jpgFile.parentFile?.mkdirs()
                            context.resources.openRawResource(config.drawableResId).use { input ->
                                BufferedOutputStream(FileOutputStream(jpgFile), 16384).use { output ->
                                    input.copyTo(output)
                                }
                            }
                        } catch (_: Exception) {
                            // Ignore if app data dir is torn down concurrently during tests
                        }
                    }

                    val artUriString = if (jpgFile.exists() && jpgFile.length() > 0) {
                        Uri.fromFile(jpgFile).toString()
                    } else null

                    Song(
                        id = "builtin_rock_$index",
                        title = config.title,
                        artist = config.artist,
                        album = config.album,
                        durationMs = (config.durationSeconds * 1000).toLong(),
                        uriString = file.toURI().toString(),
                        format = if (config.isHiRes) "FLAC (Hi-Res)" else "MP3",
                        isHiRes = config.isHiRes,
                        albumArtUriString = artUriString,
                        folderName = "Rock Player Vault",
                        bitrateKbps = if (config.isHiRes) 1536 else 320,
                        sampleRateHz = config.sampleRate,
                        isBuiltIn = true
                    )
                }
            }.awaitAll()
        }
    }

    private data class RockTrackConfig(
        val fileName: String,
        val title: String,
        val artist: String,
        val album: String,
        val baseBpm: Int,
        val rootFreq: Double,
        val isHiRes: Boolean,
        val format: String,
        val sampleRate: Int,
        val durationSeconds: Int,
        val drawableResId: Int
    )

    private fun generateRockWav(file: File, config: RockTrackConfig) {
        val sampleRate = config.sampleRate
        val channels = 2 // Stereo
        val totalSamples = sampleRate * config.durationSeconds
        val bytesPerSample = 2 // 16-bit
        val dataSize = totalSamples * channels * bytesPerSample

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        // RIFF Header
        header.put("RIFF".toByteArray())
        header.putInt(36 + dataSize)
        header.put("WAVE".toByteArray())
        header.put("fmt ".toByteArray())
        header.putInt(16) // SubChunk1Size for PCM
        header.putShort(1) // AudioFormat 1 = PCM
        header.putShort(channels.toShort())
        header.putInt(sampleRate)
        header.putInt(sampleRate * channels * bytesPerSample) // ByteRate
        header.putShort((channels * bytesPerSample).toShort()) // BlockAlign
        header.putShort(16) // BitsPerSample
        header.put("data".toByteArray())
        header.putInt(dataSize)

        val bufferSamples = 16384
        val pcmBuffer = ByteBuffer.allocate(bufferSamples * channels * bytesPerSample).order(ByteOrder.LITTLE_ENDIAN)
        val pcmArray = pcmBuffer.array()

        val invSampleRate = 1.0 / sampleRate
        val beatDuration = 60.0 / config.baseBpm
        val invBeatDuration = config.baseBpm / 60.0
        val twoPi = 2.0 * PI
        val fourPi = 4.0 * PI
        val beatsPerBar = 4
        val intervals = CHORD_INTERVALS

        BufferedOutputStream(FileOutputStream(file), 65536).use { out ->
            out.write(header.array())

            for (sampleIndex in 0 until totalSamples) {
                val t = sampleIndex * invSampleRate
                val currentBeat = t * invBeatDuration
                val currentBeatInt = currentBeat.toInt()
                val beatPhase = currentBeat - currentBeatInt
                val beatInBar = currentBeatInt % beatsPerBar

                // Chord progression change every 2 beats
                val chordStep = (currentBeatInt shr 1) % intervals.size
                val chordRoot = config.rootFreq * intervals[chordStep]

                // 1. Distorted Rock Guitar (synthesized with overtones and soft clipping)
                val omegaT = twoPi * chordRoot * t
                val g1 = sin(omegaT)
                val g2 = sin(omegaT * 1.5) * 0.7 // Fifth
                val g3 = sin(omegaT * 2.0) * 0.5 // Octave
                val rawGuitar = (g1 + g2 + g3) * 1.5
                val distortedGuitar = Math.tanh(rawGuitar * 2.2) * 0.45

                // 2. Heavy Rock Bass
                val bassFreq = chordRoot * 0.5
                val bass = (sin(twoPi * bassFreq * t) + 0.3 * sin(fourPi * bassFreq * t)) * 0.4

                // 3. Drum Section (Kick on 0 & 2, Snare on 1 & 3, Hi-Hat on every 8th note)
                val isKickBeat = (beatInBar == 0 || beatInBar == 2)
                val isSnareBeat = (beatInBar == 1 || beatInBar == 3)

                var kick = 0.0
                if (isKickBeat && beatPhase < 0.25) {
                    val kickEnv = 1.0 - (beatPhase * 4.0)
                    val kickFreq = 45.0 + 75.0 * kickEnv
                    kick = sin(twoPi * kickFreq * beatPhase * beatDuration) * kickEnv * 0.55
                }

                var snare = 0.0
                if (isSnareBeat && beatPhase < 0.22) {
                    val snareEnv = 1.0 - (beatPhase / 0.22)
                    val noise = ((sampleIndex * 1103515245 + 12345).ushr(16) % 1000) / 500.0 - 1.0
                    val tone = sin(twoPi * 180.0 * beatPhase * beatDuration) * 0.3
                    snare = (noise * 0.7 + tone) * snareEnv * 0.45
                }

                val eighthPhase = (currentBeat * 2.0) - (currentBeat * 2.0).toInt()
                var hihat = 0.0
                if (eighthPhase < 0.08) {
                    val hatEnv = 1.0 - (eighthPhase / 0.08)
                    val noise = ((sampleIndex * 314159265 + 13579).ushr(16) % 1000) / 500.0 - 1.0
                    hihat = noise * hatEnv * 0.15
                }

                val monoSample = (distortedGuitar + bass + kick + snare + hihat).coerceIn(-0.95, 0.95)
                val guitarPan = distortedGuitar * 0.1
                val left = (monoSample * 0.95 + guitarPan).coerceIn(-0.99, 0.99)
                val right = (monoSample * 0.95 - guitarPan).coerceIn(-0.99, 0.99)

                pcmBuffer.putShort((left * 32767.0).toInt().toShort())
                pcmBuffer.putShort((right * 32767.0).toInt().toShort())

                if (!pcmBuffer.hasRemaining()) {
                    out.write(pcmArray)
                    pcmBuffer.clear()
                }
            }

            if (pcmBuffer.position() > 0) {
                out.write(pcmArray, 0, pcmBuffer.position())
            }
            out.flush()
        }
    }
}
