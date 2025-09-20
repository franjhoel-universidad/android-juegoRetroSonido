package com.example.retrogame.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.*

class SoundManager {
    private val sampleRate = 44100
    private val tracks = HashMap<String, AudioTrack>()
    
    init {
        createGameSounds()
    }
    
    private fun createGameSounds() {
        // Sonidos básicos del juego original
        makeSine("collect", 880.0, 120)
        makeSine("hit", 220.0, 200)
        makeChirp("levelup", 500.0, 1200.0, 300)
        
        // Nuevos sonidos mejorados
        makeChirp("powerup", 440.0, 880.0, 250)
        makeSine("shield", 660.0, 150)
        makeChirp("enemy_hit", 150.0, 100.0, 180)
        makeComplexTone("game_over", doubleArrayOf(220.0, 165.0, 110.0), 800)
        makeComplexTone("victory", doubleArrayOf(523.0, 659.0, 784.0), 600)
        makeSine("shoot", 1200.0, 80)
        makeChirp("explosion", 200.0, 50.0, 300)
    }
    
    private fun makeSine(name: String, freq: Double, ms: Int) {
        val count = (sampleRate * (ms / 1000.0)).toInt()
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val angle = 2.0 * PI * i * freq / sampleRate
            val envelope = sin(PI * i / count) // Envelope para evitar clicks
            buffer[i] = (sin(angle) * Short.MAX_VALUE * 0.6 * envelope).toInt().toShort()
        }
        createAudioTrack(name, buffer)
    }
    
    private fun makeChirp(name: String, freqStart: Double, freqEnd: Double, ms: Int) {
        val count = (sampleRate * (ms / 1000.0)).toInt()
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / count
            val freq = freqStart * (1 - t) + freqEnd * t
            val angle = 2.0 * PI * i * freq / sampleRate
            val env = 0.5 * (1 - cos(PI * i / count))
            buffer[i] = (sin(angle) * Short.MAX_VALUE * 0.6 * env).toInt().toShort()
        }
        createAudioTrack(name, buffer)
    }
    
    private fun makeComplexTone(name: String, frequencies: DoubleArray, ms: Int) {
        val count = (sampleRate * (ms / 1000.0)).toInt()
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            var sample = 0.0
            for (freq in frequencies) {
                val angle = 2.0 * PI * i * freq / sampleRate
                sample += sin(angle) / frequencies.size
            }
            val envelope = sin(PI * i / count)
            buffer[i] = (sample * Short.MAX_VALUE * 0.6 * envelope).toInt().toShort()
        }
        createAudioTrack(name, buffer)
    }
    
    private fun createAudioTrack(name: String, buffer: ShortArray) {
        try {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(buffer.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            
            track.write(buffer, 0, buffer.size)
            tracks[name] = track
        } catch (e: Exception) {
            // Manejar error silenciosamente
        }
    }
    
    fun play(name: String) {
        try {
            val track = tracks[name] ?: return
            if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                track.stop()
            }
            track.setPlaybackHeadPosition(0)
            track.play()
        } catch (e: Exception) {
            // Manejar error silenciosamente
        }
    }
    
    fun release() {
        for (track in tracks.values) {
            try {
                track.release()
            } catch (e: Exception) {
                // Manejar error silenciosamente
            }
        }
        tracks.clear()
    }
}
