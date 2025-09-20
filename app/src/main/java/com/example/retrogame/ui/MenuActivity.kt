package com.example.retrogame.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.retrogame.GameData
import com.example.retrogame.MainActivity
import com.example.retrogame.R

class MenuActivity : Activity() {
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Crear UI programáticamente con estilo retro
        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            setPadding(50, 50, 50, 50)
        }
        
        // Título del juego
        val titleText = TextView(this).apply {
            text = getString(R.string.game_title)
            textSize = 48f
            setTextColor(Color.CYAN)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 100)
        }
        
        // Subtítulo animado
        val subtitleText = TextView(this).apply {
            text = "★ ARCADE EDITION ★"
            textSize = 20f
            setTextColor(Color.YELLOW)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 50)
        }
        
        // Mejor puntuación
        val highScoreText = TextView(this).apply {
            id = android.R.id.text1 // Asignar ID para poder encontrarlo después
            text = "${getString(R.string.high_score)}: ${GameData.highScore}"
            textSize = 24f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 80)
        }
        
        // Botón Jugar
        val playButton = createRetroButton(getString(R.string.play_button)) {
            startActivity(Intent(this@MenuActivity, MainActivity::class.java))
        }
        
        // Botón Configuración
        val settingsButton = createRetroButton(getString(R.string.settings)) {
            GameData.soundEnabled = !GameData.soundEnabled
            updateSettingsButtonText(it as Button)
        }
        updateSettingsButtonText(settingsButton)
        
        // Botón Salir
        val exitButton = createRetroButton(getString(R.string.exit)) {
            finish()
        }
        
        // Instrucciones
        val instructionsText = TextView(this).apply {
            text = getString(R.string.instructions)
            textSize = 14f
            setTextColor(Color.argb(180, 255, 255, 255))
            typeface = Typeface.MONOSPACE
            gravity = Gravity.CENTER
            setPadding(40, 80, 40, 0)
        }
        
        // Agregar vistas al layout
        mainLayout.addView(titleText)
        mainLayout.addView(subtitleText)
        mainLayout.addView(highScoreText)
        mainLayout.addView(playButton)
        mainLayout.addView(settingsButton)
        mainLayout.addView(exitButton)
        mainLayout.addView(instructionsText)
        
        setContentView(mainLayout)
        
        // Animación del título
        animateTitle(titleText, subtitleText)
    }
    
    private fun createRetroButton(text: String, onClick: (View) -> Unit): Button {
        return Button(this).apply {
            this.text = text
            textSize = 20f
            setTextColor(Color.WHITE)
            typeface = Typeface.MONOSPACE
            setBackgroundColor(Color.argb(100, 0, 255, 255))
            setPadding(40, 20, 40, 20)
            
            val params = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            params.setMargins(0, 10, 0, 10)
            layoutParams = params
            
            setOnClickListener(onClick)
            
            // Efecto hover
            setOnTouchListener { v, event ->
                when (event.action) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        setBackgroundColor(Color.argb(150, 0, 255, 255))
                        scaleX = 0.95f
                        scaleY = 0.95f
                    }
                    android.view.MotionEvent.ACTION_UP, android.view.MotionEvent.ACTION_CANCEL -> {
                        setBackgroundColor(Color.argb(100, 0, 255, 255))
                        scaleX = 1f
                        scaleY = 1f
                    }
                }
                false
            }
        }
    }
    
    private fun updateSettingsButtonText(button: Button) {
        button.text = if (GameData.soundEnabled) {
            getString(R.string.sound_on)
        } else {
            getString(R.string.sound_off)
        }
    }
    
    private fun animateTitle(titleText: TextView, subtitleText: TextView) {
        // Animación de parpadeo para el subtítulo
        val handler = android.os.Handler(mainLooper)
        var visible = true
        
        val blinkRunnable = object : Runnable {
            override fun run() {
                subtitleText.visibility = if (visible) View.VISIBLE else View.INVISIBLE
                visible = !visible
                handler.postDelayed(this, 800)
            }
        }
        handler.post(blinkRunnable)
        
        // Animación de color para el título
        val colorRunnable = object : Runnable {
            private var hue = 0f
            override fun run() {
                val hsv = floatArrayOf(hue, 1f, 1f)
                titleText.setTextColor(Color.HSVToColor(hsv))
                hue = (hue + 2f) % 360f
                handler.postDelayed(this, 50)
            }
        }
        handler.post(colorRunnable)
    }
    
    override fun onResume() {
        super.onResume()
        // Actualizar high score cuando regresamos al menú
        findViewById<TextView>(android.R.id.text1)?.let { highScoreText ->
            highScoreText.text = "${getString(R.string.high_score)}: ${GameData.highScore}"
        }
    }
}
