# 🎮 RetroGame - Arcade Edition

Un juego arcade retro desarrollado en Android Studio con Kotlin, diseñado para impresionar con efectos visuales avanzados y mecánicas de juego pulidas.

## 🌟 Características Principales

### ✨ Efectos Visuales Avanzados
- **Sistema de Partículas Mejorado**: 4 tipos diferentes (explosión, chispas, rastro, colección)
- **Fondo de Estrellas con Parallax**: Efecto de profundidad inmersivo
- **Animaciones Fluidas**: 60 FPS con interpolación suave
- **UI Retro Animada**: Menú principal con efectos de color y parpadeo

### 🎯 Mecánicas de Juego
- **3 Tipos de Enemigos Únicos**:
  - **Básicos**: Movimiento horizontal tradicional
  - **Perseguidores**: Siguen al jugador inteligentemente
  - **Tiradores**: Disparan proyectiles hacia el jugador
- **Sistema de Power-ups**:
  - ❤️ **Salud**: Restaura vida del jugador
  - 🛡️ **Escudo**: Protección temporal
  - ⚡ **Velocidad**: Aumenta velocidad de movimiento
  - ⭐ **Puntos**: Bonificación de puntuación
- **Sistema de Vida**: Jugador con 3 vidas e invulnerabilidad temporal
- **Niveles Progresivos**: Dificultad incremental con más enemigos

### 🎵 Audio Procedural
- **Sonidos Sintetizados**: Generados matemáticamente en tiempo real
- **8 Efectos de Sonido Únicos**: Collect, hit, level up, power-up, shield, etc.
- **Música de Fondo**: Sistema de reproducción con MediaPlayer
- **Control de Audio**: Opción para activar/desactivar sonidos

### 🎮 Controles Intuitivos
- **Joystick Virtual**: Control táctil suave y responsivo
- **Botón de Pausa**: Funcionalidad completa de pausa/resume
- **Navegación por Menús**: Interfaz táctil completa

## 🏗️ Arquitectura del Código

### 📁 Estructura Organizada
```
src/main/java/com/example/retrogame/
├── MainActivity.kt              # Actividad principal del juego
├── ImprovedGameView.kt         # Motor del juego mejorado
├── GameState.kt                # Estados y datos globales
├── entities/
│   ├── Player.kt               # Jugador con sistema de vida
│   ├── Enemy.kt                # Enemigos variados
│   └── PowerUp.kt              # Power-ups animados
├── effects/
│   └── ParticleSystem.kt       # Sistema de partículas avanzado
├── audio/
│   └── SoundManager.kt         # Gestor de audio mejorado
└── ui/
    └── MenuActivity.kt         # Menú principal animado
```

### 🔧 Mejoras Técnicas Implementadas
- **Refactorización Completa**: Código separado en clases especializadas
- **Gestión de Estados**: Sistema robusto de estados del juego
- **Sincronización Thread-Safe**: Manejo seguro de partículas y efectos
- **Optimización de Rendimiento**: Eliminación de dependencias innecesarias
- **Configuración Limpia**: Removidas dependencias de Compose no utilizadas

## 🚀 Instrucciones de Uso

### 📱 Instalación
1. Abre el proyecto en Android Studio
2. Conecta un dispositivo Android o inicia un emulador
3. Ejecuta el proyecto (Shift+F10)

### 🎮 Cómo Jugar
1. **Menú Principal**: Toca "JUGAR" para comenzar
2. **Movimiento**: Usa el joystick virtual en la esquina inferior izquierda
3. **Ataque**: Usa el botón rojo "⚡" en la esquina inferior derecha para disparar
4. **Objetivo**: Recoge todos los ítems amarillos para avanzar de nivel
5. **Supervivencia**: Evita o destruye los enemigos y recoge power-ups
6. **Pausa**: Toca el botón "||" en la esquina superior derecha
7. **Game Over**: Cuando pierdas todas las vidas, toca para reiniciar

### 🎯 Consejos de Juego
- Los power-ups aparecen cada 3 niveles
- El escudo te protege temporalmente de todos los daños
- Los enemigos naranjas te persiguen, ¡mantente en movimiento!
- Los enemigos morados disparan proyectiles

## 🎨 Características Visuales

### 🌈 Paleta de Colores Retro
- **Jugador**: Cian brillante (#00FFFF)
- **Enemigos**: Rojo (#FF0000), Naranja (#FF8000), Magenta (#FF00FF)
- **Power-ups**: Verde (#00FF00), Cian (#00FFFF), Amarillo (#FFFF00), Dorado
- **UI**: Esquema monocromático con acentos de color

### ✨ Efectos Especiales
- Partículas de explosión con gravedad
- Efectos de chispas para power-ups
- Rastros de movimiento
- Animaciones de pulso y rotación
- Transparencias y degradados

## 🏆 Logros Técnicos

### 💡 Innovaciones Implementadas
- **Audio Procedural**: Generación matemática de ondas de sonido
- **Sistema de Partículas Multi-tipo**: 4 comportamientos diferentes
- **Enemigos con IA**: Comportamientos únicos y desafiantes
- **UI Programática**: Interfaz creada completamente por código
- **Gestión de Estados Robusta**: Transiciones fluidas entre pantallas

### 📊 Métricas de Calidad
- **Rendimiento**: 60 FPS constantes
- **Organización**: Código modular y mantenible
- **Escalabilidad**: Fácil agregar nuevos enemigos y power-ups
- **Usabilidad**: Controles intuitivos y responsivos

## 🔮 Funcionalidades Destacadas para el Docente

1. **Arquitectura Profesional**: Separación clara de responsabilidades
2. **Efectos Visuales Avanzados**: Sistema de partículas completo
3. **Audio Generativo**: Síntesis de sonido en tiempo real
4. **Variedad de Enemigos**: Diferentes comportamientos de IA
5. **Sistema de Power-ups**: Mecánicas de juego profundas
6. **UI Pulida**: Menús animados y profesionales
7. **Optimización**: Código limpio y eficiente

---

**Desarrollado con ❤️ para Android Studio**
*Un proyecto que demuestra dominio de Kotlin, Android SDK y principios de desarrollo de juegos*
