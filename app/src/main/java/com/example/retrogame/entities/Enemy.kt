package com.example.retrogame.entities

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.*
import kotlin.random.Random

sealed class Enemy(var x: Float, var y: Float, var size: Float = 60f) {
    abstract fun update(deltaMs: Long, screenW: Float, screenH: Float, playerX: Float, playerY: Float)
    abstract fun draw(canvas: Canvas, paint: Paint)
    
    fun collidesWith(otherX: Float, otherY: Float, otherRadius: Float): Boolean {
        val dx = x - otherX
        val dy = y - otherY
        val distance = sqrt(dx * dx + dy * dy)
        return distance <= (size/2f + otherRadius)
    }
}

class BasicEnemy(x: Float, y: Float, private var dir: Float = 1f, private var speed: Float = 80f) : Enemy(x, y) {
    
    override fun update(deltaMs: Long, screenW: Float, screenH: Float, playerX: Float, playerY: Float) {
        val dtf = deltaMs / 16f
        x += dir * speed * dtf
        
        if (x < size/2f) { 
            x = size/2f
            dir = -dir 
        }
        if (x > screenW - size/2f) { 
            x = screenW - size/2f
            dir = -dir 
        }
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        paint.color = Color.RED
        canvas.drawRect(x - size/2f, y - size/2f, x + size/2f, y + size/2f, paint)
    }
}

class ChaserEnemy(x: Float, y: Float, private var speed: Float = 50f) : Enemy(x, y) {
    private var targetX = x
    private var targetY = y
    
    override fun update(deltaMs: Long, screenW: Float, screenH: Float, playerX: Float, playerY: Float) {
        val dtf = deltaMs / 16f
        
        // Perseguir al jugador lentamente
        val dx = playerX - x
        val dy = playerY - y
        val distance = sqrt(dx * dx + dy * dy)
        
        if (distance > 10f) {
            val moveX = (dx / distance) * speed * dtf
            val moveY = (dy / distance) * speed * dtf
            
            x += moveX
            y += moveY
        }
        
        // Mantener dentro de los límites
        x = x.coerceIn(size/2f, screenW - size/2f)
        y = y.coerceIn(size/2f, screenH - size/2f)
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        paint.color = Color.argb(255, 255, 100, 0) // Naranja
        canvas.drawCircle(x, y, size/2f, paint)
        
        // Dibujar "ojos" para indicar que persigue
        paint.color = Color.WHITE
        canvas.drawCircle(x - 8f, y - 8f, 4f, paint)
        canvas.drawCircle(x + 8f, y - 8f, 4f, paint)
    }
}

class ShooterEnemy(x: Float, y: Float, private var speed: Float = 40f) : Enemy(x, y) {
    private var shootTimer: Long = 0
    private val shootInterval: Long = 3000 // Dispara cada 3 segundos
    val bullets = mutableListOf<Bullet>()
    
    override fun update(deltaMs: Long, screenW: Float, screenH: Float, playerX: Float, playerY: Float) {
        val dtf = deltaMs / 16f
        
        // Movimiento errático
        x += sin(System.currentTimeMillis() / 1000.0).toFloat() * speed * dtf
        
        // Mantener dentro de los límites
        x = x.coerceIn(size/2f, screenW - size/2f)
        
        // Actualizar timer de disparo
        shootTimer += deltaMs
        if (shootTimer >= shootInterval) {
            shootTimer = 0
            // Disparar hacia el jugador
            val dx = playerX - x
            val dy = playerY - y
            val distance = sqrt(dx * dx + dy * dy)
            if (distance > 0) {
                bullets.add(Bullet(x, y, dx/distance * 200f, dy/distance * 200f))
            }
        }
        
        // Actualizar balas
        bullets.removeAll { bullet ->
            bullet.update(deltaMs)
            bullet.x < 0 || bullet.x > screenW || bullet.y < 0 || bullet.y > screenH
        }
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        paint.color = Color.MAGENTA
        canvas.drawRect(x - size/2f, y - size/2f, x + size/2f, y + size/2f, paint)
        
        // Dibujar "cañón"
        paint.color = Color.WHITE
        canvas.drawRect(x - 4f, y - size/2f - 10f, x + 4f, y - size/2f, paint)
        
        // Dibujar balas más grandes y visibles
        paint.color = Color.YELLOW
        for (bullet in bullets) {
            canvas.drawCircle(bullet.x, bullet.y, 12f, paint)
            // Agregar brillo para mayor visibilidad
            paint.color = Color.WHITE
            canvas.drawCircle(bullet.x, bullet.y, 6f, paint)
            paint.color = Color.YELLOW
        }
    }
}

class Bullet(var x: Float, var y: Float, private val vx: Float, private val vy: Float) {
    fun update(deltaMs: Long) {
        val dtf = deltaMs / 16f
        x += vx * dtf
        y += vy * dtf
    }
    
    fun collidesWith(otherX: Float, otherY: Float, otherRadius: Float): Boolean {
        val dx = x - otherX
        val dy = y - otherY
        val distance = sqrt(dx * dx + dy * dy)
        return distance <= (12f + otherRadius)
    }
}
