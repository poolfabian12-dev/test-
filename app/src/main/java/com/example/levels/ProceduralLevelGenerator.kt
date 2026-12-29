package com.example.levels

import com.example.data.LateralSceneKind
import com.example.data.LevelCategory
import com.example.data.LevelDef
import com.example.data.PuzzleMechanic
import com.example.data.SensorPuzzleKind
import com.example.data.TapItem
import kotlin.random.Random

/**
 * Deterministic HIGH-DIFFICULTY procedural generator (levels 46..2100+).
 * - Rotates continuously across 15 distinct gameplay prototypes so adjacent levels
 *   (and every 2-level pair) NEVER repeat the same mechanic or sub-dynamic.
 * - Combines Brain Test lateral-thinking scenes (drag props, hide off-screen, drag prompt words),
 *   item-combination workbenches, real accelerometer challenges, deductive CIPHER_CODE locks,
 *   SCALE_SUM balances, LIGHTS_MATRIX toggles, 4x5 math MULTI_FIND grids, and hard bosses.
 */
object ProceduralLevelGenerator {

    private val nonBossTags = listOf(
        "LATERAL_SCENE",
        "CIPHER_CODE",
        "COMBINE_ITEMS",
        "DRAG_WORD",
        "DEVICE_SENSOR",
        "SCALE_SUM",
        "TEXT_RIDDLE",
        "LIGHTS_MATRIX",
        "MULTI_FIND",
        "TAP_COUNT",
        "DRAG_REVEAL",
        "MEMORY_FLASH",
        "LONG_PRESS",
        "SORT_TAP",
        "TAP_HIDDEN_WORD"
    )

    private val bossTags = listOf(
        "CIPHER_CODE",
        "LIGHTS_MATRIX",
        "SCALE_SUM",
        "LATERAL_SCENE",
        "MEMORY_FLASH",
        "DRAG_WORD",
        "DEVICE_SENSOR",
        "MC_TRICK"
    )

    private fun bossTagFor(level: Int): String {
        val bossIdx = (level / 10).coerceAtLeast(1)
        return bossTags[(bossIdx - 1) % bossTags.size]
    }

    /**
     * O(1) scheduler guaranteeing:
     * - Within every 9-level decade [d*10+1 .. d*10+9], all 9 tags are strictly distinct.
     * - At every decade boundary (d*10-1, d*10, d*10+1) and distance-2 pairs, neighboring tags differ.
     * - Level 46 never matches Level 44/45 ("TEXT_RIDDLE" / "LONG_PRESS") and Level 47 never matches Level 45.
     * - MC_TRICK appears sparingly (~1/8 bosses + 1 every 4 decades at pos 4).
     */
    private fun dynamicTagFor(levelNumber: Int): String {
        if (levelNumber % 10 == 0) return bossTagFor(levelNumber)

        val decade = levelNumber / 10
        val pos = (levelNumber % 10) - 1 // 0..8
        val poolSize = nonBossTags.size // 15 (coprime with stride 7)

        val slots = MutableList(9) { k -> nonBossTags[(decade * 7 + k) % poolSize] }

        // Prevent slot[0] (decade*10 + 1) from matching preceding boss(decade*10)
        val prevBoss = bossTagFor(decade * 10)
        if (slots[0] == prevBoss) {
            val tmp = slots[0]
            slots[0] = slots[2]
            slots[2] = tmp
        }

        // Prevent slot[8] (decade*10 + 9) from matching upcoming boss((decade+1)*10)
        val nextBoss = bossTagFor((decade + 1) * 10)
        if (slots[8] == nextBoss) {
            val tmp = slots[8]
            slots[8] = slots[6]
            slots[6] = tmp
        }

        // Pseudo-shuffle middle slots (1..7) deterministically so sequence never feels cyclic
        val orderRng = Random(decade * 3571L + 97L)
        for (i in 7 downTo 2) {
            val j = orderRng.nextInt(1, i + 1)
            val tmp = slots[i]
            slots[i] = slots[j]
            slots[j] = tmp
        }

        // Prevent distance-2 match with neighboring bosses: slots[1] != prevBoss and slots[7] != nextBoss
        if (slots[1] == prevBoss) {
            val swapIdx = (2..6).first { slots[it] != prevBoss }
            val tmp = slots[1]
            slots[1] = slots[swapIdx]
            slots[swapIdx] = tmp
        }
        if (slots[7] == nextBoss) {
            val swapIdx = (2..6).first { slots[it] != nextBoss }
            val tmp = slots[7]
            slots[7] = slots[swapIdx]
            slots[swapIdx] = tmp
        }

        // Guard Handcrafted border: level 44 is TEXT_RIDDLE, level 45 is LONG_PRESS
        if (decade == 4) {
            if (slots[5] == "LONG_PRESS" || slots[5] == "TEXT_RIDDLE") {
                val swapIdx = (2..4).first { slots[it] != "LONG_PRESS" && slots[it] != "TEXT_RIDDLE" }
                val tmp = slots[5]
                slots[5] = slots[swapIdx]
                slots[swapIdx] = tmp
            }
            if (slots[6] == "LONG_PRESS") {
                val swapIdx = (2..4).first { slots[it] != "LONG_PRESS" }
                val tmp = slots[6]
                slots[6] = slots[swapIdx]
                slots[swapIdx] = tmp
            }
        }

        // Inject rare tricky series MC (~1 every 4 decades on slot 4) without breaking distinctness
        if (decade % 4 == 1 && pos == 4) {
            return "MC_TRICK"
        }

        return slots[pos]
    }

    private val hiddenWordScenarios = listOf(
        Triple("La verdadera llave del cofre nunca colgó del llavero.", "llave", listOf("Candado" to "🔒", "Gancho" to "🪝", "Clip" to "📎", "Cadena" to "⛓️")),
        Triple("Solo existe una puerta real en todo este pasillo cerrado.", "puerta", listOf("Ventana" to "🪟", "Muro" to "🧱", "Reja" to "🚧", "Llave" to "🗝️")),
        Triple("Quien busca la salida correcta lee hasta el final de la sala.", "salida", listOf("Flecha" to "➡️", "Mapa" to "🗺️", "Brújula" to "🧭", "Linterna" to "🔦")),
        Triple("Ni la corona ni el cetro brillan tanto como la gema del texto.", "gema", listOf("Corona" to "👑", "Moneda" to "🪙", "Anillo" to "💍", "Copa" to "🏆")),
        Triple("Cuando cae la niebla, solo un faro guía a los barcos perdidos.", "faro", listOf("Ancla" to "⚓", "Timón" to "☸️", "Barco" to "⛵", "Vela" to "🕯️")),
        Triple("El viajero olvidó su mapa antes de cruzar el puente antiguo.", "mapa", listOf("Brújula" to "🧭", "Mochila" to "🎒", "Reloj" to "⌚", "Boleto" to "🎫")),
        Triple("Todo acertijo esconde su propia clave dentro de la pregunta.", "clave", listOf("Candado" to "🔐", "Código" to "🔢", "Pinza" to "🗜️", "Nota" to "📝")),
        Triple("No busques oro abajo cuando el tesoro está frente a tus ojos.", "oro", listOf("Plata" to "🥈", "Piedra" to "🪨", "Cofre" to "🧰", "Bolsa" to "💰"))
    )

    private val covers = listOf(
        "☁️" to "Donde flota el agua sin mojar el suelo.",
        "📦" to "Donde suelen guardarse los envíos olvidados.",
        "🪨" to "Debajo de lo más duro y gris del paisaje.",
        "🎩" to "El escondite favorito de un mago clásico.",
        "🌳" to "Bajo la sombra natural de las hojas.",
        "🧺" to "En aquello que se teje para cargar cosas.",
        "🧊" to "Bajo lo más frío que puede derretirse.",
        "🪵" to "Debajo de la madera caída del bosque."
    )

    private val treasures = listOf(
        "🔑" to "la llave",
        "💎" to "la gema",
        "👑" to "la corona",
        "🍀" to "el trébol",
        "🏆" to "el trofeo",
        "⭐" to "la estrella",
        "🧭" to "la brújula"
    )

    private val fakeTreasurePool = listOf("🪙", "🪨", "🕷️", "🦴", "🧻", "🌿", "🍂", "💣", "🥇", "🔩", "🪱", "🕸️")

    private data class DragWordScenario(
        val prompt: String,
        val targetEmoji: String,
        val solvedEmoji: String,
        val wordToken: String,
        val extraWords: List<String>,
        val hardExtraWords: List<String>,
        val decoys: List<Triple<String, String, String>>,
        val hint: String,
        val explanation: String
    )

    private val dragWordScenarios = listOf(
        DragWordScenario(
            prompt = "Este cristal blindado resiste cualquier golpe blando.",
            targetEmoji = "🪟", solvedEmoji = "💥", wordToken = "ROCA",
            extraWords = listOf("ROPA", "ROSA", "ROTA"),
            hardExtraWords = listOf("ROPA", "ROSA", "ROTA", "RODA", "BOCA"),
            decoys = listOf(Triple("s", "Esponja", "🧽"), Triple("f", "Folio", "📄"), Triple("p", "Vaso", "🥛")),
            hint = "Lo suave rebota… solo una palabra pesa de verdad.",
            explanation = "Solo «ROCA» quiebra el cristal."
        ),
        DragWordScenario(
            prompt = "Un cortocircuito eléctrico arde en la caja. ¿Cómo lo dejas en seco?",
            targetEmoji = "⚡", solvedEmoji = "🔌", wordToken = "CERO",
            extraWords = listOf("AGUA", "LEÑA", "AIRE"),
            hardExtraWords = listOf("AGUA", "LEÑA", "AIRE", "HUMO", "RAYO"),
            decoys = listOf(Triple("p", "Cartón", "📦"), Triple("w", "Aceite", "🛢️"), Triple("l", "Abanico", "🪭")),
            hint = "Ni líquidos ni viento sirven aquí: piensa en el valor que significa apagado.",
            explanation = "Cortar a «CERO» detiene el riesgo eléctrico."
        ),
        DragWordScenario(
            prompt = "El hielo no se derrite ni con viento ni con sombra.",
            targetEmoji = "🧊", solvedEmoji = "💧", wordToken = "SOL",
            extraWords = listOf("SAL", "SON", "SUR"),
            hardExtraWords = listOf("SAL", "SON", "SUR", "SOY", "COL"),
            decoys = listOf(Triple("n", "Nieve", "❄️"), Triple("v", "Viento", "🌬️"), Triple("m", "Luna", "🌙")),
            hint = "Busca el astro breve que hace sudar al verano.",
            explanation = "El calor del «SOL» derrite el hielo."
        ),
        DragWordScenario(
            prompt = "Tiene dientes, no muerde y nadie la trajo al candado.",
            targetEmoji = "🔒", solvedEmoji = "🔓", wordToken = "LLAVE",
            extraWords = listOf("PEINE", "CLAVO", "CABLE"),
            hardExtraWords = listOf("PEINE", "CLAVO", "CABLE", "PLUMA", "NAVE"),
            decoys = listOf(Triple("b", "Peine", "🪮"), Triple("f", "Sierra", "🪚"), Triple("k", "Clip", "📎")),
            hint = "Esas herramientas despistan; sus dientes giran cerraduras.",
            explanation = "Solo «LLAVE» abre el mecanismo."
        ),
        DragWordScenario(
            prompt = "Nada blando revienta este globo. ¿Qué inicial basta?",
            targetEmoji = "🎈", solvedEmoji = "💥", wordToken = "P",
            extraWords = listOf("O", "S", "L"),
            hardExtraWords = listOf("O", "S", "L", "M", "B", "D"),
            decoys = listOf(Triple("s", "Lana", "🧶"), Triple("c", "Espuma", "🫧"), Triple("h", "Vapor", "💨")),
            hint = "Con una sola letra basta: la que encabeza todo lo que pincha.",
            explanation = "La «P» pinchó el globo cuando nada más pudo."
        ),
        DragWordScenario(
            prompt = "Ni los cubiertos ni la servilleta rompen el lazo del regalo.",
            targetEmoji = "🎁", solvedEmoji = "🎉", wordToken = "TIJERA",
            extraWords = listOf("PLATO", "HORNO", "VASO"),
            hardExtraWords = listOf("PLATO", "HORNO", "VASO", "SILLA", "TELA"),
            decoys = listOf(Triple("s", "Tenedor", "🍴"), Triple("b", "Taza", "☕"), Triple("c", "Servilleta", "🧻")),
            hint = "Dos hojas que se cruzan sin pertenecer a un árbol.",
            explanation = "Solo «TIJERA» corta la cinta."
        ),
        DragWordScenario(
            prompt = "¿Qué palabra de 3 letras ahuyenta a la criatura nocturna?",
            targetEmoji = "🧛", solvedEmoji = "💨", wordToken = "AJO",
            extraWords = listOf("OJO", "ORO", "SAL"),
            hardExtraWords = listOf("OJO", "ORO", "SAL", "PAN", "ALA"),
            decoys = listOf(Triple("d", "Anillo", "💍"), Triple("p", "Queso", "🧀"), Triple("b", "Pan", "🍞")),
            hint = "Un condimento diminuto que las leyendas nunca perdonan.",
            explanation = "El «AJO» siempre espanta vampiros."
        ),
        DragWordScenario(
            prompt = "Solo lo que entra en la oscuridad la destruye sin tocarla.",
            targetEmoji = "🌑", solvedEmoji = "💡", wordToken = "LUZ",
            extraWords = listOf("ECO", "VOZ", "PAZ"),
            hardExtraWords = listOf("ECO", "VOZ", "PAZ", "MAR", "SUR"),
            decoys = listOf(Triple("h", "Gafas", "🕶️"), Triple("s", "Gorro", "🎩"), Triple("r", "Piedra", "🪨")),
            hint = "No pesa ni hace ruido, pero ninguna sombra sobrevive ante ella.",
            explanation = "Solo la «LUZ» vence a la oscuridad."
        ),
        DragWordScenario(
            prompt = "El metal oxidado no gira con aceite ni golpes. ¿Qué lo disuelve?",
            targetEmoji = "🔩", solvedEmoji = "✨", wordToken = "LIMÓN",
            extraWords = listOf("JABÓN", "MELÓN", "CAJÓN"),
            hardExtraWords = listOf("JABÓN", "MELÓN", "CAJÓN", "TALÓN", "BOTÓN"),
            decoys = listOf(Triple("g", "Lana", "🧶"), Triple("t", "Vaso", "🥛"), Triple("h", "Pluma", "🪶")),
            hint = "Un ácido cítrico amarillo que limpia el óxido sin esfuerzo.",
            explanation = "El ácido del «LIMÓN» suelta el óxido mejor que las trampas."
        ),
        DragWordScenario(
            prompt = "Un grano duro explota cien veces si le das el estímulo exacto.",
            targetEmoji = "🌽", solvedEmoji = "🍿", wordToken = "CALOR",
            extraWords = listOf("COLOR", "VALOR", "DOLOR"),
            hardExtraWords = listOf("COLOR", "VALOR", "DOLOR", "OLOR", "SUDOR"),
            decoys = listOf(Triple("i", "Hielo", "🧊"), Triple("r", "Lluvia", "🌧️"), Triple("s", "Sal", "🧂")),
            hint = "Energía térmica capaz de hervir el agua dentro del grano.",
            explanation = "El «CALOR» convierte el maíz en palomitas."
        ),
        DragWordScenario(
            prompt = "De todos estos, solo uno se hunde debajo del agua por mayor densidad.",
            targetEmoji = "🫙", solvedEmoji = "🍯", wordToken = "MIEL",
            extraWords = listOf("HIEL", "PIEL", "FIEL"),
            hardExtraWords = listOf("HIEL", "PIEL", "FIEL", "RIEL", "CIEN"),
            decoys = listOf(Triple("o", "Aceite", "🧴"), Triple("l", "Hoja", "🍃"), Triple("f", "Espuma", "🫧")),
            hint = "Líquido dorado, espeso y más denso que el agua.",
            explanation = "La «MIEL» se va directo al fondo del agua."
        ),
        DragWordScenario(
            prompt = "El barco queda inmóvil sin viento; ¿qué lo fija al fondo marino?",
            targetEmoji = "⛵", solvedEmoji = "⚓", wordToken = "ANCLA",
            extraWords = listOf("ALAS", "VELA", "OLAS"),
            hardExtraWords = listOf("ALAS", "VELA", "OLAS", "LONA", "REMO"),
            decoys = listOf(Triple("r", "Remo", "🚣"), Triple("f", "Red", "🥅"), Triple("c", "Cuerda", "🪢")),
            hint = "Pesa toneladas y se hunde para sujetar el navío.",
            explanation = "Solo el «ANCLA» detiene el barco contra la corriente."
        ),
        DragWordScenario(
            prompt = "La puerta del cohete espacial sella al vacío. ¿Qué falta para despegar?",
            targetEmoji = "🚀", solvedEmoji = "🔥", wordToken = "CHISPA",
            extraWords = listOf("CHISTE", "CHICLE", "CHAPA"),
            hardExtraWords = listOf("CHISTE", "CHICLE", "CHAPA", "CHARLA", "CHIVA"),
            decoys = listOf(Triple("w", "Agua", "💧"), Triple("n", "Nieve", "❄️"), Triple("s", "Sombra", "🌑")),
            hint = "Basta un destello diminuto para encender el combustible.",
            explanation = "La «CHISPA» inicia la ignición del motor."
        ),
        DragWordScenario(
            prompt = "Esta brújula gira loca sin rumbo. ¿Qué fenómeno natural la guía?",
            targetEmoji = "🧭", solvedEmoji = "🧲", wordToken = "IMÁN",
            extraWords = listOf("IMAN", "IMPAR", "IGUAL"),
            hardExtraWords = listOf("IMPAR", "IGUAL", "INMÓVIL", "IMAGEN", "INDIO"),
            decoys = listOf(Triple("p", "Reloj", "⌚"), Triple("b", "Mapa", "🗺️"), Triple("g", "Goma", "🧽")),
            hint = "Atrae al hierro sin necesidad de tocarlo.",
            explanation = "Un «IMÁN» alinea la aguja magnética."
        ),
        DragWordScenario(
            prompt = "En el tablero de ajedrez nadie sobrevive si cae su pieza vital.",
            targetEmoji = "♟️", solvedEmoji = "👑", wordToken = "REY",
            extraWords = listOf("LEY", "RED", "RES"),
            hardExtraWords = listOf("LEY", "RED", "RES", "MES", "PIE"),
            decoys = listOf(Triple("d", "Dado", "🎲"), Triple("c", "Carta", "🃏"), Triple("t", "Ficha", "🪙")),
            hint = "Solo da un paso por turno, pero si queda en jaque mate termina la partida.",
            explanation = "El «REY» decide el final de la partida."
        ),
        DragWordScenario(
            prompt = "La música del estudio está muda; ¿qué falta en la partitura?",
            targetEmoji = "🎼", solvedEmoji = "🎶", wordToken = "NOTA",
            extraWords = listOf("BOTA", "GOTA", "ROTA"),
            hardExtraWords = listOf("BOTA", "GOTA", "ROTA", "MOTA", "COTA"),
            decoys = listOf(Triple("s", "Silbato", "📣"), Triple("p", "Pincel", "🖌️"), Triple("t", "Tiza", "🖍️")),
            hint = "Cada punto negro en el pentagrama representa un sonido.",
            explanation = "Sin «NOTA» la partitura permanece en silencio."
        ),
        DragWordScenario(
            prompt = "El espejo no muestra nada en la cueva cerrada. ¿Qué falta?",
            targetEmoji = "🪞", solvedEmoji = "✨", wordToken = "REFLEJO",
            extraWords = listOf("RELEVO", "RELATO", "REMEDO"),
            hardExtraWords = listOf("RELEVO", "RELATO", "REMEDO", "REGALO", "RECETA"),
            decoys = listOf(Triple("t", "Toalla", "🧻"), Triple("b", "Brocha", "🧹"), Triple("k", "Tinta", "🖋️")),
            hint = "Lo que rebota sobre un cristal pulido cuando hay claridad.",
            explanation = "Un espejo vive de su «REFLEJO»."
        ),
        DragWordScenario(
            prompt = "Una planta marchita en maceta seca solo revive con un elemento.",
            targetEmoji = "🪴", solvedEmoji = "🌸", wordToken = "AGUA",
            extraWords = listOf("ALMA", "ALBA", "ARMA"),
            hardExtraWords = listOf("ALMA", "ALBA", "ARMA", "ASPA", "AURA"),
            decoys = listOf(Triple("r", "Arena", "🏖️"), Triple("s", "Sal", "🧂"), Triple("g", "Grava", "🪨")),
            hint = "H₂O en estado líquido.",
            explanation = "Solo el «AGUA» devuelve la vida a la raíz."
        )
    )

    private val memoryPalette6 = listOf(
        TapItem("m0", "Sol", "☀️"),
        TapItem("m1", "Rayo", "⚡"),
        TapItem("m2", "Fuego", "🔥"),
        TapItem("m3", "Olas", "🌊"),
        TapItem("m4", "Hoja", "🍃"),
        TapItem("m5", "Luna", "🌙")
    )

    private val memoryPalette9 = listOf(
        TapItem("m0", "Sol", "☀️"),
        TapItem("m1", "Rayo", "⚡"),
        TapItem("m2", "Fuego", "🔥"),
        TapItem("m3", "Olas", "🌊"),
        TapItem("m4", "Hoja", "🍃"),
        TapItem("m5", "Luna", "🌙"),
        TapItem("m6", "Gema", "💎"),
        TapItem("m7", "Astro", "⭐"),
        TapItem("m8", "Nube", "☁️")
    )

    private data class HoldRiddle(
        val prompt: String,
        val correctEmoji: String,
        val decoys: List<String>,
        val hint: String,
        val explanation: String
    )

    private val holdRiddles = listOf(
        HoldRiddle(
            prompt = "Mantén el único que NO tiene agujas ni engranajes, pero mide el tiempo.",
            correctEmoji = "⏳", decoys = listOf("⏰", "⌚", "🕰️"),
            hint = "Su secreto depende solo de granos que caen por gravedad.",
            explanation = "Los demás son relojes con agujas o circuitos."
        ),
        HoldRiddle(
            prompt = "Solo uno de estos cuatro es un reptil que pone huevos.",
            correctEmoji = "🐢", decoys = listOf("🐶", "🐱", "🐳"),
            hint = "Descarta a todos los que alimentan a sus crías con leche.",
            explanation = "Perro, gato y ballena son mamíferos."
        ),
        HoldRiddle(
            prompt = "Mantén el único objeto cuya palabra se lee igual al derecho y al revés.",
            correctEmoji = "👁️", decoys = listOf("☀️", "🍞", "🌊"),
            hint = "Deletrea cada nombre en silencio empezando por su última letra.",
            explanation = "O-J-O se lee igual en ambos sentidos."
        ),
        HoldRiddle(
            prompt = "Sostén el único que flota naturalmente en el agua.",
            correctEmoji = "🪵", decoys = listOf("🪨", "🪙", "⚓"),
            hint = "Antes de hundirse el metal o la piedra, lo vegetal siempre sube.",
            explanation = "La madera es menos densa que el agua."
        ),
        HoldRiddle(
            prompt = "Mantén el planeta más caliente del sistema solar.",
            correctEmoji = "🟡", decoys = listOf("🔴", "🌍", "🔵"),
            hint = "La cercanía al Sol engaña; una atmósfera densa atrapa mucho más calor.",
            explanation = "El efecto invernadero extremo hace a Venus el más caliente."
        ),
        HoldRiddle(
            prompt = "Mantén el único símbolo que NO pertenece a la brújula geográfica.",
            correctEmoji = "🕰️", decoys = listOf("🧭", "🗺️", "📍"),
            hint = "Tres orientan en el espacio; solo uno mide las horas.",
            explanation = "El reloj mide el tiempo, no la orientación."
        ),
        HoldRiddle(
            prompt = "Sostén al único insecto polinizador que produce miel.",
            correctEmoji = "🐝", decoys = listOf("🐜", "🕷️", "🦟"),
            hint = "Vive en colmenas y visita flores.",
            explanation = "Solo la abeja elabora miel."
        ),
        HoldRiddle(
            prompt = "Mantén el único mamífero capaz de sostener vuelo verdadero.",
            correctEmoji = "🦇", decoys = listOf("🦅", "🦉", "🐧"),
            hint = "Las aves tienen plumas; busca al que tiene alas de membrana y pelo.",
            explanation = "El murciélago es el único mamífero volador."
        ),
        HoldRiddle(
            prompt = "Sostén al único animal de estos cuatro que NO tiene huesos internos.",
            correctEmoji = "🐙", decoys = listOf("🐟", "🐸", "🐍"),
            hint = "Es un invertebrado marino con ocho tentáculos.",
            explanation = "El pulpo carece de esqueleto óseo."
        ),
        HoldRiddle(
            prompt = "Mantén el único instrumento que suena por cuerdas frotadas o pulsadas, no por viento.",
            correctEmoji = "🎸", decoys = listOf("🎺", "🎷", "🪈"),
            hint = "Tres necesitan aliento; uno vibra en sus cuerdas.",
            explanation = "La guitarra es cordófono; los demás son de viento."
        ),
        HoldRiddle(
            prompt = "Mantén presionada la única fruta cítrica de las cuatro.",
            correctEmoji = "🍋", decoys = listOf("🍎", "🍌", "🍇"),
            hint = "Es ácida, amarilla y rica en vitamina C.",
            explanation = "El limón pertenece a los cítricos."
        ),
        HoldRiddle(
            prompt = "Mantén el único cuerpo celeste que brilla con luz propia.",
            correctEmoji = "☀️", decoys = listOf("🌙", "🌍", "🪐"),
            hint = "Los planetas y satélites solo reflejan luz ajena.",
            explanation = "El Sol es una estrella; los demás reflejan su luz."
        ),
        HoldRiddle(
            prompt = "Sostén el único objeto cuyo nombre empieza y termina con la misma letra (ESPADA, RELOJ, RADAR, LIBRO).",
            correctEmoji = "📡", decoys = listOf("⚔️", "⌚", "📘"),
            hint = "R-A-D-A-R: verifica sus extremos.",
            explanation = "RADAR empieza y termina con R (y es palíndromo)."
        ),
        HoldRiddle(
            prompt = "Mantén la única herramienta diseñada para medir ángulos exactos o rectos, no temperatura ni peso.",
            correctEmoji = "📐", decoys = listOf("🌡️", "⚖️", "⏱️"),
            hint = "La usan arquitectos y dibujantes técnicos.",
            explanation = "La escuadra mide geometría y ángulos."
        )
    )

    private data class TextRiddle(
        val prompt: String,
        val answers: List<String>,
        val hint: String,
        val explanation: String
    )

    private val textRiddles = listOf(
        TextRiddle(
            "Cuanto más grande es, menos puedes ver. ¿Qué es?",
            listOf("oscuridad", "la oscuridad", "tiniebla", "tinieblas"),
            "Aparece en el instante en que apagas toda luz.",
            "La oscuridad impide ver cuanto más densa es."
        ),
        TextRiddle(
            "Es tan frágil que basta pronunciar su nombre para romperlo. ¿Qué es?",
            listOf("silencio", "el silencio"),
            "Para conservarlo debes mantener los labios cerrados.",
            "Al decir «silencio» lo rompes de inmediato."
        ),
        TextRiddle(
            "Tiene ciudades pero no casas, montañas sin piedras y agua sin peces. ¿Qué es?",
            listOf("mapa", "un mapa", "el mapa", "atlas"),
            "Cabe doblado en una mochila para orientarte.",
            "Un mapa dibuja todo sobre papel."
        ),
        TextRiddle(
            "Siempre corre pero nunca camina; tiene boca pero nunca habla; tiene lecho y nunca duerme. ¿Qué es?",
            listOf("rio", "el rio", "un rio"),
            "Fluye desde las montañas hasta desembocar en el mar.",
            "Un río tiene cauce, lecho y desembocadura."
        ),
        TextRiddle(
            "¿Qué palabra de 4 letras se vuelve más corta cuando le añades dos letras?",
            listOf("corto", "corta"),
            "El chiste es literal sobre el propio adjetivo.",
            "La palabra «corto» al sumarle «-er» o pensarla como «más corta»… ¡«corta» es literalmente corta!"
        ),
        TextRiddle(
            "Te pertenece solo a ti, pero los demás lo usan muchísimo más que tú. ¿Qué es?",
            listOf("nombre", "tu nombre", "mi nombre", "el nombre"),
            "Cada vez que alguien te llama lo pronuncia.",
            "Tu nombre lo dicen otros más que tú mismo."
        ),
        TextRiddle(
            "Cuanto más quitas de él, más grande se vuelve. ¿Qué es?",
            listOf("agujero", "un agujero", "hoyo", "un hoyo", "hueco", "un hueco"),
            "Imagina cavar en la tierra con una pala.",
            "Un agujero crece cada vez que sacas tierra."
        ),
        TextRiddle(
            "Tiene cuello pero no cabeza; tiene dos brazos pero ninguna mano. ¿Qué es?",
            listOf("camisa", "una camisa", "la camisa", "playera", "sueter", "chaqueta"),
            "La vistes cada mañana.",
            "Una camisa tiene cuello y mangas, sin cabeza ni manos."
        ),
        TextRiddle(
            "Sube cuando baja la lluvia. ¿Qué es?",
            listOf("paraguas", "el paraguas", "un paraguas", "sombrilla"),
            "Lo abres justo al salir a la calle bajo tormenta.",
            "Cuando llueve, levantas el paraguas."
        ),
        TextRiddle(
            "¿Qué tiene muchas llaves pero no puede abrir ni una sola puerta?",
            listOf("piano", "el piano", "un piano", "teclado"),
            "Sus teclas se parecen en inglés a llaves, pero hace música.",
            "Un piano tiene decenas de teclas y ninguna abre puertas."
        ),
        TextRiddle(
            "¿Qué pasa por ciudades y campos pero jamás se mueve de su sitio?",
            listOf("camino", "el camino", "carretera", "la carretera", "calle", "sendero"),
            "Los autos circulan sobre él mientras él sigue quieto.",
            "El camino cruza pueblos permaneciendo en el suelo."
        ),
        TextRiddle(
            "Soy ligero como una pluma, pero ni la persona más fuerte puede sostenerme más de unos minutos. ¿Qué soy?",
            listOf("respiracion", "la respiracion", "aliento", "el aliento", "aire"),
            "Intenta aguantar sin inhalar ni exhalar.",
            "Aguantar la respiración dura apenas unos minutos."
        ),
        TextRiddle(
            "Si me das de comer vivo, pero si me das agua muero. ¿Qué soy?",
            listOf("fuego", "el fuego", "llama", "una llama"),
            "Consume madera o papel y se apaga al mojarlo.",
            "El fuego se alimenta de combustible y muere con agua."
        ),
        TextRiddle(
            "Tiene agujas pero nunca cose, y marca tu ritmo sin moverse del muro. ¿Qué es?",
            listOf("reloj", "el reloj", "un reloj"),
            "Sus manecillas giran sin hilo.",
            "El reloj tiene agujas horarias."
        ),
        TextRiddle(
            "Blanco por fuera, amarillo por dentro; para usarlo hay que romperlo antes. ¿Qué es?",
            listOf("huevo", "el huevo", "un huevo"),
            "Nace en el gallinero y termina en la sartén.",
            "El huevo debe romperse para cocinarse."
        ),
        TextRiddle(
            "¿Qué mes del año tiene 28 días como mínimo en cualquier año?",
            listOf("todos", "los 12", "12", "doce"),
            "No pienses solo en el mes más corto del calendario.",
            "Todos los 12 meses alcanzan el día 28."
        ),
        TextRiddle(
            "¿Cuántos lados tiene un círculo por dentro y por fuera sumados?",
            listOf("2", "dos"),
            "No tiene esquinas ni rectas, pero sí dos caras respecto a su borde.",
            "Tiene dos lados: el interior y el exterior."
        ),
        TextRiddle(
            "Tiene dientes pero no boca, y ordena cabellos sin morder. ¿Qué es?",
            listOf("peine", "el peine", "un peine"),
            "Lo encuentras junto al espejo del baño.",
            "El peine tiene púas llamadas dientes."
        ),
        TextRiddle(
            "¿Qué va delante de nosotros toda la vida pero jamás podemos alcanzar ni ver?",
            listOf("futuro", "el futuro", "manana"),
            "Ocurre justo después de este segundo.",
            "El futuro siempre va un paso adelante."
        ),
        TextRiddle(
            "¿Qué rompe la luz apenas aparece detrás de ti bajo el sol?",
            listOf("sombra", "la sombra", "tu sombra", "mi sombra"),
            "Te imita en el suelo sin hacer ruido.",
            "Tu sombra nace al bloquear la luz."
        )
    )

    private val scalePool = listOf(
        "2²" to 4, "√25" to 5, "√36" to 6, "√49" to 7, "2³" to 8,
        "IX" to 9, "√100" to 10, "XI" to 11, "XII" to 12, "XIII" to 13,
        "XIV" to 14, "3 × 5" to 15, "4²" to 16, "XVII" to 17, "2 × 9" to 18,
        "XIX" to 19, "XXI" to 21, "XXIV" to 24, "5²" to 25, "3³" to 27
    )

    private val romanLookup = listOf(
        "III" to 3, "IV" to 4, "VI" to 6, "IX" to 9, "XI" to 11,
        "XIV" to 14, "XVI" to 16, "XIX" to 19, "XXI" to 21, "XXIV" to 24, "XXIX" to 29
    )

    fun generate(levelNumber: Int): LevelDef {
        val rng = Random(levelNumber * 7919L + 42L)
        val isExtreme = levelNumber > 60
        val tier = (levelNumber / 40).coerceAtMost(10)
        val isBoss = levelNumber % 10 == 0
        val tag = dynamicTagFor(levelNumber)

        val levelDef = when (tag) {
            "LATERAL_SCENE" -> generateLateralScene(levelNumber, rng, isBoss)
            "CIPHER_CODE" -> generateCipherCode(levelNumber, rng, tier, isExtreme, isBoss)
            "COMBINE_ITEMS" -> generateCombineItems(levelNumber, rng)
            "DRAG_WORD" -> generateDragWordToTarget(levelNumber, rng, isExtreme, isBoss)
            "DEVICE_SENSOR" -> generateDeviceSensor(levelNumber, rng)
            "SCALE_SUM" -> generateScaleSum(levelNumber, rng, isExtreme, isBoss)
            "TEXT_RIDDLE" -> generateTextRiddle(levelNumber, rng)
            "LIGHTS_MATRIX" -> generateLightsMatrix(levelNumber, rng, tier, isExtreme, isBoss)
            "MULTI_FIND" -> generateMultiFind(levelNumber, rng, isExtreme)
            "TAP_COUNT" -> generateExactTapCount(levelNumber, rng, tier, isExtreme)
            "DRAG_REVEAL" -> generateDragReveal(levelNumber, rng, isExtreme)
            "MEMORY_FLASH" -> generateMemoryFlash(levelNumber, rng, tier, isExtreme, isBoss)
            "LONG_PRESS" -> generateLongPress(levelNumber, rng, tier, isExtreme)
            "SORT_TAP" -> generateHardSortTap(levelNumber, rng, tier, isExtreme)
            "TAP_HIDDEN_WORD" -> generateTapHiddenWord(levelNumber, rng)
            else -> if (isBoss) {
                generateBossHierarchyChoice(levelNumber, rng, tier, isExtreme)
            } else {
                generateTrickySeriesChoice(levelNumber, rng, tier, isExtreme)
            }
        }

        return levelDef.copy(
            subDynamicTag = tag,
            category = if (isBoss) LevelCategory.BOSS else levelDef.category,
            prompt = if (isBoss && !levelDef.prompt.startsWith("👑")) "👑 ¡JEFE! ${levelDef.prompt}" else levelDef.prompt
        )
    }

    private fun countDigitMatches(secret: IntArray, guess: IntArray): Pair<Int, Int> {
        var exact = 0
        val secUsed = BooleanArray(3)
        val guessUsed = BooleanArray(3)
        for (i in 0 until 3) {
            if (secret[i] == guess[i]) {
                exact++
                secUsed[i] = true
                guessUsed[i] = true
            }
        }
        var misplaced = 0
        for (i in 0 until 3) {
            if (guessUsed[i]) continue
            for (j in 0 until 3) {
                if (!secUsed[j] && guess[i] == secret[j]) {
                    misplaced++
                    secUsed[j] = true
                    break
                }
            }
        }
        return exact to misplaced
    }

    private fun formatClueLabel(exact: Int, misplaced: Int): String = when {
        exact == 0 && misplaced == 0 -> "Ningún dígito pertenece a la clave"
        exact > 0 && misplaced == 0 -> "$exact ${if (exact == 1) "dígito correcto y en su lugar" else "dígitos correctos y en su lugar"}"
        exact == 0 && misplaced > 0 -> "$misplaced ${if (misplaced == 1) "dígito correcto en lugar incorrecto" else "dígitos correctos en lugar incorrecto"}"
        else -> "$exact en su lugar y $misplaced en lugar incorrecto"
    }

    private fun hasUniqueThreeDigitSolution(clues: List<Pair<IntArray, Pair<Int, Int>>>): Boolean {
        var solutions = 0
        val cand = IntArray(3)
        for (d0 in 0..9) {
            cand[0] = d0
            for (d1 in 0..9) {
                cand[1] = d1
                for (d2 in 0..9) {
                    cand[2] = d2
                    var ok = true
                    for ((g, expected) in clues) {
                        if (countDigitMatches(cand, g) != expected) {
                            ok = false
                            break
                        }
                    }
                    if (ok) {
                        solutions++
                        if (solutions > 1) return false
                    }
                }
            }
        }
        return solutions == 1
    }

    private fun generateCipherCode(level: Int, rng: Random, tier: Int, isExtreme: Boolean, isBoss: Boolean): LevelDef {
        val digits = (0..9).shuffled(rng)
        val s0 = digits[0]
        val s1 = digits[1]
        val s2 = digits[2]
        val u0 = digits[3]
        val u1 = digits[4]
        val u2 = digits[5]
        val u3 = digits[6]
        val secretStr = "$s0$s1$s2"

        // Hard mode (without a free "Ninguno" clue) for Boss & Extreme tiers; verify uniqueness over 000..999
        val rawClues = if ((isExtreme || isBoss) && tier >= 2) {
            val hardSet = listOf(
                intArrayOf(s0, u0, u1) to (1 to 0),
                intArrayOf(u0, s0, s2) to (0 to 2),
                intArrayOf(s2, s1, u2) to (1 to 1),
                intArrayOf(u1, u2, s0) to (0 to 1)
            )
            val secArr = intArrayOf(s0, s1, s2)
            val exactCounts = hardSet.map { it.first to countDigitMatches(secArr, it.first) }
            if (hasUniqueThreeDigitSolution(exactCounts)) {
                exactCounts
            } else {
                listOf(
                    intArrayOf(s0, u0, u1) to (1 to 0),
                    intArrayOf(u2, s1, u0) to (1 to 0),
                    intArrayOf(s2, u1, u2) to (0 to 1),
                    intArrayOf(u0, u1, u2) to (0 to 0)
                )
            }
        } else {
            val modeVariant = rng.nextInt(3)
            when (modeVariant) {
                0 -> listOf(
                    intArrayOf(s0, u0, u1) to (1 to 0),
                    intArrayOf(u2, s1, u0) to (1 to 0),
                    intArrayOf(s2, u1, u2) to (0 to 1),
                    intArrayOf(u0, u1, u2) to (0 to 0)
                )
                1 -> listOf(
                    intArrayOf(u3, s1, u0) to (1 to 0),
                    intArrayOf(s2, u1, s0) to (0 to 2),
                    intArrayOf(u0, u2, s0) to (0 to 1),
                    intArrayOf(u1, u2, u3) to (0 to 0)
                )
                else -> listOf(
                    intArrayOf(u0, u1, s2) to (1 to 0),
                    intArrayOf(s1, u0, u2) to (0 to 1),
                    intArrayOf(u1, s0, s1) to (0 to 2),
                    intArrayOf(u0, u1, u2) to (0 to 0)
                )
            }
        }

        // Safety verify uniqueness (if variant 1 or 2 has edge case, fall back to guaranteed mode 0)
        val secArr = intArrayOf(s0, s1, s2)
        val checkedClues = rawClues.map { it.first to countDigitMatches(secArr, it.first) }
        val finalClues = if (hasUniqueThreeDigitSolution(checkedClues)) {
            checkedClues
        } else {
            listOf(
                intArrayOf(s0, u0, u1) to (1 to 0),
                intArrayOf(u2, s1, u0) to (1 to 0),
                intArrayOf(s2, u1, u2) to (0 to 1),
                intArrayOf(u0, u1, u2) to (0 to 0)
            )
        }

        val displayClues = finalClues.shuffled(rng).map { (arr, score) ->
            arr.joinToString("") to formatClueLabel(score.first, score.second)
        }

        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.CIPHER_CODE,
            prompt = "Descifra el código de 3 dígitos usando pura deducción.",
            hint = "Cruza los dígitos que cambian de lugar frente a los que se descartan.",
            explanation = "Combinando las 4 pistas lógicas solo encaja el código $secretStr.",
            acceptedAnswers = listOf(secretStr),
            cipherLength = 3,
            cipherClues = displayClues
        )
    }

    private fun generateScaleSum(level: Int, rng: Random, isExtreme: Boolean, isBoss: Boolean): LevelDef {
        val count = if (isExtreme || isBoss) 8 else 6
        val picked = scalePool.shuffled(rng).take(count)
        val pickHowMany = if (count == 8) rng.nextInt(3, 5) else 3
        val solutionCards = picked.shuffled(rng).take(pickHowMany)
        val target = solutionCards.sumOf { it.second }

        val items = picked.mapIndexed { idx, (lbl, _) -> TapItem("sc_$idx", lbl) }
        val valuesMap = picked.mapIndexed { idx, (_, value) -> "sc_$idx" to value }.toMap()
        val solExplanation = solutionCards.joinToString(" + ") { "${it.first}(${it.second})" }

        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SCALE_SUM,
            prompt = "Equilibra la balanza eligiendo las cartas que suman $target exactamente.",
            hint = "Convierte romanos, potencias y raíces a enteros antes de probar sumas.",
            explanation = "$solExplanation = $target.",
            acceptedAnswers = listOf("BALANZA_OK"),
            targetSumValue = target,
            scaleValues = valuesMap,
            items = items
        )
    }

    private fun generateLightsMatrix(level: Int, rng: Random, tier: Int, isExtreme: Boolean, isBoss: Boolean): LevelDef {
        val gridSize = 3
        val allLitMask = (1 shl (gridSize * gridSize)) - 1
        val steps = when {
            isBoss && isExtreme -> 5
            isBoss || isExtreme -> rng.nextInt(4, 6)
            else -> rng.nextInt(3, 5)
        }
        val solutionCells = (0 until 9).shuffled(rng).take(steps)
        var initialMask = allLitMask
        for (cell in solutionCells) {
            val r = cell / gridSize
            val c = cell % gridSize
            val coords = listOf(r to c, r - 1 to c, r + 1 to c, r to c - 1, r to c + 1)
            for ((nr, nc) in coords) {
                if (nr in 0 until gridSize && nc in 0 until gridSize) {
                    initialMask = initialMask xor (1 shl (nr * gridSize + nc))
                }
            }
        }
        val maxMoves = steps + if (isExtreme || isBoss) 2 else 3

        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LIGHTS_MATRIX,
            prompt = "Enciende TODAS las luces del tablero en máximo $maxMoves movimientos.",
            hint = "Cada toque invierte su cruz; tocar dos veces el mismo punto anula su efecto.",
            explanation = "Bastaban $steps toques distintos para iluminar las 9 celdas.",
            lightsInitialMask = initialMask,
            lightsGridSize = gridSize,
            lightsMaxMoves = maxMoves
        )
    }

    private fun generateMultiFind(level: Int, rng: Random, isExtreme: Boolean): LevelDef {
        val mode = rng.nextInt(2)
        return when (mode) {
            0 -> {
                val primesPool = listOf(11, 13, 17, 19, 23, 29, 31, 37, 41, 43, 47, 53, 59, 61, 67, 71, 73, 79, 83, 89, 97)
                val trickyComposites = listOf(1, 9, 15, 21, 25, 27, 33, 35, 39, 45, 49, 51, 55, 57, 63, 65, 69, 75, 77, 81, 85, 87, 91, 93, 95, 99)
                val targetCount = if (isExtreme) 5 else 4
                val chosenPrimes = primesPool.shuffled(rng).take(targetCount)
                val chosenDecoys = trickyComposites.shuffled(rng).take(20 - targetCount)
                val combined = (chosenPrimes.map { it to true } + chosenDecoys.map { it to false }).shuffled(rng)
                val targetIds = combined.mapIndexedNotNull { idx, (num, isTarget) ->
                    if (isTarget) "mf_${idx}_$num" else null
                }
                LevelDef(
                    number = level,
                    category = LevelCategory.LOGIC,
                    mechanic = PuzzleMechanic.MULTI_FIND,
                    prompt = "Toca los $targetCount números PRIMOS del tablero sin cometer ni un fallo.",
                    hint = "El 1 no es primo, y muchos impares como 51, 57 o 91 tienen divisor oculto.",
                    explanation = "Los únicos primos eran: ${chosenPrimes.sorted().joinToString(", ")}.",
                    gridColumns = 4,
                    multiFindTargetIds = targetIds.toSet(),
                    expectedOrderIds = targetIds.sorted(),
                    items = combined.mapIndexed { idx, (num, _) -> TapItem("mf_${idx}_$num", num.toString()) }
                )
            }
            else -> {
                val factor = listOf(6, 7, 8, 9)[rng.nextInt(4)]
                val targetCount = if (isExtreme) 5 else 4
                val mults = (2..14).map { it * factor }.shuffled(rng).take(targetCount)
                val nonMults = (12..98).filter { it % factor != 0 }.shuffled(rng).take(20 - targetCount)
                val combined = (mults.map { it to true } + nonMults.map { it to false }).shuffled(rng)
                val targetIds = combined.mapIndexedNotNull { idx, (num, isTarget) ->
                    if (isTarget) "mf_${idx}_$num" else null
                }
                LevelDef(
                    number = level,
                    category = LevelCategory.LOGIC,
                    mechanic = PuzzleMechanic.MULTI_FIND,
                    prompt = "Encuentra los $targetCount múltiplos exactos de $factor sin equivocarte.",
                    hint = "Divide mentalmente cada candidato por $factor antes de pulsar.",
                    explanation = "Los múltiplos exactos de $factor eran: ${mults.sorted().joinToString(", ")}.",
                    gridColumns = 4,
                    multiFindTargetIds = targetIds.toSet(),
                    expectedOrderIds = targetIds.sorted(),
                    items = combined.mapIndexed { idx, (num, _) -> TapItem("mf_${idx}_$num", num.toString()) }
                )
            }
        }
    }

    private fun generateTextRiddle(level: Int, rng: Random): LevelDef {
        val r = textRiddles[rng.nextInt(textRiddles.size)]
        return LevelDef(
            number = level,
            category = LevelCategory.WORDS,
            mechanic = PuzzleMechanic.TEXT_INPUT,
            prompt = r.prompt,
            hint = r.hint,
            explanation = r.explanation,
            acceptedAnswers = r.answers
        )
    }

    private fun generateTapHiddenWord(level: Int, rng: Random): LevelDef {
        val (prompt, secretWord, decoys) = hiddenWordScenarios[rng.nextInt(hiddenWordScenarios.size)]
        return LevelDef(
            number = level,
            category = LevelCategory.HIDDEN,
            mechanic = PuzzleMechanic.TAP_TARGET,
            prompt = prompt,
            hint = "No busques solo dibujos: vuelve a mirar cada palabra de la pregunta.",
            explanation = "La palabra «$secretWord» estaba oculta a plena vista en el texto.",
            items = decoys.shuffled(rng).mapIndexed { idx, (label, emoji) ->
                TapItem("hw_$idx", label, emoji)
            },
            targetId = "prompt_secret",
            secretPromptWord = secretWord,
            gridColumns = 2
        )
    }

    private fun generateDragWordToTarget(level: Int, rng: Random, isExtreme: Boolean, isBoss: Boolean): LevelDef {
        val s = dragWordScenarios[rng.nextInt(dragWordScenarios.size)]
        val extraPool = if (isExtreme || isBoss) s.hardExtraWords else s.extraWords
        return LevelDef(
            number = level,
            category = if (rng.nextBoolean()) LevelCategory.TRICK else LevelCategory.WORDS,
            mechanic = PuzzleMechanic.DRAG_TO_TARGET,
            prompt = s.prompt,
            hint = s.hint,
            explanation = s.explanation,
            dropTargetEmoji = s.targetEmoji,
            solvedEffectEmoji = s.solvedEmoji,
            draggableWordToken = s.wordToken,
            extraWordTokens = extraPool.shuffled(rng),
            items = s.decoys.shuffled(rng).map { (id, label, emoji) -> TapItem(id, label, emoji) },
            targetId = "word_token"
        )
    }

    private data class ExactTapSpec(
        val prompt: String,
        val answer: Int,
        val emoji: String,
        val solved: String,
        val hint: String,
        val explanation: String
    )

    private fun generateExactTapCount(level: Int, rng: Random, tier: Int, isExtreme: Boolean): LevelDef {
        val mode = if (isExtreme) rng.nextInt(4) else rng.nextInt(3)
        val spec = when (mode) {
            0 -> {
                val a = rng.nextInt(if (isExtreme) 4 else 3, 7 + tier / 2)
                val b = rng.nextInt(2, if (isExtreme) 6 else 5)
                val ans = (a * b - rng.nextInt(2, 8)).coerceIn(4, if (isExtreme) 19 else 15)
                val realC = a * b - ans
                ExactTapSpec(
                    "Calcula ($a × $b) − $realC. Marca esa cantidad exacta.",
                    ans, "🧮", "🎯",
                    "Primero resuelve el paréntesis y al final resta lo que sobra.",
                    "($a × $b) − $realC = $ans."
                )
            }
            1 -> {
                val spiders = rng.nextInt(1, if (isExtreme) 4 else 3)
                val ants = rng.nextInt(1, 3)
                val total = (spiders * 8 + ants * 6 - rng.nextInt(2, 9)).coerceIn(4, if (isExtreme) 19 else 15)
                val realSub = spiders * 8 + ants * 6 - total
                val spLabel = if (spiders == 1) "1 araña" else "$spiders arañas"
                val anLabel = if (ants == 1) "1 hormiga" else "$ants hormigas"
                ExactTapSpec(
                    "Patas de $spLabel y $anLabel, menos $realSub.",
                    total, "🕷️", "✨",
                    "Recuerda cuántas patas tiene cada arácnido frente a un insecto.",
                    "$spiders×8 + $ants×6 − $realSub = $total."
                )
            }
            2 -> {
                val total = rng.nextInt(if (isExtreme) 16 else 12, 29)
                val left = rng.nextInt(5, 13)
                ExactTapSpec(
                    "Un granjero tenía $total ovejas; todas menos $left escaparon. ¿Cuántas quedan?",
                    left, "🐑", "🏡",
                    "Lee la frase despacio: no te pide restar dos números.",
                    "«Todas menos $left» significa que se quedaron $left."
                )
            }
            else -> {
                val wordPair = listOf("RELOJ" to 5, "ESPEJO" to 6, "SILLON" to 6, "SOMBRA" to 6, "SILENCIO" to 8)[rng.nextInt(5)]
                val extra = rng.nextInt(2, 9)
                val ans = wordPair.second + extra
                ExactTapSpec(
                    "Suma las letras de «${wordPair.first}» y agrega $extra.",
                    ans, "🔤", "🎯",
                    "Cuenta cada letra con cuidado antes de sumar el segundo número.",
                    "«${wordPair.first}» (${wordPair.second}) + $extra = $ans."
                )
            }
        }
        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.TAP_COUNT,
            prompt = spec.prompt,
            hint = spec.hint,
            explanation = spec.explanation,
            tapObjectEmoji = spec.emoji,
            solvedEffectEmoji = spec.solved,
            requiredTapCount = spec.answer,
            exactTapCount = true
        )
    }

    private data class LateralTemplate(
        val kind: LateralSceneKind,
        val category: LevelCategory,
        val prompt: String,
        val hint: String,
        val explanation: String,
        val draggablePromptWord: String = "",
        val sceneAccentEmoji: String = "🎯",
        val solvedEffectEmoji: String = "✨",
        val decoys: List<TapItem> = emptyList()
    )

    private val lateralTemplates = listOf(
        LateralTemplate(
            kind = LateralSceneKind.EXAM_SWAP,
            category = LevelCategory.VISUAL,
            prompt = "Juan volvió a entregar la hoja en blanco, pero necesita aprobar hoy.",
            hint = "A veces basta mirar qué tiene el pupitre de al lado y moverlo sin que nadie mire.",
            explanation = "¡Le pasaste el examen A+ de Sofía a su pupitre!"
        ),
        LateralTemplate(
            kind = LateralSceneKind.CLOUD_SUNFLOWER,
            category = LevelCategory.VISUAL,
            prompt = "El girasol está triste y necesita luz solar directa para florecer.",
            hint = "Regarlo no quita la sombra: saca del cielo lo que bloquea el sol.",
            explanation = "Al sacar la nube fuera de la escena, salió el sol y revivió el girasol."
        ),
        LateralTemplate(
            kind = LateralSceneKind.NIGHT_OWL,
            category = LevelCategory.TRICK,
            prompt = "Despierta al búho ahora mismo para continuar el camino.",
            hint = "Los búhos no obedecen despertadores; espera… ¿quién mantiene encendido el día?",
            explanation = "Al sacar el sol de la pantalla llegó la noche y el búho abrió los ojos."
        ),
        LateralTemplate(
            kind = LateralSceneKind.STEAK_GUARD_DOG,
            category = LevelCategory.TRICK,
            prompt = "Debes cruzar la puerta, pero el perro guardián no te deja pasar.",
            hint = "El ruido no lo distrae: arrastra su premio más lejos que la vista.",
            explanation = "Sacaste el filete fuera de la pantalla y el perro salió persiguiéndolo."
        ),
        LateralTemplate(
            kind = LateralSceneKind.CAVE_LIGHT,
            category = LevelCategory.LOGIC,
            prompt = "Todo está completamente oscuro en la cueva; busca la salida.",
            hint = "Tocar la linterna descargada no sirve: dale energía primero.",
            explanation = "Al poner la batería dentro de la linterna iluminaste la puerta."
        ),
        LateralTemplate(
            kind = LateralSceneKind.CAMPFIRE_SPARK,
            category = LevelCategory.LOGIC,
            prompt = "Necesitas encender una fogata urgente y no llevas ni un fósforo.",
            hint = "El hielo enfría, pero ese cristal redondo concentra la luz sobre la madera.",
            explanation = "Con la lupa encendiste la leña seca."
        ),
        LateralTemplate(
            kind = LateralSceneKind.RIVER_PROMPT_BRIDGE,
            category = LevelCategory.WORDS,
            prompt = "El gatito quiere cruzar al pescado, pero falta un puente sobre el río.",
            hint = "No busques tablas abajo: usa directamente una palabra escrita arriba.",
            explanation = "¡Arrastraste la palabra «puente» del enunciado sobre el río!",
            draggablePromptWord = "puente"
        ),
        LateralTemplate(
            kind = LateralSceneKind.HIDDEN_RED_CAR,
            category = LevelCategory.VISUAL,
            prompt = "Toca el coche rojo escondido en la carretera.",
            hint = "No mires solo los vehículos visibles; aparta la vegetación del borde.",
            explanation = "El coche rojo estaba oculto detrás del arbusto."
        ),
        LateralTemplate(
            kind = LateralSceneKind.FRIDGE_FEED_CAT,
            category = LevelCategory.HIDDEN,
            prompt = "El gato tiene hambre, pero su plato sigue vacío.",
            hint = "Ese hueso no le gusta; desliza la puerta fría para buscar comida fresca.",
            explanation = "Abriste la nevera y alimentaste al gato con el salmón."
        ),
        LateralTemplate(
            kind = LateralSceneKind.MAGNET_CRACK_KEY,
            category = LevelCategory.LOGIC,
            prompt = "La llave cayó al fondo de la grieta profunda; recupérala.",
            hint = "El imán solo no alcanza hasta abajo: átalo primero con el hilo.",
            explanation = "Uniste imán e hilo para pescar la llave desde lo profundo."
        ),
        LateralTemplate(
            kind = LateralSceneKind.SHADE_ICE_CREAM,
            category = LevelCategory.VISUAL,
            prompt = "Salva este helado antes de que el sol lo derrita por completo.",
            hint = "Dale sombra justo encima o saca el sol fuera del cuadro.",
            explanation = "Protegiste el helado del calor a tiempo."
        ),
        LateralTemplate(
            kind = LateralSceneKind.EXTRA_APPLES_HIDE,
            category = LevelCategory.TRICK,
            prompt = "Deja exactamente 3 manzanas dentro de la cesta, sin comértelas.",
            hint = "Tocarlas no las quita: saca dos manzanas fuera de la vista.",
            explanation = "Escondiste dos manzanas fuera de la escena para dejar justo 3."
        ),
        LateralTemplate(
            kind = LateralSceneKind.PROMPT_WORD_SCENE,
            category = LevelCategory.WORDS,
            prompt = "Esta planta morirá hoy si no recibe agua fresca cuanto antes.",
            hint = "Ningún objeto de abajo sirve: baja la palabra líquida del propio texto.",
            explanation = "Usaste la palabra «agua» de la pregunta para regar la planta.",
            draggablePromptWord = "agua",
            sceneAccentEmoji = "🥀",
            solvedEffectEmoji = "🌷",
            decoys = listOf(TapItem("d0", "", "🪨"), TapItem("d1", "", "🔥"), TapItem("d2", "", "🪁"))
        ),
        LateralTemplate(
            kind = LateralSceneKind.PROMPT_WORD_SCENE,
            category = LevelCategory.WORDS,
            prompt = "El cofre quedó sellado porque nadie trajo la llave correcta.",
            hint = "Ignora los adornos inferiores y arrastra el objeto escrito arriba.",
            explanation = "Bajaste la palabra «llave» directamente al cofre.",
            draggablePromptWord = "llave",
            sceneAccentEmoji = "🔐",
            solvedEffectEmoji = "💎",
            decoys = listOf(TapItem("d0", "", "📎"), TapItem("d1", "", "🪵"), TapItem("d2", "", "🧽"))
        ),
        LateralTemplate(
            kind = LateralSceneKind.PROMPT_WORD_SCENE,
            category = LevelCategory.WORDS,
            prompt = "El cuarto seguirá en penumbra hasta que entre la luz al cuadro.",
            hint = "La solución brilla literalmente dentro de la oración superior.",
            explanation = "Llevaste la palabra «luz» al escenario oscuro.",
            draggablePromptWord = "luz",
            sceneAccentEmoji = "🌑",
            solvedEffectEmoji = "💡",
            decoys = listOf(TapItem("d0", "", "🕶️"), TapItem("d1", "", "🧱"), TapItem("d2", "", "🧤"))
        ),
        LateralTemplate(
            kind = LateralSceneKind.PROMPT_WORD_SCENE,
            category = LevelCategory.WORDS,
            prompt = "La tormenta empapa al viajero porque olvidó su paraguas en casa.",
            hint = "No te fíes de la mochila o el diario: baja el texto que cubre de la lluvia.",
            explanation = "Arrastraste «paraguas» desde la frase hasta el centro.",
            draggablePromptWord = "paraguas",
            sceneAccentEmoji = "🌧️",
            solvedEffectEmoji = "☂️",
            decoys = listOf(TapItem("d0", "", "👟"), TapItem("d1", "", "📰"), TapItem("d2", "", "🎒"))
        ),
        LateralTemplate(
            kind = LateralSceneKind.PROMPT_WORD_SCENE,
            category = LevelCategory.WORDS,
            prompt = "El hielo polar no se derrite hasta que baje el sol al centro.",
            hint = "Ni viento ni luna calientan: usa el astro nombrado arriba.",
            explanation = "Bajaste la palabra «sol» y derretiste el hielo.",
            draggablePromptWord = "sol",
            sceneAccentEmoji = "🧊",
            solvedEffectEmoji = "💧",
            decoys = listOf(TapItem("d0", "", "❄️"), TapItem("d1", "", "🌬️"), TapItem("d2", "", "🌙"))
        )
    )

    private fun generateLateralScene(level: Int, rng: Random, isBoss: Boolean): LevelDef {
        val spec = lateralTemplates[rng.nextInt(lateralTemplates.size)]
        return LevelDef(
            number = level,
            category = if (isBoss) LevelCategory.BOSS else spec.category,
            mechanic = PuzzleMechanic.LATERAL_SCENE,
            prompt = spec.prompt,
            hint = spec.hint,
            explanation = spec.explanation,
            lateralSceneKind = spec.kind,
            targetId = "scene_solved",
            draggablePromptWord = spec.draggablePromptWord,
            sceneAccentEmoji = spec.sceneAccentEmoji,
            solvedEffectEmoji = spec.solvedEffectEmoji,
            items = spec.decoys
        )
    }

    private data class CombineSpec(
        val prompt: String,
        val hint: String,
        val explanation: String,
        val itemA: TapItem,
        val itemB: TapItem,
        val decoys: List<TapItem>,
        val resultEmoji: String,
        val resultLabel: String
    )

    private val combineSpecs = listOf(
        CombineSpec(
            prompt = "La sala está a oscuras: crea una fuente de luz real combinando dos piezas.",
            hint = "Una carcasa vacía no ilumina sin su carga eléctrica.",
            explanation = "Al unir la batería con la linterna lograste encender la luz.",
            itemA = TapItem("bat", "Batería", "🔋"),
            itemB = TapItem("torch", "Linterna", "🔦"),
            decoys = listOf(TapItem("rock", "Piedra", "🪨"), TapItem("leaf", "Hoja", "🍂")),
            resultEmoji = "💡",
            resultLabel = "¡Luz lista!"
        ),
        CombineSpec(
            prompt = "Prende una llama en el campamento sin usar fósforos.",
            hint = "Necesitas algo que arda y una lente que concentre el calor.",
            explanation = "La lupa encendió los troncos secos.",
            itemA = TapItem("lens", "Lupa", "🔍"),
            itemB = TapItem("wood", "Leña", "🪵"),
            decoys = listOf(TapItem("ice", "Hielo", "🧊"), TapItem("mug", "Taza", "☕")),
            resultEmoji = "🔥",
            resultLabel = "¡Fogata!"
        ),
        CombineSpec(
            prompt = "Pesca la llave metálica caída en un pozo demasiado hondo.",
            hint = "Un imán solo no baja tan lejos, y el hilo solo no sujeta metal.",
            explanation = "Uniste el imán con el hilo para rescatarla.",
            itemA = TapItem("mag", "Imán", "🧲"),
            itemB = TapItem("str", "Hilo", "🧵"),
            decoys = listOf(TapItem("sponge", "Esponja", "🧽"), TapItem("paper", "Papel", "📄")),
            resultEmoji = "🪝",
            resultLabel = "¡Imán largo!"
        ),
        CombineSpec(
            prompt = "Haz brotar una flor amarilla uniendo los dos elementos vitales.",
            hint = "Sin vida vegetal e hidratación, el mineral no florece.",
            explanation = "El agua hidrató el brote y nació el girasol.",
            itemA = TapItem("drop", "Agua", "💧"),
            itemB = TapItem("seed", "Brote", "🌱"),
            decoys = listOf(TapItem("bolt", "Tuerca", "🔩"), TapItem("shoe", "Zapato", "👞")),
            resultEmoji = "🌻",
            resultLabel = "¡Floreció!"
        ),
        CombineSpec(
            prompt = "Consigue pintura verde mezclando los dos colores correctos.",
            hint = "Piensa en los dos primarios que forman el color del césped.",
            explanation = "Azul más amarillo produce verde.",
            itemA = TapItem("blue", "Azul", "🟦"),
            itemB = TapItem("yellow", "Amarillo", "🟨"),
            decoys = listOf(TapItem("red", "Rojo", "🟥"), TapItem("blk", "Negro", "⬛")),
            resultEmoji = "🟩",
            resultLabel = "¡Verde!"
        ),
        CombineSpec(
            prompt = "Prepara agua líquida en el desierto sin abrir ninguna botella.",
            hint = "Une lo más frío con el astro más caliente.",
            explanation = "El calor solar derritió el cubo de hielo.",
            itemA = TapItem("ice", "Hielo", "🧊"),
            itemB = TapItem("sun", "Sol", "☀️"),
            decoys = listOf(TapItem("wind", "Viento", "🌬️"), TapItem("cloud", "Nube", "☁️")),
            resultEmoji = "💧",
            resultLabel = "¡Agua fresca!"
        ),
        CombineSpec(
            prompt = "Abre la caja fuerte mecánica uniendo su pieza faltante con la llave.",
            hint = "La cerradura necesita girar un engranaje compatible.",
            explanation = "Llave y engranaje liberaron el seguro.",
            itemA = TapItem("key", "Llave", "🔑"),
            itemB = TapItem("gear", "Engrane", "⚙️"),
            decoys = listOf(TapItem("bone", "Hueso", "🦴"), TapItem("bell", "Campana", "🔔")),
            resultEmoji = "🔓",
            resultLabel = "¡Abierto!"
        ),
        CombineSpec(
            prompt = "Prepara la base del pan mezclando los dos ingredientes clásicos de cocina.",
            hint = "Deja fuera lo que no pertenece a la panadería.",
            explanation = "Trigo y huevo forman la mezcla perfecta.",
            itemA = TapItem("wheat", "Trigo", "🌾"),
            itemB = TapItem("egg", "Huevo", "🥚"),
            decoys = listOf(TapItem("screw", "Clavo", "📌"), TapItem("soap", "Jabón", "🧼")),
            resultEmoji = "🍞",
            resultLabel = "¡Masa lista!"
        )
    )

    private fun generateCombineItems(level: Int, rng: Random): LevelDef {
        val spec = combineSpecs[rng.nextInt(combineSpecs.size)]
        val items = (listOf(spec.itemA, spec.itemB) + spec.decoys).shuffled(rng)
        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.COMBINE_ITEMS,
            prompt = spec.prompt,
            hint = spec.hint,
            explanation = spec.explanation,
            items = items,
            combinePairIds = spec.itemA.id to spec.itemB.id,
            combinedResultEmoji = spec.resultEmoji,
            combinedResultLabel = spec.resultLabel
        )
    }

    private data class SensorSpec(
        val kind: SensorPuzzleKind,
        val category: LevelCategory,
        val prompt: String,
        val hint: String,
        val explanation: String
    )

    private val sensorSpecs = listOf(
        SensorSpec(
            SensorPuzzleKind.SHAKE_TREE_APPLES,
            LevelCategory.TRICK,
            "Consigue que caigan las manzanas del árbol más alto del jardín.",
            "Tocar botones no mueve las ramas; usa tu propio teléfono.",
            "Al agitar el teléfono cayeron todas las manzanas."
        ),
        SensorSpec(
            SensorPuzzleKind.SHAKE_PIGGY_COIN,
            LevelCategory.TRICK,
            "Saca la moneda escondida en la alcancía sin romperla.",
            "El martillo la destruiría; mueve la alcancía con tus manos.",
            "Agitando el dispositivo la moneda cayó sola."
        ),
        SensorSpec(
            SensorPuzzleKind.SHAKE_WAKE_BEAR,
            LevelCategory.LOGIC,
            "El oso está profundamente dormido y la campana no funciona; despiértalo.",
            "Dale una buena sacudida física al aparato.",
            "El movimiento despertó al oso de inmediato."
        ),
        SensorSpec(
            SensorPuzzleKind.SHAKE_MIX_POTION,
            LevelCategory.LOGIC,
            "Activa la fórmula mágica dentro del frasco antes de que se enfríe.",
            "Como cualquier botella de laboratorio, hay que agitarla.",
            "¡La pócima brilló tras agitar el teléfono!"
        ),
        SensorSpec(
            SensorPuzzleKind.FLIP_BOTTLE_KEY,
            LevelCategory.TRICK,
            "Saca la llave del cuello de la botella sin romper el vidrio.",
            "¿Qué harías con una botella real boca arriba? Voltea todo.",
            "Al girar el teléfono boca abajo cayó la llave."
        ),
        SensorSpec(
            SensorPuzzleKind.FLIP_SIX_TO_NINE,
            LevelCategory.VISUAL,
            "Convierte este 6 en un 9 sin tocar la pantalla ni escribir.",
            "La perspectiva cambia cuando giras tu teléfono 180 grados.",
            "Al voltear el dispositivo el 6 se volvió un 9."
        ),
        SensorSpec(
            SensorPuzzleKind.TILT_MARBLE_GOAL,
            LevelCategory.LOGIC,
            "Guía la esfera hasta el objetivo usando la gravedad real.",
            "Inclina suavemente el teléfono hacia la derecha.",
            "Usaste la inclinación física para encestar la esfera."
        )
    )

    private fun generateDeviceSensor(level: Int, rng: Random): LevelDef {
        val spec = sensorSpecs[rng.nextInt(sensorSpecs.size)]
        return LevelDef(
            number = level,
            category = spec.category,
            mechanic = PuzzleMechanic.DEVICE_SENSOR,
            prompt = spec.prompt,
            hint = spec.hint,
            explanation = spec.explanation,
            sensorKind = spec.kind
        )
    }

    private fun generateMemoryFlash(level: Int, rng: Random, tier: Int, isExtreme: Boolean, isBoss: Boolean): LevelDef {
        val use9Tiles = isExtreme || isBoss
        val palette = if (use9Tiles) memoryPalette9 else memoryPalette6
        val len = when {
            isBoss && isExtreme -> (7 + tier / 4).coerceIn(7, 9)
            isExtreme -> (6 + tier / 3).coerceIn(6, 8)
            else -> (5 + tier / 3).coerceIn(5, 7)
        }
        val reverse = if (isExtreme || isBoss) rng.nextInt(4) != 0 else rng.nextBoolean()
        val seq = List(len) { palette[rng.nextInt(palette.size)].id }
        val speed = if (isExtreme || isBoss) {
            (335L - tier * 9L).coerceAtLeast(245L)
        } else {
            (405L - tier * 12L).coerceAtLeast(295L)
        }
        return LevelDef(
            number = level,
            category = LevelCategory.MEMORY,
            mechanic = PuzzleMechanic.MEMORY_FLASH,
            prompt = if (reverse) "Memoriza los $len destellos… ¡y pulsa AL REVÉS!" else "Memoriza exactamente los $len destellos.",
            hint = if (reverse) {
                "En tu mente, lee la secuencia como si rebobinaras una película."
            } else {
                "Numera cada casilla mentalmente en lugar de recordar el dibujo."
            },
            explanation = if (reverse) "¡Invertiste $len pasos con precisión!" else "¡Memoria de acero con $len pasos!",
            items = palette,
            expectedOrderIds = seq,
            gridColumns = 3,
            memoryFlashMs = speed,
            reverseMemory = reverse,
            maxMemoryReplays = if (isExtreme || isBoss) 0 else 1
        )
    }

    private fun generateDragReveal(level: Int, rng: Random, isExtreme: Boolean): LevelDef {
        val (coverEmoji, coverRiddle) = covers[rng.nextInt(covers.size)]
        val (tEmoji, tName) = treasures[rng.nextInt(treasures.size)]
        val fakeCount = if (isExtreme) 6 else 5
        val fakes = fakeTreasurePool.filter { it != tEmoji }.shuffled(rng).take(fakeCount)
        return LevelDef(
            number = level,
            category = LevelCategory.HIDDEN,
            mechanic = PuzzleMechanic.DRAG_REVEAL,
            prompt = "Encuentra $tName real sin caer en los señuelos.",
            hint = coverRiddle,
            explanation = "$tName estaba debajo de $coverEmoji.",
            coverEmoji = coverEmoji,
            coverGridCount = 9,
            decoyTreasures = fakes,
            items = listOf(TapItem("secret_t", "", tEmoji)),
            targetId = "secret_t"
        )
    }

    private fun generateHardSortTap(level: Int, rng: Random, tier: Int, isExtreme: Boolean): LevelDef {
        val used = mutableSetOf<Int>()
        val pairs = mutableListOf<Pair<String, Int>>()
        var tries = 0
        while (pairs.size < 6 && tries < 150) {
            tries++
            val pickMode = if (isExtreme) rng.nextInt(5) else rng.nextInt(4)
            val (label, value) = when (pickMode) {
                0 -> {
                    val a = rng.nextInt(if (isExtreme) 3 else 2, 8 + tier / 2)
                    val b = rng.nextInt(2, 7 + tier / 2)
                    "$a × $b" to (a * b)
                }
                1 -> {
                    val a = rng.nextInt(if (isExtreme) 22 else 14, 46 + tier * 3)
                    val b = rng.nextInt(4, 17)
                    "$a − $b" to (a - b)
                }
                2 -> {
                    val b = rng.nextInt(2, 8)
                    val q = rng.nextInt(3, 10 + tier / 2)
                    "${b * q} ÷ $b" to q
                }
                3 -> {
                    val a = rng.nextInt(2, if (isExtreme) 8 else 7)
                    val b = rng.nextInt(1, 15)
                    "$a² + $b" to (a * a + b)
                }
                else -> romanLookup[rng.nextInt(romanLookup.size)]
            }
            if (value > 0 && value !in used) {
                used.add(value)
                pairs.add(label to value)
            }
        }
        while (pairs.size < 6) {
            val v = rng.nextInt(1, 90)
            if (v !in used) {
                used.add(v)
                pairs.add("$v + 0" to v)
            }
        }
        val descending = rng.nextBoolean()
        val sorted = if (descending) pairs.sortedByDescending { it.second } else pairs.sortedBy { it.second }
        val dir = if (descending) "MAYOR a MENOR" else "MENOR a MAYOR"
        val shuffled = pairs.shuffled(rng)
        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.SORT_TAP,
            prompt = "Ordena los 6 resultados de $dir.",
            hint = if (isExtreme) {
                "Convierte cada potencia y número romano a decimal antes de tocar nada."
            } else {
                "No juzgues por lo larga que parece cada tarjeta: calcula primero."
            },
            explanation = "Valores: ${sorted.joinToString(" → ") { "${it.second}" }}.",
            items = shuffled.map { (lbl, v) -> TapItem("e_$v", lbl, "") },
            expectedOrderIds = sorted.map { (_, v) -> "e_$v" },
            gridColumns = 2
        )
    }

    private fun generateLongPress(level: Int, rng: Random, tier: Int, isExtreme: Boolean): LevelDef {
        val r = holdRiddles[rng.nextInt(holdRiddles.size)]
        val duration = (if (isExtreme) 2300L else 1950L) + (tier * 70L)
        return LevelDef(
            number = level,
            category = LevelCategory.LOGIC,
            mechanic = PuzzleMechanic.LONG_PRESS,
            prompt = r.prompt,
            hint = r.hint,
            explanation = r.explanation,
            holdDurationMs = duration.coerceAtMost(2900L),
            holdTargetEmoji = r.correctEmoji,
            decoyHoldEmojis = r.decoys
        )
    }

    private fun generateTrickySeriesChoice(level: Int, rng: Random, tier: Int, isExtreme: Boolean): LevelDef {
        return if (isExtreme && rng.nextBoolean()) {
            val start = rng.nextInt(2, 9 + tier)
            val d1 = rng.nextInt(2, 5)
            val inc = rng.nextInt(2, 5)
            val a0 = start
            val a1 = a0 + d1
            val a2 = a1 + d1 + inc
            val a3 = a2 + d1 + inc * 2
            val ans = a3 + d1 + inc * 3
            val opts = buildUniqueIntOptions(ans, rng, spread = maxOf(2, inc))
            LevelDef(
                number = level,
                category = LevelCategory.LOGIC,
                mechanic = PuzzleMechanic.MULTIPLE_CHOICE,
                prompt = "¿Qué número completa esta sucesión?",
                visualBadge = "$a0 · $a1 · $a2 · $a3 · ?",
                hint = "La diferencia entre vecinos crece en pasos fijos cada vez.",
                explanation = "Las sumas crecían de +$inc en +$inc: $a3 + ${d1 + inc * 3} = $ans.",
                options = opts.map { it.toString() },
                correctOptionIndex = opts.indexOf(ans)
            )
        } else {
            val start = rng.nextInt(2, 10 + tier * 2)
            val mult = rng.nextInt(2, 4)
            val add = rng.nextInt(1, 5 + tier / 2)
            val a0 = start
            val a1 = a0 * mult + add
            val a2 = a1 * mult + add
            val ans = a2 * mult + add
            val opts = buildUniqueIntOptions(ans, rng, spread = maxOf(2, ans / 12))
            LevelDef(
                number = level,
                category = LevelCategory.LOGIC,
                mechanic = PuzzleMechanic.MULTIPLE_CHOICE,
                prompt = "¿Qué número sigue en esta sucesión?",
                visualBadge = "$a0 · $a1 · $a2 · ?",
                hint = "Combina multiplicar con sumar en cada salto.",
                explanation = "Patrón (×$mult + $add): $a2 × $mult + $add = $ans.",
                options = opts.map { it.toString() },
                correctOptionIndex = opts.indexOf(ans)
            )
        }
    }

    private fun generateBossHierarchyChoice(level: Int, rng: Random, tier: Int, isExtreme: Boolean): LevelDef {
        val a = rng.nextInt(if (isExtreme) 5 else 4, 10 + tier)
        val b = rng.nextInt(if (isExtreme) 4 else 3, 8 + tier / 2)
        val c = rng.nextInt(1, b).coerceAtMost(b - 1)
        val eq1 = a * 3
        val eq2 = a + b * 2
        val eq3 = b - c
        val ans = c * c + a * b
        val opts = buildUniqueIntOptions(ans, rng, spread = if (isExtreme) 3 else 4)
        return LevelDef(
            number = level,
            category = LevelCategory.BOSS,
            mechanic = PuzzleMechanic.MULTIPLE_CHOICE,
            prompt = "👑 ¡JEFE! Resuelve sin saltarte la jerarquía.",
            visualBadge = "🔥 + 🔥 + 🔥 = $eq1\n🔥 + ⚡ × 2 = $eq2\n⚡ − 💎 = $eq3\n💎² + 🔥 × ⚡ = ?",
            hint = "Despeja una figura por línea y recuerda que la potencia y el producto mandan antes de sumar.",
            explanation = "🔥=$a, ⚡=$b, 💎=$c → $c² + ($a × $b) = $ans.",
            options = opts.map { it.toString() },
            correctOptionIndex = opts.indexOf(ans)
        )
    }

    private fun buildUniqueIntOptions(answer: Int, rng: Random, spread: Int = 3): List<Int> {
        val list = mutableListOf(answer)
        val step = spread.coerceAtLeast(1)
        val offsets = listOf(-step * 2, -step, step, step * 2, -1, 1, 2, -2, 3, -3).shuffled(rng)
        for (d in offsets) {
            if (list.size == 4) break
            val cand = answer + d
            if (cand >= 0 && cand !in list) list.add(cand)
        }
        return list.shuffled(rng)
    }
}
