package com.example

import com.example.data.AnswerMatcher
import com.example.data.GameEconomy
import com.example.data.LevelCategory
import com.example.data.PuzzleMechanic
import com.example.levels.HandcraftedLevels
import com.example.levels.LevelRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun verifyEconomyConstants() {
        assertEquals(5, GameEconomy.QUESTIONS_PER_REWARD)
        assertEquals(5, GameEconomy.BATCH_WIN_REWARD)
        assertEquals(10, GameEconomy.HINT_LUPA_COST)
        assertEquals(25, GameEconomy.SKIP_COST)
        assertEquals(5, GameEconomy.questionsPerRewardFor(1))
        assertEquals(5, GameEconomy.questionsPerRewardFor(20))
        assertEquals(7, GameEconomy.questionsPerRewardFor(21))
        assertEquals(7, GameEconomy.questionsPerRewardFor(50))
        assertEquals(9, GameEconomy.questionsPerRewardFor(51))
        assertEquals(9, GameEconomy.questionsPerRewardFor(60))
        assertEquals(10, GameEconomy.questionsPerRewardFor(61))
        assertEquals(10, GameEconomy.questionsPerRewardFor(2100))
    }

    @Test
    fun verifyAccentAndCaseInsensitiveAnswerMatcher() {
        assertTrue(AnswerMatcher.matches("MARÍA", listOf("maria")))
        assertFalse(AnswerMatcher.matches("", listOf("sol")))
    }

    @Test
    fun verifyLowMultipleChoiceRatioAndAllMechanicsPresent() {
        assertTrue(HandcraftedLevels.all.size >= 45)
        val mcCount = HandcraftedLevels.all.count { it.mechanic == PuzzleMechanic.MULTIPLE_CHOICE }
        assertTrue("Expected multiple-choice < 15%, was $mcCount", mcCount <= 6)

        val seenMechanics = HandcraftedLevels.all.map { it.mechanic }.toSet()
        for (mechanic in PuzzleMechanic.entries) {
            assertTrue("Missing mechanic $mechanic in HandcraftedLevels", mechanic in seenMechanics)
        }
    }

    @Test
    fun verifyContinuousDynamicVarietyAcrossAll2100Levels() {
        val levels = (1..2100).map { LevelRepository.getLevel(it) }
        for (i in 0 until levels.lastIndex) {
            val curr = levels[i]
            val next = levels[i + 1]
            assertNotEquals(
                "Adjacent levels ${curr.number} and ${next.number} repeated dynamic ${curr.effectiveDynamicKey}",
                curr.effectiveDynamicKey,
                next.effectiveDynamicKey
            )
            if (curr.number >= 46 && i + 2 < levels.size) {
                val twoAhead = levels[i + 2]
                assertNotEquals(
                    "Levels ${curr.number} and ${twoAhead.number} repeated dynamic ${curr.effectiveDynamicKey} within 2 steps",
                    curr.effectiveDynamicKey,
                    twoAhead.effectiveDynamicKey
                )
            }
        }
        val totalMc = levels.count { it.mechanic == PuzzleMechanic.MULTIPLE_CHOICE }
        assertTrue("Expected MC ratio across 2100 levels < 5%, was $totalMc", totalMc < 105)
    }

    @Test
    fun verifyAllLevelsUpTo2100AreSolvableAndUnambiguous() {
        for (n in 1..2100) {
            val level = LevelRepository.getLevel(n)
            assertEquals("Level number mismatch", n, level.number)
            assertTrue("Empty prompt at level $n", level.prompt.isNotBlank())
            assertTrue("Empty hint at level $n", level.hint.isNotBlank())
            assertTrue("Empty explanation at level $n", level.explanation.isNotBlank())

            if (n % 10 == 0) {
                assertEquals("Level $n should be BOSS", LevelCategory.BOSS, level.category)
            }

            when (level.mechanic) {
                PuzzleMechanic.MULTIPLE_CHOICE -> {
                    assertEquals("Expected 4 options at level $n", 4, level.options.size)
                    assertEquals("Duplicate options at level $n", 4, level.options.toSet().size)
                    assertTrue(level.correctOptionIndex in level.options.indices)
                }
                PuzzleMechanic.TAP_TARGET -> {
                    if (level.secretPromptWord.isNotBlank()) {
                        assertTrue("Secret word missing at level $n", level.prompt.contains(level.secretPromptWord, ignoreCase = true))
                    } else {
                        assertTrue("Target missing at level $n", level.items.any { it.id == level.targetId })
                        assertTrue("Boring >=25-tile grid should be removed at level $n", level.items.size < 25)
                    }
                }
                PuzzleMechanic.MULTI_FIND -> {
                    assertTrue("Expected >= 3 targets at level $n", level.multiFindTargetIds.size >= 3)
                    assertTrue("Expected compact <=20-tile MULTI_FIND grid at level $n", level.items.size <= 20 || n <= 45)
                    val itemIds = level.items.map { it.id }.toSet()
                    assertTrue("Missing MULTI_FIND targets at level $n", level.multiFindTargetIds.all { it in itemIds })
                    assertEquals("expectedOrderIds must match multiFindTargetIds at level $n", level.multiFindTargetIds, level.expectedOrderIds.toSet())
                }
                PuzzleMechanic.DRAG_REVEAL -> {
                    assertTrue(level.items.any { it.id == level.targetId })
                    assertTrue("Expected >= 6 covers at level $n", level.coverGridCount >= 6)
                }
                PuzzleMechanic.DRAG_TO_TARGET -> {
                    val validWord = level.targetId == "word_token" && level.draggableWordToken.isNotBlank()
                    val validItem = level.items.any { it.id == level.targetId }
                    assertTrue("Invalid DRAG_TO_TARGET target at level $n", validWord || validItem)
                    assertTrue("Empty dropTargetEmoji at level $n", level.dropTargetEmoji.isNotBlank())
                    if (validWord) {
                        assertTrue("Expected decoy words at level $n", level.extraWordTokens.size >= 2)
                    }
                }
                PuzzleMechanic.TAP_COUNT -> {
                    assertTrue("Invalid requiredTapCount at level $n", level.requiredTapCount >= 3)
                    assertTrue("Expected exactTapCount at level $n", level.exactTapCount)
                }
                PuzzleMechanic.LONG_PRESS -> {
                    assertTrue(level.holdDurationMs >= 1000L)
                    assertEquals("Expected 3 decoy hold targets at level $n", 3, level.decoyHoldEmojis.size)
                }
                PuzzleMechanic.MEMORY_FLASH -> {
                    assertTrue("Expected >= 5 memory steps at level $n", level.expectedOrderIds.size >= 5)
                    assertTrue("Expected >= 6 memory tiles at level $n", level.items.size >= 6)
                    val ids = level.items.map { it.id }.toSet()
                    assertTrue(level.expectedOrderIds.all { it in ids })
                }
                PuzzleMechanic.SORT_TAP -> {
                    assertEquals("Expected 6 sort items at level $n", 6, level.items.size)
                    assertEquals(level.items.size, level.expectedOrderIds.size)
                    assertEquals(level.items.map { it.id }.toSet(), level.expectedOrderIds.toSet())
                }
                PuzzleMechanic.TEXT_INPUT -> {
                    assertTrue("Expected accepted answers for TEXT_INPUT at level $n", level.acceptedAnswers.isNotEmpty())
                }
                PuzzleMechanic.CIPHER_CODE -> {
                    assertEquals("Expected 3-digit cipher at level $n", 3, level.cipherLength)
                    assertTrue("Expected >= 3 clues at level $n", level.cipherClues.size >= 3)
                    assertEquals("Expected 1 accepted answer at level $n", 1, level.acceptedAnswers.size)
                    val answer = level.acceptedAnswers.first()
                    assertEquals(3, answer.length)
                    // Verify answer satisfies every clue & is unique across 000..999
                    val matches = (0..999).count { candNum ->
                        val cand = candNum.toString().padStart(3, '0')
                        level.cipherClues.all { (guess, label) -> clueMatches(cand, guess, label) }
                    }
                    assertEquals("Cipher at level $n must have unique solution (found $matches for $answer)", 1, matches)
                }
                PuzzleMechanic.SCALE_SUM -> {
                    assertTrue("Expected BALANZA_OK in acceptedAnswers at level $n", "BALANZA_OK" in level.acceptedAnswers)
                    assertTrue("Expected positive targetSumValue at level $n", level.targetSumValue > 0)
                    assertEquals("Every item needs a scale value at level $n", level.items.size, level.scaleValues.size)
                    val vals = level.items.map { level.scaleValues.getValue(it.id) }
                    assertTrue("Subset sum unsolvable at level $n", canSumToTarget(vals, level.targetSumValue))
                }
                PuzzleMechanic.LIGHTS_MATRIX -> {
                    val allLit = (1 shl (level.lightsGridSize * level.lightsGridSize)) - 1
                    assertNotEquals("Lights already solved at level $n", allLit, level.lightsInitialMask and allLit)
                    assertTrue("Expected >= 3 max moves at level $n", level.lightsMaxMoves >= 3)
                }
                PuzzleMechanic.LATERAL_SCENE -> {
                    assertTrue("LATERAL_SCENE targetId blank at level $n", level.targetId.isNotBlank())
                    if (level.draggablePromptWord.isNotBlank()) {
                        assertTrue(
                            "Draggable prompt word '${level.draggablePromptWord}' missing in prompt at level $n",
                            level.prompt.contains(level.draggablePromptWord, ignoreCase = true)
                        )
                    }
                }
                PuzzleMechanic.COMBINE_ITEMS -> {
                    val pair = level.combinePairIds
                    assertTrue("Missing combinePairIds at level $n", pair != null)
                    val ids = level.items.map { it.id }.toSet()
                    assertTrue("Combine items missing from items at level $n", pair!!.first in ids && pair.second in ids)
                }
                PuzzleMechanic.DEVICE_SENSOR -> {
                    assertTrue("Empty sensor prompt at level $n", level.prompt.isNotBlank())
                }
            }
        }
    }

    private fun canSumToTarget(vals: List<Int>, target: Int): Boolean {
        val reachable = BooleanArray(target + 1)
        reachable[0] = true
        for (v in vals) {
            if (v <= 0 || v > target) continue
            for (s in target downTo v) {
                if (reachable[s - v]) reachable[s] = true
            }
        }
        return reachable[target]
    }

    private fun clueMatches(secret: String, guess: String, ruleLabel: String): Boolean {
        var exact = 0
        val sUsed = BooleanArray(3)
        val gUsed = BooleanArray(3)
        for (i in 0 until 3) {
            if (secret[i] == guess[i]) {
                exact++
                sUsed[i] = true
                gUsed[i] = true
            }
        }
        var misplaced = 0
        for (i in 0 until 3) {
            if (gUsed[i]) continue
            for (j in 0 until 3) {
                if (!sUsed[j] && guess[i] == secret[j]) {
                    misplaced++
                    sUsed[j] = true
                    break
                }
            }
        }
        return when {
            ruleLabel.startsWith("Ningún") -> exact == 0 && misplaced == 0
            ruleLabel.contains("y 1 en lugar incorrecto") -> exact == 1 && misplaced == 1
            ruleLabel.contains("en su lugar") -> exact == ruleLabel.first().digitToInt() && misplaced == 0
            ruleLabel.contains("lugar incorrecto") -> exact == 0 && misplaced == ruleLabel.first().digitToInt()
            else -> false
        }
    }
}
