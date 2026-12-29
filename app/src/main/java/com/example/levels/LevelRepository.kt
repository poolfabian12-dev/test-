package com.example.levels

import com.example.data.LevelDef
import com.example.data.MascotMood

object LevelRepository {
    private val handcraftedMap: Map<Int, LevelDef> =
        HandcraftedLevels.all.associateBy { it.number }

    val handcraftedCount: Int get() = HandcraftedLevels.all.size

    fun getLevel(number: Int): LevelDef {
        val safeNumber = number.coerceAtLeast(1)
        return handcraftedMap[safeNumber] ?: ProceduralLevelGenerator.generate(safeNumber)
    }

    fun mascotLine(mood: MascotMood, isBoss: Boolean, attemptCount: Int): String {
        return when (mood) {
            MascotMood.IDLE -> if (isBoss) {
                "¡Aguas! Nivel Jefe en pantalla 👑"
            } else {
                listOf(
                    "¡Piensa bien antes de tocar!",
                    "Las respuestas obvias suelen ser trampa…",
                    "¿Te atreves con otro más?",
                    "¡Llena la barra de aciertos para +5 pts!"
                )[attemptCount % 4]
            }
            MascotMood.HAPPY -> listOf(
                "¡BOOM! Le diste al clavo 🎉",
                "¡Brutal! Ni la trampa te frenó 😎",
                "¡Genio total! Vamos por el siguiente.",
                "¡Ese cerebro echa chispas! ⚡"
            )[attemptCount % 4]
            MascotMood.TEASE -> listOf(
                "¡Pum! Caíste en la trampa 😜",
                "Casi… pero te faltó malicia.",
                "Jajaja, ¡lee con más cuidado!",
                "¡Uf! Esa no era, prueba otra 👀"
            )[attemptCount % 4]
            MascotMood.THINKING -> listOf(
                "A ver… encendiendo el foco 💡",
                "Aquí hay gato encerrado…",
                "Pssst… lee esta pista con ojo."
            )[attemptCount % 3]
            MascotMood.BOSS -> "¡Llegó el Jefe! No te confíes 👑"
            MascotMood.CHEST -> "¡Brilla el botín! Ábrelo ya 💎"
        }
    }
}
