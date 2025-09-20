package com.example.retrogame

enum class GameState {
    MENU,
    PLAYING,
    PAUSED,
    GAME_OVER,
    SETTINGS
}

object GameData {
    var currentScore: Int = 0
    var highScore: Int = 0
    var currentLevel: Int = 1
    var soundEnabled: Boolean = true
    
    fun resetGame() {
        currentScore = 0
        currentLevel = 1
    }
    
    fun updateHighScore() {
        if (currentScore > highScore) {
            highScore = currentScore
        }
    }
}
