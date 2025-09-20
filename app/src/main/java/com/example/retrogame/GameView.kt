package com.example.retrogame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.*
import kotlin.random.Random

/**
 * GameView mejorado (versión corregida y completa):
 * - Corrige el error 'ConcurrentModificationException' sincronizando el acceso a la lista de partículas.
 * - Mantiene TODAS las mejoras visuales: fondo de estrellas con parallax y sistema de partículas.
 */
class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private val gameRunnable = GameRunnable(holder, this)
    private var gameThread: Thread? = null

    private val paint = Paint()

    // Entidades del juego
    private val player = Player(100f, 100f)
    private val items = mutableListOf<Item>()
    private val enemies = mutableListOf<Enemy>()

    // Entidades para efectos visuales
    private val stars = mutableListOf<Star>()
    private val particles = mutableListOf<Particle>()
    // CAMBIO: Objeto de bloqueo para sincronizar el acceso a la lista de partículas
    private val particlesLock = Any()

    // SFX sintetizados
    private val sound = SoundPlayer()

    private var score = 0
    private var level = 1

    // Joystick
    private var joystickCenterX = 200f
    private var joystickCenterY = 200f
    private var joystickRadius = 140f
    private var joystickInnerRadius = 60f
    private var joystickTouchX = joystickCenterX
    private var joystickTouchY = joystickCenterY
    private var isJoystickActive = false

    // Mensaje de nivel
    private var levelMessageTimerMs = 0L

    // Música de fondo
    private var bgPlayer: MediaPlayer? = null
    private var musicList: IntArray = intArrayOf(R.raw.music)
    private var currentMusicIndex = 0

    init {
        holder.addCallback(this)
        isFocusable = true
        sound.makeSine("collect", 880.0, 120)
        sound.makeSine("hit", 220.0, 200)
        sound.makeChirp("levelup", 500.0, 1200.0, 300)
        joystickTouchX = joystickCenterX
        joystickTouchY = joystickCenterY
        initializeStars(200)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        generateLevel(level)
        playMusicForLevel(level)
        gameRunnable.running = true
        gameThread = Thread(gameRunnable)
        gameThread?.start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        gameRunnable.running = false
        try { gameThread?.join() } catch (e: InterruptedException) { }
        releaseMusic()
        sound.release()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        joystickCenterX = (paddingLeft + 180).toFloat()
        joystickCenterY = (h - 180).toFloat()
        joystickTouchX = joystickCenterX
        joystickTouchY = joystickCenterY
        if (stars.any { it.x > w || it.y > h }) {
            initializeStars(200)
        }
    }

    fun pause() {
        gameRunnable.running = false
        try { gameThread?.join() } catch (e: Exception) { }
        bgPlayer?.pause()
    }

    fun resume() {
        if (gameRunnable.running) return
        gameRunnable.running = true
        gameThread = Thread(gameRunnable)
        gameThread?.start()
        bgPlayer?.start()
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val dx = event.x - joystickCenterX
        val dy = event.y - joystickCenterY
        val dist = sqrt(dx * dx + dy * dy)
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                if (dist <= joystickRadius * 1.4f) {
                    isJoystickActive = true
                    val ratio = min(1f, dist / joystickRadius)
                    joystickTouchX = joystickCenterX + dx * ratio
                    joystickTouchY = joystickCenterY + dy * ratio
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isJoystickActive = false
                joystickTouchX = joystickCenterX
                joystickTouchY = joystickCenterY
            }
        }
        return true
    }

    fun update(deltaMs: Long) {
        val dtFactor = deltaMs / 16f
        val w = width.toFloat()
        val h = height.toFloat()
        val playerOldX = player.x
        val playerOldY = player.y

        if (isJoystickActive) {
            val dx = joystickTouchX - joystickCenterX
            val dy = joystickTouchY - joystickCenterY
            val dist = sqrt(dx * dx + dy * dy)
            if (dist > 1f) {
                val nx = dx / dist
                val ny = dy / dist
                player.x += nx * player.speed * dtFactor
                player.y += ny * player.speed * dtFactor
            }
        }
        player.x = player.x.coerceIn(0f, w)
        player.y = player.y.coerceIn(0f, h)

        val playerDeltaX = player.x - playerOldX
        val playerDeltaY = player.y - playerOldY
        for (star in stars) {
            star.update(playerDeltaX, playerDeltaY, w, h)
        }

        // CAMBIO: Actualizar y limpiar partículas de forma segura usando un iterador y el bloqueo
        synchronized(particlesLock) {
            val iterator = particles.iterator()
            while (iterator.hasNext()) {
                val p = iterator.next()
                p.update(dtFactor)
                if (p.life <= 0f) {
                    iterator.remove() // El iterador permite eliminar de forma segura
                }
            }
        }

        for (e in enemies) e.update(deltaMs, w)

        for (it in items) {
            if (!it.collected && collides(player.x, player.y, player.size / 2f, it.x, it.y, it.radius)) {
                it.collected = true
                score += 10
                sound.play("collect")
                spawnParticles(it.x, it.y, 20, Color.YELLOW)
            }
        }

        if (items.all { it.collected }) {
            level++
            sound.play("levelup")
            generateLevel(level)
            levelMessageTimerMs = 1800
            playMusicForLevel(level)
        }

        for (e in enemies) {
            if (collides(player.x, player.y, player.size / 2f, e.x, e.y, e.size / 2f)) {
                score = max(0, score - 20)
                sound.play("hit")
                player.x = w / 2f
                player.y = h / 2f
                spawnParticles(player.x, player.y, 30, Color.RED)
                break
            }
        }
        if (levelMessageTimerMs > 0) levelMessageTimerMs = max(0L, levelMessageTimerMs - deltaMs)
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        canvas.drawColor(Color.BLACK)
        drawStars(canvas)
        paint.style = Paint.Style.FILL
        for (it in items) {
            if (!it.collected) {
                paint.color = Color.YELLOW
                canvas.drawCircle(it.x, it.y, it.radius, paint)
            }
        }
        for (e in enemies) {
            paint.color = Color.RED
            canvas.drawRect(e.x - e.size / 2f, e.y - e.size / 2f, e.x + e.size / 2f, e.y + e.size / 2f, paint)
        }
        paint.color = Color.CYAN
        canvas.drawRect(player.x - player.size / 2f, player.y - player.size / 2f, player.x + player.size / 2f, player.y + player.size / 2f, paint)
        drawParticles(canvas)
        paint.color = Color.WHITE
        paint.textSize = 44f
        paint.isAntiAlias = false
        paint.textAlign = Paint.Align.LEFT
        canvas.drawText("Score: $score", 24f, 48f, paint)
        canvas.drawText("Level: $level", width - 200f, 48f, paint)
        canvas.drawText("Usa el joystick para mover", 24f, height - 24f, paint)
        drawJoystick(canvas)
        if (levelMessageTimerMs > 0) {
            paint.color = Color.WHITE
            paint.textSize = 96f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("LEVEL $level", width / 2f, height / 2f, paint)
            paint.textAlign = Paint.Align.LEFT
        }
    }

    private fun generateLevel(levelNum: Int) {
        items.clear()
        enemies.clear()
        if (width <= 0 || height <= 0) return
        val numItems = 3 + levelNum
        val numEnemies = min(1 + levelNum / 2, 6)
        val spawnMarginX = 50
        val spawnMarginTop = 50
        val spawnMarginBottom = 200
        val spawnXStart = spawnMarginX
        val spawnXEnd = width - spawnMarginX
        val spawnYStart = spawnMarginTop
        val spawnYEnd = height - spawnMarginBottom
        if (spawnXEnd <= spawnXStart || spawnYEnd <= spawnYStart) {
            player.x = (width / 2).toFloat()
            player.y = (height / 2).toFloat()
            return
        }
        for (i in 0 until numItems) {
            items.add(Item(Random.nextInt(spawnXStart, spawnXEnd).toFloat(), Random.nextInt(spawnYStart, spawnYEnd).toFloat()))
        }
        for (i in 0 until numEnemies) {
            enemies.add(Enemy(Random.nextInt(spawnXStart, spawnXEnd).toFloat(), Random.nextInt(spawnYStart, spawnYEnd).toFloat(), if (Random.nextBoolean()) 1f else -1f, 140f + levelNum * 12f))
        }
        player.x = (width / 2).toFloat()
        player.y = (height / 2).toFloat()
    }

    private fun drawJoystick(canvas: Canvas) {
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(160, 40, 40, 40)
        canvas.drawCircle(joystickCenterX, joystickCenterY, joystickRadius, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.color = Color.argb(200, 150, 150, 150)
        canvas.drawCircle(joystickCenterX, joystickCenterY, joystickRadius, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(220, 200, 200, 200)
        canvas.drawCircle(joystickTouchX, joystickTouchY, joystickInnerRadius, paint)
    }

    private fun collides(ax: Float, ay: Float, ar: Float, bx: Float, by: Float, br: Float): Boolean {
        val dx = ax - bx
        val dy = ay - by
        return (dx * dx + dy * dy) <= (ar + br) * (ar + br)
    }

    private fun initializeStars(count: Int) {
        stars.clear()
        if (width <= 0 || height <= 0) return
        for (i in 0 until count) {
            stars.add(Star(Random.nextFloat() * width, Random.nextFloat() * height, Random.nextFloat() * 0.8f + 0.2f))
        }
    }

    private fun drawStars(canvas: Canvas) {
        paint.style = Paint.Style.FILL
        for (star in stars) {
            val alpha = (star.depth * 255).toInt()
            paint.color = Color.argb(alpha, 255, 255, 255)
            canvas.drawCircle(star.x, star.y, star.depth * 2.5f, paint)
        }
    }

    // CAMBIO: Añadido el bloqueo synchronized al añadir partículas
    private fun spawnParticles(x: Float, y: Float, count: Int, color: Int) {
        synchronized(particlesLock) {
            for (i in 0 until count) {
                val angle = Random.nextFloat() * 2 * PI.toFloat()
                val speed = Random.nextFloat() * 8f + 2f
                particles.add(Particle(x, y, cos(angle) * speed, sin(angle) * speed, Random.nextFloat() * 0.8f + 0.2f, color))
            }
        }
    }

    // CAMBIO: Añadido el bloqueo synchronized al dibujar las partículas
    private fun drawParticles(canvas: Canvas) {
        synchronized(particlesLock) {
            paint.style = Paint.Style.FILL
            for (p in particles) {
                val alpha = (255 * (p.life / p.initialLife)).toInt().coerceIn(0, 255)
                val red = Color.red(p.color)
                val green = Color.green(p.color)
                val blue = Color.blue(p.color)
                paint.color = Color.argb(alpha, red, green, blue)
                canvas.drawCircle(p.x, p.y, 3f, paint)
            }
        }
    }

    data class Player(var x: Float, var y: Float, var size: Float = 80f, var speed: Float = 6f)
    data class Item(var x: Float, var y: Float, var radius: Float = 24f, var collected: Boolean = false)
    data class Enemy(var x: Float, var y: Float, var dir: Float = 1f, var speed: Float = 140f, var size: Float = 60f) {
        fun update(deltaMs: Long, screenW: Float) {
            val dtf = deltaMs / 16f
            x += dir * speed * dtf
            if (x < 20f) { x = 20f; dir = -dir }
            if (x > screenW - 20f) { x = screenW - 20f; dir = -dir }
        }
    }

    data class Star(var x: Float, var y: Float, val depth: Float) {
        fun update(playerDx: Float, playerDy: Float, screenW: Float, screenH: Float) {
            x -= playerDx * depth
            y -= playerDy * depth
            if (x < 0) x += screenW
            if (x > screenW) x -= screenW
            if (y < 0) y += screenH
            if (y > screenH) y -= screenH
        }
    }

    data class Particle(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Int, val initialLife: Float = life) {
        fun update(dtFactor: Float) {
            x += vx * dtFactor
            y += vy * dtFactor
            vy += 0.1f * dtFactor
            vx *= 0.98f
            life -= 0.016f
        }
    }

    private class GameRunnable(private val holder: SurfaceHolder, private val view: GameView) : Runnable {
        var running = false
        override fun run() {
            var last = System.currentTimeMillis()
            while (running) {
                val now = System.currentTimeMillis()
                val delta = now - last
                last = now
                view.update(delta)
                var canvas: Canvas? = null
                try {
                    canvas = holder.lockCanvas()
                    if (canvas != null) {
                        synchronized(holder) { view.draw(canvas) }
                    }
                } finally {
                    if (canvas != null) holder.unlockCanvasAndPost(canvas)
                }
                try { Thread.sleep(16) } catch (e: InterruptedException) { }
            }
        }
    }

    private fun playMusicForLevel(levelNum: Int) {
        if (musicList.isEmpty()) return
        currentMusicIndex = (levelNum - 1) % musicList.size
        try {
            releaseMusic()
            val resId = musicList[currentMusicIndex]
            bgPlayer = MediaPlayer.create(context, resId)
            bgPlayer?.isLooping = (musicList.size == 1)
            bgPlayer?.setOnCompletionListener {
                if (musicList.size > 1) {
                    currentMusicIndex = (currentMusicIndex + 1) % musicList.size
                    val nextId = musicList[currentMusicIndex]
                    releaseMusic()
                    bgPlayer = MediaPlayer.create(context, nextId)
                    bgPlayer?.start()
                }
            }
            bgPlayer?.start()
        } catch (e: Exception) {
            bgPlayer = null
        }
    }

    private fun releaseMusic() {
        bgPlayer?.stop()
        bgPlayer?.release()
        bgPlayer = null
    }

    private class SoundPlayer {
        private val sampleRate = 44100
        private val tracks = HashMap<String, AudioTrack>()
        fun makeSine(name: String, freq: Double, ms: Int) {
            val count = (sampleRate * (ms / 1000.0)).toInt()
            val buffer = ShortArray(count)
            for (i in 0 until count) {
                val angle = 2.0 * Math.PI * i * freq / sampleRate
                buffer[i] = (sin(angle) * Short.MAX_VALUE * 0.6).toInt().toShort()
            }
            val track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(buffer.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            track.write(buffer, 0, buffer.size)
            tracks[name] = track
        }
        fun makeChirp(name: String, freqStart: Double, freqEnd: Double, ms: Int) {
            val count = (sampleRate * (ms / 1000.0)).toInt()
            val buffer = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / count
                val freq = freqStart * (1 - t) + freqEnd * t
                val angle = 2.0 * PI * i * freq / sampleRate
                val env = 0.5 * (1 - cos(PI * i / count))
                buffer[i] = (sin(angle) * Short.MAX_VALUE * 0.6 * env).toInt().toShort()
            }
            val track = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(sampleRate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(buffer.size * 2).setTransferMode(AudioTrack.MODE_STATIC).build()
            track.write(buffer, 0, buffer.size)
            tracks[name] = track
        }
        fun play(name: String) {
            val t = tracks[name] ?: return
            if (t.playState == AudioTrack.PLAYSTATE_PLAYING) t.stop()
            t.setPlaybackHeadPosition(0)
            t.play()
        }
        fun release() {
            for (t in tracks.values) t.release()
            tracks.clear()
        }
    }
}