package com.example.levels

import com.example.data.LateralSceneKind
import com.example.data.LevelCategory
import com.example.data.LevelDef
import com.example.data.PuzzleMechanic
import com.example.data.SensorPuzzleKind
import com.example.data.TapItem

/**
 * 45 genuinely challenging, spoiler-free Spanish lateral-thinking puzzles across ALL 13 mechanics.
 * Strict rule: consecutive levels NEVER repeat the same gameplay dynamic, and difficulty starts high.
 */
object HandcraftedLevels {

    private fun buildLightsMask(solutionCells: List<Int>, gridSize: Int = 3): Int {
        var mask = (1 shl (gridSize * gridSize)) - 1
        for (cell in solutionCells) {
            val r = cell / gridSize
            val c = cell % gridSize
            val coords = listOf(r to c, r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
            for ((nr, nc) in coords) {
                if (nr in 0 until gridSize && nc in 0 until gridSize) {
                    mask = mask xor (1 shl (nr * gridSize + nc))
                }
            }
        }
        return mask
    }

    val all: List<LevelDef> = listOf(
        // 1 - DRAG_WORD
        LevelDef(
            number = 1,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.DRAG_TO_TARGET,
            subDynamicTag = "DRAG_WORD",
            prompt = "Este cristal blindado resiste cualquier objeto de la mesa. ¿Con qué lo rompes?",
            hint = "Lo blando rebota… a veces el arma más dura está escrita en el texto.",
            explanation = "Ni el vidrio, ni la esponja, ni las palabras blandas lo quiebran: solo «ROCA».",
            dropTargetEmoji = "🪟",
            solvedEffectEmoji = "💥",
            draggableWordToken = "ROCA",
            extraWordTokens = listOf("ROPA", "ROSA", "ROTA", "BOCA"),
            items = listOf(
                TapItem("brick", "Esponja", "🧽"),
                TapItem("cup", "Vaso", "🥛"),
                TapItem("paper", "Folio", "📄")
            ),
            targetId = "word_token"
        ),
        // 2 - TAP_HIDDEN_WORD
        LevelDef(
            number = 2,
            category = LevelCategory.HIDDEN,
            mechanic = PuzzleMechanic.TAP_TARGET,
            subDynamicTag = "TAP_HIDDEN_WORD",
            prompt = "En esta escena todo está fuera de lugar. Encuentra la verdadera llave.",
            hint = "Deja de mirar las tarjetas de abajo; vuelve a leer la frase con calma.",
            explanation = "La única llave real estaba escrita a plena vista en el enunciado.",
            items = listOf(
                TapItem("lock", "Candado", "🔒"),
                TapItem("hook", "Gancho", "🪝"),
                TapItem("clip", "Clip", "📎"),
                TapItem("screw", "Tornillo", "🔩")
            ),
            targetId = "prompt_secret",
            secretPromptWord = "llave",
            gridColumns = 2
        ),
        // 3 - CIPHER_CODE (3-digit deductive lock)
        LevelDef(
            number = 3,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.CIPHER_CODE,
            subDynamicTag = "CIPHER_CODE",
            prompt = "Descifra el código secreto de 3 dígitos usando solo deducción.",
            hint = "Empieza descartando los dígitos prohibidos de la última pista.",
            explanation = "La última pista elimina 8, 9 y 1; así se deducen 7, 4 y 2 → 742.",
            acceptedAnswers = listOf("742"),
            cipherLength = 3,
            cipherClues = listOf(
                "719" to "1 dígito correcto y en su lugar",
                "648" to "1 dígito correcto y en su lugar",
                "289" to "1 dígito correcto en lugar incorrecto",
                "891" to "Ningún dígito pertenece a la clave"
            )
        ),
        // 4 - LATERAL_SCENE: Classic Brain Test classroom exam swap!
        LevelDef(
            number = 4,
            category = LevelCategory.VISUAL,
            mechanic = PuzzleMechanic.LATERAL_SCENE,
            subDynamicTag = "LATERAL_SCENE",
            lateralSceneKind = LateralSceneKind.EXAM_SWAP,
            prompt = "Juan no estudió para el examen, pero tiene que aprobar.",
            hint = "No busques la respuesta en su hoja en blanco; mira qué tiene su compañera en el otro pupitre.",
            explanation = "¡Fuera de la caja! Arrastrar la hoja ya contestada de Sofía salva el examen de Juan.",
            targetId = "scene_solved"
        ),
        // 5 - SCALE_SUM
        LevelDef(
            number = 5,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SCALE_SUM,
            subDynamicTag = "SCALE_SUM",
            prompt = "Equilibra la balanza eligiendo cartas que sumen exactamente la meta.",
            subPrompt = "🎁 +5 pts al completar 5 niveles",
            hint = "Convierte primero los números romanos y raíces antes de combinar.",
            explanation = "25 (5²) + 9 (IX) + 4 (2²) = 38.",
            acceptedAnswers = listOf("BALANZA_OK"),
            targetSumValue = 38,
            scaleValues = mapOf(
                "s1" to 4,
                "s2" to 7,
                "s3" to 9,
                "s4" to 12,
                "s5" to 17,
                "s6" to 25
            ),
            items = listOf(
                TapItem("s1", "2²"),
                TapItem("s2", "√49"),
                TapItem("s3", "IX"),
                TapItem("s4", "XII"),
                TapItem("s5", "XVII"),
                TapItem("s6", "5²")
            )
        ),
        // 6 - TAP_COUNT
        LevelDef(
            number = 6,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.TAP_COUNT,
            subDynamicTag = "TAP_COUNT",
            prompt = "¿Cuántos meses del año tienen 28 días?",
            hint = "No cuentes solo el mes más corto; ¿los demás no llegan a esa fecha?",
            explanation = "¡Los 12 meses! Todos llegan al día 28.",
            tapObjectEmoji = "📅",
            solvedEffectEmoji = "🎯",
            requiredTapCount = 12,
            exactTapCount = true
        ),
        // 7 - LIGHTS_MATRIX
        LevelDef(
            number = 7,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LIGHTS_MATRIX,
            subDynamicTag = "LIGHTS_MATRIX",
            prompt = "Enciende TODAS las luces del panel. Cada toque invierte su cruz vecina.",
            hint = "Fíjate en las esquinas apagadas; el orden en que tocas no altera el resultado.",
            explanation = "Bastaban 3 toques estratégicos en cruz para iluminar todo el tablero.",
            lightsInitialMask = buildLightsMask(listOf(0, 4, 8)),
            lightsGridSize = 3,
            lightsMaxMoves = 6
        ),
        // 8 - MULTI_FIND (Find all 4 primes)
        LevelDef(
            number = 8,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.MULTI_FIND,
            subDynamicTag = "MULTI_FIND",
            prompt = "Toca TODOS los 4 números PRIMOS sin cometer ningún error.",
            hint = "Cuidado con el 1 (no es primo) y con múltiplos engañosos de 3, 7 u 11.",
            explanation = "Los únicos primos del tablero eran 13, 29, 37 y 53.",
            gridColumns = 5,
            multiFindTargetIds = setOf("p_13", "p_29", "p_37", "p_53"),
            expectedOrderIds = listOf("p_13", "p_29", "p_37", "p_53"),
            items = listOf(
                TapItem("n_1", "1"), TapItem("n_9", "9"), TapItem("p_13", "13"), TapItem("n_15", "15"), TapItem("n_21", "21"),
                TapItem("n_25", "25"), TapItem("n_27", "27"), TapItem("p_29", "29"), TapItem("n_33", "33"), TapItem("n_35", "35"),
                TapItem("p_37", "37"), TapItem("n_39", "39"), TapItem("n_45", "45"), TapItem("n_49", "49"), TapItem("n_51", "51"),
                TapItem("p_53", "53"), TapItem("n_55", "55"), TapItem("n_57", "57"), TapItem("n_63", "63"), TapItem("n_65", "65"),
                TapItem("n_69", "69"), TapItem("n_77", "77"), TapItem("n_81", "81"), TapItem("n_87", "87"), TapItem("n_91", "91")
            )
        ),
        // 9 - TEXT_RIDDLE
        LevelDef(
            number = 9,
            category = LevelCategory.WORDS,
            mechanic = PuzzleMechanic.TEXT_INPUT,
            subDynamicTag = "TEXT_RIDDLE",
            prompt = "Cuanto más grande es, menos se ve. ¿Qué es?",
            hint = "No es un objeto brillante: aparece cuando apagas toda fuente de luz.",
            explanation = "La oscuridad: mientras más densa y grande es, menos puedes ver.",
            acceptedAnswers = listOf("oscuridad", "la oscuridad", "tiniebla", "tinieblas")
        ),
        // 10 - BOSS 1: DRAG_WORD
        LevelDef(
            number = 10,
            category = LevelCategory.BOSS,
            mechanic = PuzzleMechanic.DRAG_TO_TARGET,
            subDynamicTag = "DRAG_WORD",
            prompt = "👑 ¡JEFE! Nada blando logra reventarlo. ¿Qué inicial basta?",
            hint = "Piensa en la inicial de lo que pincha, no en objetos suaves.",
            explanation = "¡Pum! Ninguna otra letra pincha un globo como la «P».",
            dropTargetEmoji = "🎈",
            solvedEffectEmoji = "💥",
            draggableWordToken = "P",
            extraWordTokens = listOf("O", "A", "S", "L", "M"),
            items = listOf(
                TapItem("cloud", "Vapor", "💨"),
                TapItem("wool", "Lana", "🧶"),
                TapItem("foam", "Espuma", "🫧")
            ),
            targetId = "word_token"
        ),
        // 11 - SORT_TAP (Roman numerals)
        LevelDef(
            number = 11,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SORT_TAP,
            subDynamicTag = "SORT_TAP",
            prompt = "Ordena de MENOR a MAYOR valor.",
            hint = "En los números antiguos, una unidad antes de otra mayor resta en vez de sumar.",
            explanation = "IV (4) → IX (9) → XI (11) → XIV (14) → XVI (16) → XIX (19).",
            items = listOf(
                TapItem("r14", "XIV", ""),
                TapItem("r9", "IX", ""),
                TapItem("r19", "XIX", ""),
                TapItem("r4", "IV", ""),
                TapItem("r16", "XVI", ""),
                TapItem("r11", "XI", "")
            ),
            expectedOrderIds = listOf("r4", "r9", "r11", "r14", "r16", "r19"),
            gridColumns = 2
        ),
        // 12 - LONG_PRESS
        LevelDef(
            number = 12,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LONG_PRESS,
            subDynamicTag = "LONG_PRESS",
            prompt = "Mantén presionado el único de estos cuatro que nace de un huevo.",
            hint = "Solo uno no alimenta a sus crías con leche.",
            explanation = "La tortuga pone huevos; perro, gato y ballena son mamíferos.",
            holdDurationMs = 2000L,
            holdTargetEmoji = "🐢",
            decoyHoldEmojis = listOf("🐶", "🐱", "🐳")
        ),
        // 13 - MEMORY_FLASH
        LevelDef(
            number = 13,
            category = LevelCategory.MEMORY,
            mechanic = PuzzleMechanic.MEMORY_FLASH,
            subDynamicTag = "MEMORY_FLASH",
            prompt = "Memoriza exactamente los 5 destellos.",
            hint = "Asigna un número mental a cada casilla según su lugar.",
            explanation = "¡Ojo y retención de acero!",
            items = listOf(
                TapItem("m1", "Sol", "☀️"),
                TapItem("m2", "Luna", "🌙"),
                TapItem("m3", "Fuego", "🔥"),
                TapItem("m4", "Olas", "🌊"),
                TapItem("m5", "Rayo", "⚡"),
                TapItem("m6", "Hoja", "🍃")
            ),
            expectedOrderIds = listOf("m3", "m6", "m1", "m5", "m2"),
            gridColumns = 3,
            memoryFlashMs = 390L,
            maxMemoryReplays = 1
        ),
        // 14 - LATERAL_SCENE: Drag storm cloud completely out of view!
        LevelDef(
            number = 14,
            category = LevelCategory.VISUAL,
            mechanic = PuzzleMechanic.LATERAL_SCENE,
            subDynamicTag = "LATERAL_SCENE",
            lateralSceneKind = LateralSceneKind.CLOUD_SUNFLOWER,
            prompt = "Ayuda al girasol a florecer sin usar ninguna herramienta.",
            hint = "Algo enorme en el cielo tapa lo que la flor realmente necesita; sácalo de escena.",
            explanation = "Al arrastrar la nube tormentosa fuera de la pantalla, salió el sol detrás de ella.",
            targetId = "scene_solved"
        ),
        // 15 - MC_TRICK (#1 of 5)
        LevelDef(
            number = 15,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.MULTIPLE_CHOICE,
            subDynamicTag = "MC_TRICK",
            prompt = "5 máquinas tardan 5 minutos en hacer 5 piezas. ¿Cuánto tardan 100 máquinas en hacer 100 piezas?",
            hint = "Todas trabajan al mismo tiempo, no en fila.",
            explanation = "Si 100 máquinas trabajan a la vez, cada una hace 1 pieza en 5 minutos.",
            options = listOf("100 minutos", "50 minutos", "20 minutos", "5 minutos"),
            correctOptionIndex = 3
        ),
        // 16 - DRAG_REVEAL
        LevelDef(
            number = 16,
            category = LevelCategory.HIDDEN,
            mechanic = PuzzleMechanic.DRAG_REVEAL,
            subDynamicTag = "DRAG_REVEAL",
            prompt = "Ni en la tierra, ni en el mar, ni en el cielo. ¿Qué se oculta ahí?",
            hint = "Aparta los escondites y evita los señuelos falsos debajo de los demás.",
            explanation = "La gema estaba bajo el sombrero 🎩.",
            coverEmoji = "🎩",
            coverGridCount = 9,
            decoyTreasures = listOf("🪙", "🪨", "🕷️", "🦴"),
            items = listOf(TapItem("real_gem", "", "💎")),
            targetId = "real_gem"
        ),
        // 17 - CIPHER_CODE
        LevelDef(
            number = 17,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.CIPHER_CODE,
            subDynamicTag = "CIPHER_CODE",
            prompt = "Rompe el candado de 3 cifras sin adivinar.",
            hint = "Cuando un número aparece en una pista sin coincidencia válida, elimínalo de todas.",
            explanation = "Descartando 1, 4 y 7 quedan 3, 8 y 5 → 385.",
            acceptedAnswers = listOf("385"),
            cipherLength = 3,
            cipherClues = listOf(
                "314" to "1 dígito correcto y en su lugar",
                "784" to "1 dígito correcto y en su lugar",
                "517" to "1 dígito correcto en lugar incorrecto",
                "147" to "Ningún dígito pertenece a la clave"
            )
        ),
        // 18 - DEVICE_SENSOR: Real accelerometer shake!
        LevelDef(
            number = 18,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.DEVICE_SENSOR,
            subDynamicTag = "DEVICE_SENSOR",
            sensorKind = SensorPuzzleKind.SHAKE_TREE_APPLES,
            prompt = "Las manzanas están muy altas para alcanzarlas. Bájalas del árbol.",
            hint = "No intentes tocar la pantalla: usa tu teléfono en la vida real como si sacudieras las ramas.",
            explanation = "¡Agitaste el teléfono de verdad para hacer caer las manzanas!"
        ),
        // 19 - SCALE_SUM
        LevelDef(
            number = 19,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SCALE_SUM,
            subDynamicTag = "SCALE_SUM",
            prompt = "Selecciona las operaciones que suman exactamente la meta.",
            hint = "Resuelve raíces, multiplicaciones y romanos antes de sumar.",
            explanation = "3×5 (15) + XIV (14) + √36 (6) = 35.",
            acceptedAnswers = listOf("BALANZA_OK"),
            targetSumValue = 35,
            scaleValues = mapOf(
                "c1" to 6,
                "c2" to 8,
                "c3" to 11,
                "c4" to 14,
                "c5" to 15,
                "c6" to 19
            ),
            items = listOf(
                TapItem("c1", "√36"),
                TapItem("c2", "2³"),
                TapItem("c3", "XI"),
                TapItem("c4", "XIV"),
                TapItem("c5", "3 × 5"),
                TapItem("c6", "XIX")
            )
        ),
        // 20 - BOSS 2: MC_TRICK (PEMDAS)
        LevelDef(
            number = 20,
            category = LevelCategory.BOSS,
            mechanic = PuzzleMechanic.MULTIPLE_CHOICE,
            subDynamicTag = "MC_TRICK",
            prompt = "👑 ¡JEFE! Calcula con rigor. Ojo a la última fila.",
            visualBadge = "🔥 + 🔥 + 🔥 = 27\n🔥 + ⚡ × 2 = 17\n⚡ − 💎 = 1\n💎² + 🔥 × ⚡ = ?",
            hint = "Las potencias y multiplicaciones mandan antes que la suma.",
            explanation = "3² + (9 × 4) = 9 + 36 = 45.",
            options = listOf("42", "45", "52", "48"),
            correctOptionIndex = 1
        ),
        // 21 - LIGHTS_MATRIX (4-step puzzle)
        LevelDef(
            number = 21,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LIGHTS_MATRIX,
            subDynamicTag = "LIGHTS_MATRIX",
            prompt = "Enciende las 9 luces en máximo 7 movimientos.",
            hint = "Cuando una esquina queda sola, su propio toque cambia también dos bordes.",
            explanation = "Los 4 interruptores adecuados dejaban todo encendido sin pasarte de toques.",
            lightsInitialMask = buildLightsMask(listOf(1, 3, 5, 7)),
            lightsGridSize = 3,
            lightsMaxMoves = 7
        ),
        // 22 - TEXT_RIDDLE
        LevelDef(
            number = 22,
            category = LevelCategory.WORDS,
            mechanic = PuzzleMechanic.TEXT_INPUT,
            subDynamicTag = "TEXT_RIDDLE",
            prompt = "Es tan frágil que con solo decir su nombre se rompe. ¿Qué es?",
            hint = "Para conservarlo debes mantener la boca completamente cerrada.",
            explanation = "El silencio desaparece en el instante en que lo pronuncias.",
            acceptedAnswers = listOf("silencio", "el silencio")
        ),
        // 23 - DRAG_WORD
        LevelDef(
            number = 23,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.DRAG_TO_TARGET,
            subDynamicTag = "DRAG_WORD",
            prompt = "Un fuego eléctrico arde en el taller. ¿Qué lo corta de raíz?",
            hint = "El agua conduce la corriente y el aire aviva la llama: busca el valor que apaga todo.",
            explanation = "Ponerlo a «CERO» corta la corriente sin propagar el peligro.",
            dropTargetEmoji = "⚡",
            solvedEffectEmoji = "🔌",
            draggableWordToken = "CERO",
            extraWordTokens = listOf("AGUA", "LEÑA", "AIRE", "HUMO"),
            items = listOf(
                TapItem("gas", "Aceite", "🛢️"),
                TapItem("fan", "Abanico", "🪭"),
                TapItem("paper", "Cartón", "📦")
            ),
            targetId = "word_token"
        ),
        // 24 - LATERAL_SCENE: Drag word "puente" directly from question text!
        LevelDef(
            number = 24,
            category = LevelCategory.WORDS,
            mechanic = PuzzleMechanic.LATERAL_SCENE,
            subDynamicTag = "LATERAL_SCENE",
            lateralSceneKind = LateralSceneKind.RIVER_PROMPT_BRIDGE,
            draggablePromptWord = "puente",
            prompt = "El gato quiere cruzar el río, pero no hay puente.",
            hint = "Los globos y esponjas no sirven; usa una palabra de la propia pregunta como objeto.",
            explanation = "¡Arrastraste la palabra «puente» desde el enunciado hasta el río!",
            targetId = "scene_solved"
        ),
        // 25 - CHEST MILESTONE: DRAG_REVEAL
        LevelDef(
            number = 25,
            category = LevelCategory.HIDDEN,
            mechanic = PuzzleMechanic.DRAG_REVEAL,
            subDynamicTag = "DRAG_REVEAL",
            prompt = "Solo uno oculta la gema real del cofre 25.",
            subPrompt = "🎁 Cofre especial al resolver",
            hint = "Busca bajo lo único que da sombra natural sin haber sido fabricado.",
            explanation = "¡Nivel 25 superado bajo el árbol 🌳!",
            coverEmoji = "🌳",
            coverGridCount = 9,
            decoyTreasures = listOf("🪨", "🕷️", "🦴", "🪙", "💣"),
            items = listOf(TapItem("gem", "", "💎")),
            targetId = "gem"
        ),
        // 26 - TAP_COUNT
        LevelDef(
            number = 26,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.TAP_COUNT,
            subDynamicTag = "TAP_COUNT",
            prompt = "Una araña pierde una pata y se junta con una hormiga de 6. Al total réstale 4.",
            hint = "Cuenta las patas reales de cada especie antes de restar.",
            explanation = "Araña herida (7) + hormiga (6) − 4 = 9.",
            tapObjectEmoji = "🕷️",
            solvedEffectEmoji = "✨",
            requiredTapCount = 9,
            exactTapCount = true
        ),
        // 27 - MEMORY_FLASH (Reverse!)
        LevelDef(
            number = 27,
            category = LevelCategory.MEMORY,
            mechanic = PuzzleMechanic.MEMORY_FLASH,
            subDynamicTag = "MEMORY_FLASH",
            prompt = "Repite los 5 destellos… AL REVÉS.",
            hint = "Rebobina en tu cabeza empezando por el último que brilló.",
            explanation = "¡Invertiste toda la secuencia con precisión!",
            items = listOf(
                TapItem("c1", "Rojo", "🔴"),
                TapItem("c2", "Azul", "🔵"),
                TapItem("c3", "Verde", "🟢"),
                TapItem("c4", "Oro", "🟡"),
                TapItem("c5", "Morado", "🟣"),
                TapItem("c6", "Blanco", "⚪")
            ),
            expectedOrderIds = listOf("c5", "c2", "c6", "c1", "c4"),
            gridColumns = 3,
            memoryFlashMs = 380L,
            reverseMemory = true,
            maxMemoryReplays = 1
        ),
        // 28 - SORT_TAP (Powers & roots)
        LevelDef(
            number = 28,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SORT_TAP,
            subDynamicTag = "SORT_TAP",
            prompt = "Ordena de MENOR a MAYOR resultado.",
            hint = "Calcula cada potencia y raíz antes de tocar nada.",
            explanation = "2² (4) → 3³−21 (6) → √49 (7) → 2³ (8) → 3×3 (9) → 100÷10 (10).",
            items = listOf(
                TapItem("e9", "3 × 3", ""),
                TapItem("e4", "2²", ""),
                TapItem("e10", "100 ÷ 10", ""),
                TapItem("e7", "√49", ""),
                TapItem("e8", "2³", ""),
                TapItem("e6", "3³ − 21", "")
            ),
            expectedOrderIds = listOf("e4", "e6", "e7", "e8", "e9", "e10"),
            gridColumns = 2
        ),
        // 29 - TAP_HIDDEN_WORD
        LevelDef(
            number = 29,
            category = LevelCategory.HIDDEN,
            mechanic = PuzzleMechanic.TAP_TARGET,
            subDynamicTag = "TAP_HIDDEN_WORD",
            prompt = "Solo hay una salida real en este cuarto y está escrita frente a ti.",
            hint = "La frase no miente cuando dice dónde está escrita.",
            explanation = "Todas las tarjetas inferiores eran callejones sin salida.",
            items = listOf(
                TapItem("k1", "Puerta A", "🚪"),
                TapItem("k2", "Ventana", "🪟"),
                TapItem("k3", "Escalera", "🪜"),
                TapItem("k4", "Llave", "🗝️")
            ),
            targetId = "prompt_secret",
            secretPromptWord = "salida",
            gridColumns = 2
        ),
        // 30 - BOSS 3: CIPHER_CODE
        LevelDef(
            number = 30,
            category = LevelCategory.BOSS,
            mechanic = PuzzleMechanic.CIPHER_CODE,
            subDynamicTag = "CIPHER_CODE",
            prompt = "👑 ¡JEFE! Abre la bóveda de 3 dígitos sin cometer fallos.",
            hint = "Cruza la pista nula con la que comparte una cifra en posición falsa.",
            explanation = "Eliminando 2, 4 y 8 quedan 9, 1 y 6 → 916.",
            acceptedAnswers = listOf("916"),
            cipherLength = 3,
            cipherClues = listOf(
                "942" to "1 dígito correcto y en su lugar",
                "418" to "1 dígito correcto y en su lugar",
                "682" to "1 dígito correcto en lugar incorrecto",
                "248" to "Ningún dígito pertenece a la clave"
            )
        ),
        // 31 - LONG_PRESS
        LevelDef(
            number = 31,
            category = LevelCategory.WORDS,
            mechanic = PuzzleMechanic.LONG_PRESS,
            subDynamicTag = "LONG_PRESS",
            prompt = "Mantén el único que NO tiene agujas ni circuitos, pero mide el tiempo.",
            hint = "Depende solo de granos que caen por gravedad.",
            explanation = "El reloj de arena funciona sin agujas ni baterías.",
            holdDurationMs = 2100L,
            holdTargetEmoji = "⏳",
            decoyHoldEmojis = listOf("⏰", "⌚", "🕰️")
        ),
        // 32 - MULTI_FIND (multiples of 7)
        LevelDef(
            number = 32,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.MULTI_FIND,
            subDynamicTag = "MULTI_FIND",
            prompt = "Toca TODOS los 4 múltiplos exactos de 7 sin fallar.",
            hint = "Cuidado con números terminados en 7 que no están en la tabla del 7.",
            explanation = "14, 28, 42 y 63 son divisibles exactamente entre 7.",
            gridColumns = 5,
            multiFindTargetIds = setOf("m_14", "m_28", "m_42", "m_63"),
            expectedOrderIds = listOf("m_14", "m_28", "m_42", "m_63"),
            items = listOf(
                TapItem("x_17", "17"), TapItem("m_14", "14"), TapItem("x_27", "27"), TapItem("x_31", "31"), TapItem("x_37", "37"),
                TapItem("x_24", "24"), TapItem("x_47", "47"), TapItem("m_28", "28"), TapItem("x_57", "57"), TapItem("x_34", "34"),
                TapItem("x_39", "39"), TapItem("m_42", "42"), TapItem("x_67", "67"), TapItem("x_52", "52"), TapItem("x_46", "46"),
                TapItem("x_54", "54"), TapItem("x_74", "74"), TapItem("x_87", "87"), TapItem("m_63", "63"), TapItem("x_71", "71"),
                TapItem("x_64", "64"), TapItem("x_73", "73"), TapItem("x_81", "81"), TapItem("x_93", "93"), TapItem("x_97", "97")
            )
        ),
        // 33 - TEXT_RIDDLE
        LevelDef(
            number = 33,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.TEXT_INPUT,
            subDynamicTag = "TEXT_RIDDLE",
            prompt = "¿Qué cosa tuya siempre sube cada año y jamás puede bajar?",
            hint = "No pesa ni ocupa espacio, pero cambia cada cumpleaños.",
            explanation = "Tu edad siempre avanza y nunca retrocede.",
            acceptedAnswers = listOf("edad", "la edad", "mi edad", "anos", "los anos")
        ),
        // 34 - COMBINE_ITEMS: Drag battery onto flashlight to power it!
        LevelDef(
            number = 34,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.COMBINE_ITEMS,
            subDynamicTag = "COMBINE_ITEMS",
            prompt = "La cueva quedó a oscuras y nada funciona por separado. ¡Haz luz!",
            hint = "No basta con tocar un objeto: une dos compatibles arrastrando uno sobre el otro.",
            explanation = "Al combinar la pila con la linterna apagada lograste encenderla.",
            combinePairIds = "c_bat" to "c_torch",
            combinedResultEmoji = "💡",
            combinedResultLabel = "¡Encendida!",
            items = listOf(
                TapItem("c_rock", "Piedra", "🪨"),
                TapItem("c_bat", "Pila", "🔋"),
                TapItem("c_torch", "Linterna", "🔦"),
                TapItem("c_ice", "Hielo", "🧊")
            )
        ),
        // 35 - SCALE_SUM
        LevelDef(
            number = 35,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SCALE_SUM,
            subDynamicTag = "SCALE_SUM",
            prompt = "Equilibra la balanza al valor exacto combinando solo las piezas justas.",
            hint = "El número romano con la X delante o detrás cambia diez unidades.",
            explanation = "XXIV (24) + 2³ (8) + √81 (9) = 41.",
            acceptedAnswers = listOf("BALANZA_OK"),
            targetSumValue = 41,
            scaleValues = mapOf(
                "w1" to 5,
                "w2" to 8,
                "w3" to 9,
                "w4" to 13,
                "w5" to 16,
                "w6" to 24
            ),
            items = listOf(
                TapItem("w1", "V"),
                TapItem("w2", "2³"),
                TapItem("w3", "√81"),
                TapItem("w4", "XIII"),
                TapItem("w5", "4²"),
                TapItem("w6", "XXIV")
            )
        ),
        // 36 - LATERAL_SCENE: Drag sun off-screen so night falls & owl wakes!
        LevelDef(
            number = 36,
            category = LevelCategory.VISUAL,
            mechanic = PuzzleMechanic.LATERAL_SCENE,
            subDynamicTag = "LATERAL_SCENE",
            lateralSceneKind = LateralSceneKind.NIGHT_OWL,
            prompt = "El búho está dormido de día. Despiértalo sin tocarlo ni hacer ruido.",
            hint = "Es un ave nocturna: si quitas lo que ilumina el cielo fuera de la vista, despertará.",
            explanation = "Al sacar el sol de la pantalla cayó la noche y el búho abrió los ojos.",
            targetId = "scene_solved"
        ),
        // 37 - TAP_COUNT
        LevelDef(
            number = 37,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.TAP_COUNT,
            subDynamicTag = "TAP_COUNT",
            prompt = "¿Cuántas veces coinciden las agujas en 12 horas empezando a las 12:00?",
            hint = "Al principio y al final la posición de las 12:00 es la misma, no cuentes doble.",
            explanation = "Entre las 11:00 y la 1:00 solo se cruzan una vez: 11 veces en 12 horas.",
            tapObjectEmoji = "🕛",
            solvedEffectEmoji = "🔔",
            requiredTapCount = 11,
            exactTapCount = true
        ),
        // 38 - MC_TRICK
        LevelDef(
            number = 38,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.MULTIPLE_CHOICE,
            subDynamicTag = "MC_TRICK",
            prompt = "En un cajón a oscuras hay 10 calcetines negros y 10 blancos. ¿Cuántos sacas como MÍNIMO para asegurar un par igual?",
            hint = "Imagina tener la peor suerte posible en los primeros intentos.",
            explanation = "Los 2 primeros pueden salir uno de cada color; el 3.º repite color seguro.",
            options = listOf("2", "3", "11", "12"),
            correctOptionIndex = 1
        ),
        // 39 - DEVICE_SENSOR: Flip phone upside down!
        LevelDef(
            number = 39,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.DEVICE_SENSOR,
            subDynamicTag = "DEVICE_SENSOR",
            sensorKind = SensorPuzzleKind.FLIP_BOTTLE_KEY,
            prompt = "La llave quedó atrapada en el fondo de la botella. Sácala sin romper el vidrio.",
            hint = "La gravedad manda: gira físicamente tu teléfono boca abajo para que caiga.",
            explanation = "Al poner el teléfono cabeza abajo la llave salió por la boca de la botella."
        ),
        // 40 - BOSS 4: MEMORY_FLASH (Reverse 6 steps)
        LevelDef(
            number = 40,
            category = LevelCategory.BOSS,
            mechanic = PuzzleMechanic.MEMORY_FLASH,
            subDynamicTag = "MEMORY_FLASH",
            prompt = "👑 ¡JEFE GALÁCTICO! Memoriza los 6 destellos… ¡y pulsa AL REVÉS!",
            hint = "Apenas termine la serie, rebobina mentalmente desde el último.",
            explanation = "¡Venciste al Jefe Galáctico en modo inverso!",
            items = listOf(
                TapItem("g1", "Cohete", "🚀"),
                TapItem("g2", "Planeta", "🪐"),
                TapItem("g3", "Cometa", "☄️"),
                TapItem("g4", "Alien", "👽"),
                TapItem("g5", "Luna", "🌙"),
                TapItem("g6", "Sol", "☀️")
            ),
            expectedOrderIds = listOf("g2", "g6", "g1", "g4", "g3", "g5"),
            gridColumns = 3,
            memoryFlashMs = 360L,
            reverseMemory = true,
            maxMemoryReplays = 1
        ),
        // 41 - LIGHTS_MATRIX (4-step corner+edges)
        LevelDef(
            number = 41,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LIGHTS_MATRIX,
            subDynamicTag = "LIGHTS_MATRIX",
            prompt = "Activa toda la matriz eléctrica en máximo 7 toques.",
            hint = "Las celdas centrales de cada borde limpian simétricamente las esquinas.",
            explanation = "Pulsar los 4 puntos correctos iluminó toda la red.",
            lightsInitialMask = buildLightsMask(listOf(0, 2, 4, 6)),
            lightsGridSize = 3,
            lightsMaxMoves = 7
        ),
        // 42 - SORT_TAP (Alphabetical trap)
        LevelDef(
            number = 42,
            category = LevelCategory.WORDS,
            mechanic = PuzzleMechanic.SORT_TAP,
            subDynamicTag = "SORT_TAP",
            prompt = "Ordena ALFABÉTICAMENTE (de la A a la Z), no por su valor.",
            hint = "Olvida cuánto vale cada palabra y fíjate solo en cómo empieza.",
            explanation = "CINCO → CUATRO → DOS → NUEVE → OCHO → TRES.",
            items = listOf(
                TapItem("n3", "TRES", ""),
                TapItem("n9", "NUEVE", ""),
                TapItem("n4", "CUATRO", ""),
                TapItem("n2", "DOS", ""),
                TapItem("n8", "OCHO", ""),
                TapItem("n5", "CINCO", "")
            ),
            expectedOrderIds = listOf("n5", "n4", "n2", "n9", "n8", "n3"),
            gridColumns = 2
        ),
        // 43 - LATERAL_SCENE: Hidden car behind movable bush!
        LevelDef(
            number = 43,
            category = LevelCategory.VISUAL,
            mechanic = PuzzleMechanic.LATERAL_SCENE,
            subDynamicTag = "LATERAL_SCENE",
            lateralSceneKind = LateralSceneKind.HIDDEN_RED_CAR,
            prompt = "¿Dónde se estacionó el coche rojo? Encuéntralo y tócalo.",
            hint = "Los coches visibles despistan; desliza los obstáculos del paisaje para mirar detrás.",
            explanation = "El coche rojo estaba escondido detrás del arbusto.",
            targetId = "scene_solved"
        ),
        // 44 - TEXT_RIDDLE
        LevelDef(
            number = 44,
            category = LevelCategory.TRICK,
            mechanic = PuzzleMechanic.TEXT_INPUT,
            subDynamicTag = "TEXT_RIDDLE",
            prompt = "Tiene ciudades pero no casas, ríos pero no agua, y montañas sin piedras. ¿Qué es?",
            hint = "Cabe doblado en una mochila para guiarte en cualquier viaje.",
            explanation = "Un mapa dibuja el mundo entero sobre papel sin contenerlo de verdad.",
            acceptedAnswers = listOf("mapa", "un mapa", "el mapa", "atlas")
        ),
        // 45 - LONG_PRESS
        LevelDef(
            number = 45,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LONG_PRESS,
            subDynamicTag = "LONG_PRESS",
            prompt = "Mantén el único cuya palabra es palíndroma (se lee igual al revés): OJO, SOL, PAN, MAR.",
            hint = "Deletrea cada nombre empezando desde la última letra.",
            explanation = "O-J-O se lee exactamente igual de atrás hacia adelante.",
            holdDurationMs = 2150L,
            holdTargetEmoji = "👁️",
            decoyHoldEmojis = listOf("☀️", "🍞", "🌊")
        )
    )
}
