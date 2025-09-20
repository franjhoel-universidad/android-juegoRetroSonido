package com.example.retrogame.entities

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint

class Player(var x: Float, var y: Float) {
    var size: Float = 80f
    var speed: Float = 6f
    var health: Int = 3
    var maxHealth: Int = 3
    var invulnerableTime: Long = 0
    var shield: Boolean = false
    var shieldTime: Long = 0
    
    fun update(deltaMs: Long, screenW: Float, screenH: Float) {
        // Mantener dentro de los límites
        x = x.coerceIn(size/2f, screenW - size/2f)
        y = y.coerceIn(size/2f, screenH - size/2f)
        
        // Actualizar invulnerabilidad
        if (invulnerableTime > 0) {
            invulnerableTime -= deltaMs
        }
        
        // Actualizar escudo
        if (shieldTime > 0) {
            shieldTime -= deltaMs
            if (shieldTime <= 0) {
                shield = false
            }
        }
    }
    
    fun draw(canvas: Canvas, paint: Paint) {
        val alpha = if (invulnerableTime > 0 && (invulnerableTime / 100) % 2 == 0L) 128 else 255
        
        // Dibujar escudo si está activo
        if (shield) {
            paint.color = Color.argb(100, 0, 255, 255)
            canvas.drawCircle(x, y, size/2f + 15f, paint)
        }
        
        // Dibujar jugador
        paint.color = Color.argb(alpha, 0, 255, 255)
        canvas.drawRect(x - size/2f, y - size/2f, x + size/2f, y + size/2f, paint)
        
        // Dibujar barra de vida
        drawHealthBar(canvas, paint)
    }
    
    private fun drawHealthBar(canvas: Canvas, paint: Paint) {
        val barWidth = 60f
        val barHeight = 8f
        val barX = x - barWidth/2f
        val barY = y - size/2f - 20f
        
        // Fondo de la barra
        paint.color = Color.RED
        canvas.drawRect(barX, barY, barX + barWidth, barY + barHeight, paint)
        
        // Vida actual
        paint.color = Color.GREEN
        val healthPercent = health.toFloat() / maxHealth.toFloat()
        canvas.drawRect(barX, barY, barX + barWidth * healthPercent, barY + barHeight, paint)
    }
    
    fun takeDamage(): Boolean {
        if (invulnerableTime > 0 || shield) return false
        
        health--
        invulnerableTime = 1500 // 1.5 segundos de invulnerabilidad
        return true
    }
    
    fun heal() {
        health = minOf(health + 1, maxHealth)
    }
    
    fun activateShield(duration: Long = 5000) {
        shield = true
        shieldTime = duration
    }
}
