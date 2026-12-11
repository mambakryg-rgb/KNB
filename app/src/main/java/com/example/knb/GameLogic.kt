package com.example.knb

import kotlin.random.Random

// ============ ЛОГИКА ИГРЫ (Отделена от UI) ============

fun calculateEloChange(playerElo: Int, opponentElo: Int, isWin: Boolean, isDraw: Boolean): Int {
    val kFactor = if (playerElo < 1200) 32 else if (playerElo < 1600) 24 else 16
    val actualScore = when { isWin -> 1.0; isDraw -> 0.5; else -> 0.0 }
    val expectedScore = 1.0 / (1.0 + Math.pow(10.0, (opponentElo - playerElo).toDouble() / 400.0))
    return (kFactor * (actualScore - expectedScore)).toInt()
}

fun determineResult(player: Choice, opponent: Choice): GameResult {
    if (player == opponent) return GameResult.DRAW
    val win = (player == Choice.ROCK && opponent == Choice.SCISSORS) ||
            (player == Choice.PAPER && opponent == Choice.ROCK) ||
            (player == Choice.SCISSORS && opponent == Choice.PAPER)
    return if (win) GameResult.WIN else GameResult.LOSE
}

fun chooseBotMove(difficulty: BotDifficulty, playerLastChoice: Choice?): Choice = when (difficulty) {
    BotDifficulty.EASY -> Choice.entries.random()
    BotDifficulty.NORMAL -> if (Random.nextInt(100) < 30 && playerLastChoice != null) counterOf(playerLastChoice) else Choice.entries.random()
    BotDifficulty.HARD -> if (playerLastChoice != null && Random.nextInt(100) < 60) counterOf(playerLastChoice) else Choice.entries.random()
}

private fun counterOf(choice: Choice): Choice = when (choice) {
    Choice.ROCK -> Choice.PAPER
    Choice.PAPER -> Choice.SCISSORS
    Choice.SCISSORS -> Choice.ROCK
}