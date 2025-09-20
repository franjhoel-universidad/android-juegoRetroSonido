package com.example.retrogame

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.retrogame.audio.SoundManager
import com.example.retrogame.effects.ParticleSystem
import com.example.retrogame.effects.ParticleType
import com.example.retrogame.entities.*
import kotlin.math.*
import kotlin.random.Random

class ImprovedGameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {

    private val gameRunnable = GameRunnable(holder, this)
    private var gameThread: Thread? = null
    private val paint = Paint()

    // Entidades del juego
    private val player = Player(100f, 100f)
    private val items = mutableListOf<Item>()
    private val enemies = mutableListOf<Enemy>()
    private val powerUps = mutableListOf<PowerUp>()
    private val playerBullets = mutableListOf<PlayerBullet>()

    // Efectos visuales mejorados
    private val stars = mutableListOf<Star>()
    private val particleSystem = ParticleSystem()

    // Audio mejorado
    private val soundManager = SoundManager()

    // Música de fondo
    private var bgPlayer: android.media.MediaPlayer? = null

    // Estado del juego
    private var gameState = GameState.PLAYING
    private var levelMessageTimerMs = 0L
    private var gameOverTimer = 0L

    // Joystick mejorado
    private var joystickCenterX = 200f
    private var joystickCenterY = 200f
    private var joystickRadius = 140f
    private var joystickInnerRadius = 60f
    private var joystickTouchX = joystickCenterX
    private var joystickTouchY = joystickCenterY
    private var isJoystickActive = false

    // Botones de UI
    private var pauseButtonX = 0f
    private var pauseButtonY = 0f
    private var pauseButtonSize = 80f
    
    // Botón de ataque
    private var attackButtonX = 0f
    private var attackButtonY = 0f
    private var attackButtonSize = 150f
    private var attackButtonPressed = false
    private var attackRange = 120f

    init {
        holder.addCallback(this)
        isFocusable = true
        joystickTouchX = joystickCenterX
        joystickTouchY = joystickCenterY
        initializeStars(200)
        GameData.resetGame()
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        generateLevel(GameData.currentLevel)
        playBackgroundMusic()
        gameRunnable.running = true
        gameThread = Thread(gameRunnable)
        gameThread?.start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        gameRunnable.running = false
        try { gameThread?.join() } catch (e: InterruptedException) { }
        releaseMusic()
        soundManager.release()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        joystickCenterX = (paddingLeft + 180).toFloat()
        joystickCenterY = (h - 180).toFloat()
        joystickTouchX = joystickCenterX
        joystickTouchY = joystickCenterY
        
        pauseButtonX = w - pauseButtonSize - 20f
        pauseButtonY = 20f
        
        attackButtonX = w - attackButtonSize - 20f
        attackButtonY = h - attackButtonSize - 20f
        
        if (stars.any { it.x > w || it.y > h }) {
            initializeStars(200)
        }
    }

    fun pause() {
        if (gameState == GameState.PLAYING) {
            gameState = GameState.PAUSED
        }
    }

    fun resume() {
        if (gameState == GameState.PAUSED) {
            gameState = GameState.PLAYING
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (gameState) {
            GameState.PLAYING -> handleGameTouchEvent(event)
            GameState.PAUSED -> handlePausedTouchEvent(event)
            GameState.GAME_OVER -> handleGameOverTouchEvent(event)
            else -> return false
        }
        return true
    }

    private fun handleGameTouchEvent(event: MotionEvent) {
        // Verificar botón de pausa
        if (event.action == MotionEvent.ACTION_DOWN) {
            if (event.x >= pauseButtonX && event.x <= pauseButtonX + pauseButtonSize &&
                event.y >= pauseButtonY && event.y <= pauseButtonY + pauseButtonSize) {
                gameState = GameState.PAUSED
                return
            }
            
            // Verificar botón de ataque
            if (event.x >= attackButtonX && event.x <= attackButtonX + attackButtonSize &&
                event.y >= attackButtonY && event.y <= attackButtonY + attackButtonSize) {
                attackButtonPressed = true
                performMeleeAttack()
                return
            }
        }
        
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            attackButtonPressed = false
        }

        // Manejar joystick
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
    }

    private fun handlePausedTouchEvent(event: MotionEvent) {
        if (event.action == MotionEvent.ACTION_DOWN) {
            gameState = GameState.PLAYING
        }
    }

    private fun handleGameOverTouchEvent(event: MotionEvent) {
        if (event.action == MotionEvent.ACTION_DOWN && gameOverTimer > 2000) {
            // Reiniciar juego o volver al menú
            GameData.resetGame()
            generateLevel(1)
            player.health = player.maxHealth
            gameState = GameState.PLAYING
            gameOverTimer = 0
        }
    }

    fun update(deltaMs: Long) {
        when (gameState) {
            GameState.PLAYING -> updateGame(deltaMs)
            GameState.PAUSED -> { /* No actualizar nada */ }
            GameState.GAME_OVER -> {
                gameOverTimer += deltaMs
                particleSystem.update(deltaMs)
            }
            else -> {}
        }
    }

    private fun updateGame(deltaMs: Long) {
        val dtFactor = deltaMs / 16f
        val w = width.toFloat()
        val h = height.toFloat()
        val playerOldX = player.x
        val playerOldY = player.y

        // Actualizar jugador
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
        
        player.update(deltaMs, w, h)

        // Actualizar efectos visuales
        val playerDeltaX = player.x - playerOldX
        val playerDeltaY = player.y - playerOldY
        for (star in stars) {
            star.update(playerDeltaX, playerDeltaY, w, h)
        }
        
        particleSystem.update(deltaMs)

        // Actualizar enemigos
        for (enemy in enemies) {
            enemy.update(deltaMs, w, h, player.x, player.y)
            
            // Verificar colisiones con balas de enemigos
            if (enemy is ShooterEnemy) {
                enemy.bullets.removeAll { bullet ->
                    if (bullet.collidesWith(player.x, player.y, player.size/2f)) {
                        if (player.takeDamage()) {
                            if (GameData.soundEnabled) soundManager.play("hit")
                            particleSystem.spawnParticles(player.x, player.y, 20, Color.RED, ParticleType.EXPLOSION)
                        }
                        true
                    } else false
                }
            }
        }

        // Colisiones jugador-ítems
        for (item in items) {
            if (!item.collected && collides(player.x, player.y, player.size/2f, item.x, item.y, item.radius)) {
                item.collected = true
                GameData.currentScore += 10
                if (GameData.soundEnabled) soundManager.play("collect")
                particleSystem.spawnParticles(item.x, item.y, 15, Color.YELLOW, ParticleType.COLLECT)
            }
        }

        // Colisiones jugador-power-ups
        for (powerUp in powerUps) {
            if (!powerUp.collected && powerUp.collidesWith(player.x, player.y, player.size/2f)) {
                powerUp.collected = true
                powerUp.applyEffect(player)
                
                when (powerUp) {
                    is ScorePowerUp -> GameData.currentScore += 50
                    else -> {}
                }
                
                if (GameData.soundEnabled) soundManager.play("powerup")
                particleSystem.spawnParticles(powerUp.x, powerUp.y, 25, Color.CYAN, ParticleType.SPARKLE)
            }
        }

        // Actualizar power-ups
        for (powerUp in powerUps) {
            powerUp.update(deltaMs)
        }

        // Verificar si se completó el nivel
        if (items.all { it.collected }) {
            GameData.currentLevel++
            if (GameData.soundEnabled) soundManager.play("levelup")
            generateLevel(GameData.currentLevel)
            levelMessageTimerMs = 1800
        }

        // Colisiones jugador-enemigos
        for (enemy in enemies) {
            if (enemy.collidesWith(player.x, player.y, player.size/2f)) {
                if (player.takeDamage()) {
                    if (GameData.soundEnabled) soundManager.play("hit")
                    particleSystem.spawnParticles(player.x, player.y, 30, Color.RED, ParticleType.EXPLOSION)
                }
                break
            }
        }

        // Verificar game over
        if (player.health <= 0) {
            gameState = GameState.GAME_OVER
            GameData.updateHighScore()
            if (GameData.soundEnabled) soundManager.play("game_over")
            particleSystem.spawnParticles(player.x, player.y, 50, Color.RED, ParticleType.EXPLOSION)
        }

        if (levelMessageTimerMs > 0) levelMessageTimerMs = max(0L, levelMessageTimerMs - deltaMs)
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        canvas.drawColor(Color.BLACK)
        
        when (gameState) {
            GameState.PLAYING -> drawGame(canvas)
            GameState.PAUSED -> drawPaused(canvas)
            GameState.GAME_OVER -> drawGameOver(canvas)
            else -> {}
        }
    }

    private fun drawGame(canvas: Canvas) {
        drawStars(canvas)
        
        paint.style = Paint.Style.FILL
        
        // Dibujar ítems
        for (item in items) {
            if (!item.collected) {
                paint.color = Color.YELLOW
                canvas.drawCircle(item.x, item.y, item.radius, paint)
            }
        }
        
        // Dibujar power-ups
        for (powerUp in powerUps) {
            if (!powerUp.collected) {
                powerUp.draw(canvas, paint)
            }
        }
        
        // Dibujar enemigos
        for (enemy in enemies) {
            enemy.draw(canvas, paint)
        }
        
        // Dibujar jugador
        player.draw(canvas, paint)
        
        // Dibujar rango de ataque si está atacando
        if (attackButtonPressed) {
            paint.color = Color.argb(80, 255, 255, 0)
            canvas.drawCircle(player.x, player.y, attackRange, paint)
        }
        
        // Dibujar efectos
        particleSystem.draw(canvas, paint)
        
        // UI del juego
        drawGameUI(canvas)
        drawJoystick(canvas)
        
        if (levelMessageTimerMs > 0) {
            drawLevelMessage(canvas)
        }
    }

    private fun drawPaused(canvas: Canvas) {
        drawGame(canvas) // Dibujar el juego de fondo
        
        // Overlay de pausa
        paint.color = Color.argb(150, 0, 0, 0)
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        
        paint.color = Color.WHITE
        paint.textSize = 72f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("PAUSADO", width/2f, height/2f - 50f, paint)
        
        paint.textSize = 32f
        canvas.drawText("Toca para continuar", width/2f, height/2f + 50f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawGameOver(canvas: Canvas) {
        canvas.drawColor(Color.BLACK)
        drawStars(canvas)
        particleSystem.draw(canvas, paint)
        
        paint.color = Color.RED
        paint.textSize = 64f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("GAME OVER", width/2f, height/2f - 100f, paint)
        
        paint.color = Color.WHITE
        paint.textSize = 32f
        canvas.drawText("Puntuación Final: ${GameData.currentScore}", width/2f, height/2f - 20f, paint)
        canvas.drawText("Mejor Puntuación: ${GameData.highScore}", width/2f, height/2f + 20f, paint)
        
        if (gameOverTimer > 2000) {
            paint.textSize = 24f
            canvas.drawText("Toca para reiniciar", width/2f, height/2f + 100f, paint)
        }
        
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawGameUI(canvas: Canvas) {
        paint.color = Color.WHITE
        paint.textSize = 36f
        paint.isAntiAlias = true
        paint.textAlign = Paint.Align.LEFT
        
        canvas.drawText("Puntuación: ${GameData.currentScore}", 24f, 48f, paint)
        canvas.drawText("Nivel: ${GameData.currentLevel}", width - 200f, 48f, paint)
        
        // Contador de ítems restantes
        val itemsLeft = items.count { !it.collected }
        canvas.drawText("Ítems: $itemsLeft", 24f, 96f, paint)
        
        // Botón de pausa
        paint.color = Color.argb(100, 255, 255, 255)
        canvas.drawRect(pauseButtonX, pauseButtonY, pauseButtonX + pauseButtonSize, pauseButtonY + pauseButtonSize, paint)
        paint.color = Color.WHITE
        paint.textSize = 24f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("||", pauseButtonX + pauseButtonSize/2f, pauseButtonY + pauseButtonSize/2f + 8f, paint)
        
        // Botón de ataque
        paint.color = if (attackButtonPressed) Color.argb(150, 255, 0, 0) else Color.argb(100, 255, 0, 0)
        canvas.drawCircle(attackButtonX + attackButtonSize/2f, attackButtonY + attackButtonSize/2f, attackButtonSize/2f, paint)
        paint.color = Color.WHITE
        paint.textSize = 32f
        canvas.drawText("⚡", attackButtonX + attackButtonSize/2f, attackButtonY + attackButtonSize/2f + 12f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun drawLevelMessage(canvas: Canvas) {
        paint.color = Color.WHITE
        paint.textSize = 96f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("NIVEL ${GameData.currentLevel}", width/2f, height/2f, paint)
        paint.textAlign = Paint.Align.LEFT
    }

    private fun generateLevel(levelNum: Int) {
        items.clear()
        enemies.clear()
        powerUps.clear()
        playerBullets.clear()
        
        if (width <= 0 || height <= 0) return
        
        val numItems = 3 + levelNum
        val numEnemies = min(1 + levelNum / 2, 8)
        val numPowerUps = max(1, levelNum / 3)
        
        val spawnMarginX = 50
        val spawnMarginTop = 100
        val spawnMarginBottom = 250
        val spawnXStart = spawnMarginX
        val spawnXEnd = width - spawnMarginX
        val spawnYStart = spawnMarginTop
        val spawnYEnd = height - spawnMarginBottom
        
        if (spawnXEnd <= spawnXStart || spawnYEnd <= spawnYStart) {
            player.x = (width / 2).toFloat()
            player.y = (height / 2).toFloat()
            return
        }
        
        // Generar ítems
        for (i in 0 until numItems) {
            items.add(Item(
                Random.nextInt(spawnXStart, spawnXEnd).toFloat(),
                Random.nextInt(spawnYStart, spawnYEnd).toFloat()
            ))
        }
        
        // Generar enemigos variados lejos del jugador
        for (i in 0 until numEnemies) {
            var x: Float
            var y: Float
            var attempts = 0
            
            // Intentar spawn lejos del jugador (mínimo 200 píxeles de distancia)
            do {
                x = Random.nextInt(spawnXStart, spawnXEnd).toFloat()
                y = Random.nextInt(spawnYStart, spawnYEnd).toFloat()
                val distanceToPlayer = sqrt((x - player.x) * (x - player.x) + (y - player.y) * (y - player.y))
                attempts++
            } while (distanceToPlayer < 200f && attempts < 10)
            
            val enemy = when (Random.nextInt(3)) {
                0 -> BasicEnemy(x, y, if (Random.nextBoolean()) 1f else -1f, 80f + levelNum * 8f)
                1 -> ChaserEnemy(x, y, 50f + levelNum * 5f)
                else -> ShooterEnemy(x, y, 40f + levelNum * 3f)
            }
            enemies.add(enemy)
        }
        
        // Generar power-ups
        for (i in 0 until numPowerUps) {
            val x = Random.nextInt(spawnXStart, spawnXEnd).toFloat()
            val y = Random.nextInt(spawnYStart, spawnYEnd).toFloat()
            
            val powerUp = when (Random.nextInt(4)) {
                0 -> HealthPowerUp(x, y)
                1 -> ShieldPowerUp(x, y)
                2 -> SpeedPowerUp(x, y)
                else -> ScorePowerUp(x, y)
            }
            powerUps.add(powerUp)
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
            stars.add(Star(
                Random.nextFloat() * width,
                Random.nextFloat() * height,
                Random.nextFloat() * 0.8f + 0.2f
            ))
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

    private fun performMeleeAttack() {
        if (GameData.soundEnabled) soundManager.play("shoot")
        
        // Empujar enemigos en rango de ataque
        val enemiesToRemove = mutableListOf<Enemy>()
        for (enemy in enemies) {
            val distance = sqrt((enemy.x - player.x) * (enemy.x - player.x) + (enemy.y - player.y) * (enemy.y - player.y))
            if (distance <= attackRange) {
                // Empujar enemigo lejos del jugador
                val pushDirection = atan2(enemy.y - player.y, enemy.x - player.x)
                enemy.x += cos(pushDirection) * 80f
                enemy.y += sin(pushDirection) * 80f
                
                // Eliminar enemigo si está muy cerca
                if (distance <= attackRange * 0.6f) {
                    enemiesToRemove.add(enemy)
                    GameData.currentScore += 25
                    if (GameData.soundEnabled) soundManager.play("enemy_hit")
                    particleSystem.spawnParticles(enemy.x, enemy.y, 20, Color.RED, ParticleType.EXPLOSION)
                }
            }
        }
        enemies.removeAll(enemiesToRemove)
        
        // Efecto visual del ataque
        particleSystem.spawnParticles(player.x, player.y, 15, Color.YELLOW, ParticleType.SPARKLE)
    }
    
    private fun playBackgroundMusic() {
        try {
            releaseMusic()
            bgPlayer = android.media.MediaPlayer.create(context, R.raw.music)
            bgPlayer?.isLooping = true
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

    // Clases de datos simples
    data class Item(var x: Float, var y: Float, var radius: Float = 24f, var collected: Boolean = false)
    
    data class PlayerBullet(var x: Float, var y: Float, var vx: Float, var vy: Float) {
        fun update(deltaMs: Long) {
            val dtf = deltaMs / 16f
            x += vx * dtf
            y += vy * dtf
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

    private class GameRunnable(private val holder: SurfaceHolder, private val view: ImprovedGameView) : Runnable {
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
                        synchronized(holder) { 
                            view.draw(canvas) 
                        }
                    }
                } finally {
                    if (canvas != null) holder.unlockCanvasAndPost(canvas)
                }
                
                try { Thread.sleep(16) } catch (e: InterruptedException) { }
            }
        }
    }
}
