package com.example.retrogame.effects

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.*
import kotlin.random.Random

class ParticleSystem {
    private val particles = mutableListOf<Particle>()
    private val particlesLock = Any()
    
    fun update(deltaMs: Long) {
        synchronized(particlesLock) {
            val iterator = particles.iterator()
            while (iterator.hasNext()) {
                val particle = iterator.next()
                particle.update(deltaMs / 16f)
                if (particle.life <= 0f) {
                    iterator.remove()
                }
            }
        }
    }
    
    fun draw(canvas: Canvas, paint: Paint) {
        synchronized(particlesLock) {
            paint.style = Paint.Style.FILL
            for (particle in particles) {
                val alpha = (255 * (particle.life / particle.initialLife)).toInt().coerceIn(0, 255)
                val red = Color.red(particle.color)
                val green = Color.green(particle.color)
                val blue = Color.blue(particle.color)
                paint.color = Color.argb(alpha, red, green, blue)
                canvas.drawCircle(particle.x, particle.y, particle.size, paint)
            }
        }
    }
    
    fun spawnParticles(x: Float, y: Float, count: Int, color: Int, type: ParticleType = ParticleType.EXPLOSION) {
        synchronized(particlesLock) {
            when (type) {
                ParticleType.EXPLOSION -> spawnExplosion(x, y, count, color)
                ParticleType.SPARKLE -> spawnSparkle(x, y, count, color)
                ParticleType.TRAIL -> spawnTrail(x, y, count, color)
                ParticleType.COLLECT -> spawnCollect(x, y, count, color)
            }
        }
    }
    
    private fun spawnExplosion(x: Float, y: Float, count: Int, color: Int) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2 * PI.toFloat()
            val speed = Random.nextFloat() * 8f + 2f
            val size = Random.nextFloat() * 4f + 2f
            val life = Random.nextFloat() * 0.8f + 0.4f
            particles.add(Particle(
                x, y, 
                cos(angle) * speed, sin(angle) * speed,
                life, color, size
            ))
        }
    }
    
    private fun spawnSparkle(x: Float, y: Float, count: Int, color: Int) {
        for (i in 0 until count) {
            val angle = Random.nextFloat() * 2 * PI.toFloat()
            val speed = Random.nextFloat() * 3f + 1f
            val size = Random.nextFloat() * 2f + 1f
            val life = Random.nextFloat() * 1.2f + 0.8f
            particles.add(Particle(
                x + Random.nextFloat() * 20f - 10f, 
                y + Random.nextFloat() * 20f - 10f,
                cos(angle) * speed, sin(angle) * speed,
                life, color, size, ParticleType.SPARKLE
            ))
        }
    }
    
    private fun spawnTrail(x: Float, y: Float, count: Int, color: Int) {
        for (i in 0 until count) {
            val offsetX = Random.nextFloat() * 10f - 5f
            val offsetY = Random.nextFloat() * 10f - 5f
            particles.add(Particle(
                x + offsetX, y + offsetY,
                Random.nextFloat() * 2f - 1f, Random.nextFloat() * 2f - 1f,
                0.5f, color, 2f, ParticleType.TRAIL
            ))
        }
    }
    
    private fun spawnCollect(x: Float, y: Float, count: Int, color: Int) {
        for (i in 0 until count) {
            val angle = i * 2 * PI.toFloat() / count
            val speed = 4f
            particles.add(Particle(
                x, y,
                cos(angle) * speed, sin(angle) * speed - 2f, // Hacia arriba
                1.0f, color, 3f, ParticleType.COLLECT
            ))
        }
    }
    
    fun clear() {
        synchronized(particlesLock) {
            particles.clear()
        }
    }
}

enum class ParticleType {
    EXPLOSION, SPARKLE, TRAIL, COLLECT
}

data class Particle(
    var x: Float, 
    var y: Float, 
    var vx: Float, 
    var vy: Float, 
    var life: Float, 
    val color: Int, 
    var size: Float = 3f,
    val type: ParticleType = ParticleType.EXPLOSION,
    val initialLife: Float = life
) {
    fun update(dtFactor: Float) {
        x += vx * dtFactor
        y += vy * dtFactor
        
        when (type) {
            ParticleType.EXPLOSION -> {
                vy += 0.1f * dtFactor // Gravedad
                vx *= 0.98f // Fricción
                life -= 0.016f
            }
            ParticleType.SPARKLE -> {
                // Sin gravedad, movimiento más libre
                vx *= 0.95f
                vy *= 0.95f
                life -= 0.012f
                size *= 0.99f
            }
            ParticleType.TRAIL -> {
                // Desvanecimiento rápido
                life -= 0.025f
                size *= 0.98f
            }
            ParticleType.COLLECT -> {
                // Movimiento hacia arriba con desvanecimiento
                vy -= 0.05f * dtFactor
                life -= 0.020f
                size += 0.1f * dtFactor
            }
        }
    }
}
