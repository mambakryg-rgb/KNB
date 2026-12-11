package com.example.knb

// ============ МОДЕЛИ ДАННЫХ ============
enum class Choice(val displayName: String) {
    ROCK("КАМЕНЬ"), PAPER("БУМАГА"), SCISSORS("НОЖНИЦЫ")
}
enum class GameResult { WIN, LOSE, DRAW }
enum class Screen {
    LOBBY, DIFFICULTY_SELECT, MATCHMAKING, GAME, ROUND_RESULT, MATCH_RESULT, PROFILE,
    RATING, ONLINE_LOBBY, ONLINE_GAME, ONLINE_RESULT
}
enum class BotDifficulty(val title: String) { EASY("ЛЕГКО"), NORMAL("СРЕДНЕ"), HARD("СЛОЖНО") }

data class OnlineRoom(
    val hostId: String = "", val guestId: String = "",
    val hostName: String = "", val guestName: String = "",
    val hostElo: Int = 1000, val guestElo: Int = 1000,
    val hostOnline: Boolean = false, val guestOnline: Boolean = false,
    val hostChoice: String = "", val guestChoice: String = "",
    val hostScore: Int = 0, val guestScore: Int = 0,
    val round: Int = 1, val status: String = "waiting",
    val isRanked: Boolean = false
)

data class MatchmakingEntry(
    val uid: String = "", val name: String = "",
    val elo: Int = 1000, val roomId: String = ""
)

data class LeaderboardEntry(
    val rank: Int = 0, val name: String = "", val score: Int = 0,
    val avatarId: Int = 0, val isCurrentUser: Boolean = false
)