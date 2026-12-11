package com.example.knb

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameLogicTest {

    // ============ Тесты правил игры ============
    @Test
    fun testRockBeatsScissors() {
        assertEquals(GameResult.WIN, determineResult(Choice.ROCK, Choice.SCISSORS))
    }

    @Test
    fun testPaperBeatsRock() {
        assertEquals(GameResult.WIN, determineResult(Choice.PAPER, Choice.ROCK))
    }

    @Test
    fun testScissorsBeatsPaper() {
        assertEquals(GameResult.WIN, determineResult(Choice.SCISSORS, Choice.PAPER))
    }

    @Test
    fun testRockLosesToPaper() {
        assertEquals(GameResult.LOSE, determineResult(Choice.ROCK, Choice.PAPER))
    }

    @Test
    fun testDraw() {
        assertEquals(GameResult.DRAW, determineResult(Choice.ROCK, Choice.ROCK))
    }

    // ============ Тесты ELO ============
    @Test
    fun testEloWinGivesPositivePoints() {
        val points = calculateEloChange(1000, 1000, isWin = true, isDraw = false)
        assertTrue("Победитель должен получить очки", points > 0)
    }

    @Test
    fun testEloLossTakesPoints() {
        val points = calculateEloChange(1000, 1000, isWin = false, isDraw = false)
        assertTrue("Проигравший должен потерять очки", points < 0)
    }

    @Test
    fun testEloWinningVsStrongerOpponentGivesMorePoints() {
        val vsStrong = calculateEloChange(1000, 1500, isWin = true, isDraw = false)
        val vsWeak = calculateEloChange(1000, 1000, isWin = true, isDraw = false)
        assertTrue("Победа над сильным даёт больше очков", vsStrong > vsWeak)
    }

    @Test
    fun testEloNewbieHasHigherKFactor() {
        // Новичок (1000) должен получить больше, чем профи (1700)
        val newbiePoints = calculateEloChange(1000, 1000, isWin = true, isDraw = false)
        val proPoints = calculateEloChange(1700, 1700, isWin = true, isDraw = false)
        assertTrue("Новички получают больше очков", newbiePoints > proPoints)
    }
}