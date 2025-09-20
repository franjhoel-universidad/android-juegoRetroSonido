package com.example.retrogame.entities

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.*
import kotlin.random.Random

sealed class PowerUp(var x: Float, var y: Float, var radius: Float = 20f) {
    var collected: Boolean = false
    protected var animationTime: Float = 0f
    
    abstract fun update(deltaMs: Long)
    abstract fun draw(canvas: Canvas, paint: Paint)
    abstract fun applyEffect(player: Player)
    
    fun collidesWith(otherX: Float, otherY: Float, otherRadius: Float): Boolean {
        val dx = x - otherX
        val dy = y - otherY
        val distance = sqrt(dx * dx + dy * dy)
        return distance <= (radius + otherRadius)
    }
}

class HealthPowerUp(x: Float, y: Float) : PowerUp(x, y) {
    override fun update(deltaMs: Long) {
        animationTime += deltaMs / 1000f
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        val pulse = 1f + sin(animationTime * 4f) * 0.2f
        val currentRadius = radius * pulse
        
        // Cruz de salud
        paint.color = Color.GREEN
        canvas.drawRect(x - currentRadius/2f, y - currentRadius/4f, x + currentRadius/2f, y + currentRadius/4f, paint)
        canvas.drawRect(x - currentRadius/4f, y - currentRadius/2f, x + currentRadius/4f, y + currentRadius/2f, paint)
        
        // Brillo
        paint.color = Color.argb(100, 255, 255, 255)
        canvas.drawCircle(x, y, currentRadius, paint)
    }
    
    override fun applyEffect(player: Player) {
        player.heal()
    }
}

class ShieldPowerUp(x: Float, y: Float) : PowerUp(x, y) {
    override fun update(deltaMs: Long) {
        animationTime += deltaMs / 1000f
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        val rotation = animationTime * 2f
        val pulse = 1f + sin(animationTime * 3f) * 0.15f
        val currentRadius = radius * pulse
        
        // Escudo rotatorio
        paint.color = Color.CYAN
        paint.strokeWidth = 4f
        paint.style = Paint.Style.STROKE
        
        // Dibujar hexágono rotatorio
        val points = FloatArray(14)
        for (i in 0..5) {
            val angle = rotation + i * PI.toFloat() / 3f
            val px = x + cos(angle) * currentRadius
            val py = y + sin(angle) * currentRadius
            points[i * 2] = px
            points[i * 2 + 1] = py
        }
        points[12] = points[0] // Cerrar el polígono
        points[13] = points[1]
        
        for (i in 0 until 6) {
            val nextI = (i + 1) % 6
            canvas.drawLine(points[i * 2], points[i * 2 + 1], 
                          points[nextI * 2], points[nextI * 2 + 1], paint)
        }
        
        paint.style = Paint.Style.FILL
    }
    
    override fun applyEffect(player: Player) {
        player.activateShield(5000) // 5 segundos de escudo
    }
}

class SpeedPowerUp(x: Float, y: Float) : PowerUp(x, y) {
    override fun update(deltaMs: Long) {
        animationTime += deltaMs / 1000f
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        val pulse = 1f + sin(animationTime * 5f) * 0.3f
        val currentRadius = radius * pulse
        
        // Rayo de velocidad
        paint.color = Color.YELLOW
        
        // Dibujar rayo zigzag
        val zigzagPoints = floatArrayOf(
            x - currentRadius/2f, y + currentRadius/3f,
            x - currentRadius/4f, y - currentRadius/3f,
            x, y + currentRadius/6f,
            x + currentRadius/4f, y - currentRadius/2f,
            x + currentRadius/2f, y + currentRadius/4f
        )
        
        paint.strokeWidth = 6f
        paint.style = Paint.Style.STROKE
        for (i in 0 until zigzagPoints.size - 2 step 2) {
            canvas.drawLine(zigzagPoints[i], zigzagPoints[i + 1], 
                          zigzagPoints[i + 2], zigzagPoints[i + 3], paint)
        }
        
        paint.style = Paint.Style.FILL
    }
    
    override fun applyEffect(player: Player) {
        player.speed = minOf(player.speed + 2f, 12f) // Aumentar velocidad hasta máximo
    }
}

class ScorePowerUp(x: Float, y: Float) : PowerUp(x, y) {
    override fun update(deltaMs: Long) {
        animationTime += deltaMs / 1000f
    }
    
    override fun draw(canvas: Canvas, paint: Paint) {
        val pulse = 1f + sin(animationTime * 4f) * 0.25f
        val currentRadius = radius * pulse
        
        // Estrella de puntos
        paint.color = Color.argb(255, 255, 215, 0) // Dorado
        
        // Dibujar estrella de 5 puntas
        val starPoints = FloatArray(20)
        for (i in 0 until 10) {
            val angle = i * PI.toFloat() / 5f
            val r = if (i % 2 == 0) currentRadius else currentRadius * 0.5f
            starPoints[i * 2] = x + cos(angle) * r
            starPoints[i * 2 + 1] = y + sin(angle) * r
        }
        
        // Conectar puntos para formar estrella
        paint.style = Paint.Style.FILL
        val path = android.graphics.Path()
        path.moveTo(starPoints[0], starPoints[1])
        for (i in 1 until 10) {
            path.lineTo(starPoints[i * 2], starPoints[i * 2 + 1])
        }
        path.close()
        canvas.drawPath(path, paint)
        
        // Brillo interior
        paint.color = Color.WHITE
        canvas.drawCircle(x, y, currentRadius * 0.3f, paint)
    }
    
    override fun applyEffect(player: Player) {
        // Este power-up dará puntos extra, se maneja en GameView
    }
}
