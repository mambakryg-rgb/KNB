package com.example.knb

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.firebase.database.*
import kotlinx.coroutines.delay
import kotlin.math.abs

// ============ ЛОББИ ============
@Composable
fun LobbyScreen(
    nickname: String, avatarId: Int, currentElo: Int,
    onPlayClassic: () -> Unit, onPlayRanked: () -> Unit, onPlayOnline: () -> Unit,
    onProfile: () -> Unit, onRating: () -> Unit,
    onOpenAuthor: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding()) {
        FloatingLobbyHeader(nickname, avatarId, currentElo, onProfile, onRating)
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(16.dp))
            Text("КАМЕНЬ", fontSize = 36.sp, fontWeight = FontWeight.Black, color = AppColors.TextMain, letterSpacing = 1.sp, lineHeight = 40.sp)
            Text("НОЖНИЦЫ", fontSize = 36.sp, fontWeight = FontWeight.Black, color = AppColors.AccentPrimary, letterSpacing = 1.sp, lineHeight = 40.sp)
            Text("БУМАГА", fontSize = 36.sp, fontWeight = FontWeight.Black, color = AppColors.TextMain, letterSpacing = 1.sp, lineHeight = 40.sp)

            Spacer(modifier = Modifier.height(32.dp))
            GameModeCard("РЕЙТИНГОВЫЙ МАТЧ", "Игра против реального игрока", AppColors.AccentPrimary, onPlayRanked)
            Spacer(modifier = Modifier.height(12.dp))
            GameModeCard("ОНЛАЙН С ДРУГОМ", "Создай комнату по коду", AppColors.WinGreen, onPlayOnline)
            Spacer(modifier = Modifier.height(12.dp))
            GameModeCard("ИГРА С БОТОМ", "Тренировка и сложность", AppColors.DrawYellow, onPlayClassic)

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "ОБ АВТОРЕ",
                color = AppColors.TextGrey,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                modifier = Modifier.clickable { onOpenAuthor() }.padding(12.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

// ============ МАТЧМЕЙКИНГ ============
@Composable
fun MatchmakingScreen(myUid: String, myElo: Int, myName: String, database: DatabaseReference,
                      onMatchFound: (roomId: String, isHost: Boolean) -> Unit, onCancel: () -> Unit) {
    val t = rememberInfiniteTransition(label = "spin")
    val rotation by t.animateFloat(0f, 360f, infiniteRepeatable(tween(1500, easing = LinearEasing)), label = "rot")

    DisposableEffect(myUid) {
        if (myUid.isEmpty()) return@DisposableEffect onDispose {}
        val queueRef = database.child("search_queue")
        val myEntryRef = queueRef.child(myUid)
        var isMatched = false
        var transactionPending = false

        myEntryRef.onDisconnect().removeValue()
        myEntryRef.setValue(MatchmakingEntry(myUid, myName, myElo))

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                if (isMatched || transactionPending) return
                val myEntry = snapshot.child(myUid).getValue(MatchmakingEntry::class.java)
                if (myEntry != null && myEntry.roomId.isNotEmpty()) {
                    isMatched = true; myEntryRef.removeValue(); onMatchFound(myEntry.roomId, false); return
                }
                var bestOpponent: MatchmakingEntry? = null
                var bestDiff = Int.MAX_VALUE
                for (child in snapshot.children) {
                    val entry = child.getValue(MatchmakingEntry::class.java) ?: continue
                    if (entry.uid == myUid) continue
                    if (entry.roomId.isNotEmpty()) continue
                    if (myUid >= entry.uid) continue
                    val diff = abs(entry.elo - myElo)
                    if (diff > 150) continue
                    if (diff < bestDiff) { bestDiff = diff; bestOpponent = entry }
                }
                val opponent = bestOpponent ?: return
                val newRoomId = database.child("rooms").push().key ?: return
                transactionPending = true
                val opponentRef = queueRef.child(opponent.uid)

                val newRoom = OnlineRoom(
                    hostId = myUid, hostName = myName, hostElo = myElo, hostOnline = true,
                    guestId = opponent.uid, guestName = opponent.name, guestElo = opponent.elo, guestOnline = true,
                    status = "playing", isRanked = true
                )
                database.child("rooms").child(newRoomId).setValue(newRoom).addOnCompleteListener { roomTask ->
                    if (roomTask.isSuccessful) {
                        opponentRef.child("roomId").setValue(newRoomId).addOnCompleteListener { task ->
                            transactionPending = false
                            if (task.isSuccessful && !isMatched) {
                                isMatched = true
                                myEntryRef.removeValue()
                                onMatchFound(newRoomId, true)
                            } else {
                                database.child("rooms").child(newRoomId).removeValue()
                            }
                        }
                    } else {
                        transactionPending = false
                    }
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        queueRef.addValueEventListener(listener)
        onDispose { queueRef.removeEventListener(listener); if (!isMatched) myEntryRef.removeValue() }
    }

    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(modifier = Modifier.size(100.dp).graphicsLayer(rotationZ = rotation), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.size(80.dp), color = AppColors.AccentPrimary, strokeWidth = 8.dp)
        }
        Spacer(modifier = Modifier.height(48.dp))
        Text("ПОИСК СОПЕРНИКА", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMain)
        Spacer(modifier = Modifier.height(8.dp))
        Text("Ищем игрока с ELO от ${myElo - 150} до ${myElo + 150}", fontSize = 14.sp, color = AppColors.TextGrey)
        Spacer(modifier = Modifier.height(24.dp))
        Text("Убедитесь, что соперник тоже нажал 'Поиск'", fontSize = 12.sp, color = AppColors.DrawYellow, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(64.dp))
        OutlinedButton(onClick = onCancel, border = BorderStroke(1.dp, AppColors.TextGrey), shape = RoundedCornerShape(16.dp)) {
            Text("ОТМЕНА", color = AppColors.TextGrey, fontWeight = FontWeight.Bold)
        }
    }
}

// ============ ИГРА ОНЛАЙН ============
@Composable
fun OnlineGameScreen(roomId: String, isHost: Boolean, roomState: OnlineRoom?, onChoice: (Choice) -> Unit, onLeave: () -> Unit) {
    if (roomState == null) {
        Box(modifier = Modifier.fillMaxSize().background(AppColors.BgDark), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = AppColors.AccentPrimary)
        }
        return
    }
    var showLeaveDialog by remember { mutableStateOf(false) }

    if (showLeaveDialog) {
        Dialog(onDismissRequest = { showLeaveDialog = false }) {
            Column(modifier = Modifier.fillMaxWidth().modernCard(24).background(AppColors.BgDark).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ВНИМАНИЕ", fontSize = 22.sp, fontWeight = FontWeight.Black, color = AppColors.LoseRed)
                Spacer(modifier = Modifier.height(16.dp))
                if (roomState.isRanked) Text("Выход из рейтингового матча приведет к потере 25 ELO.", fontSize = 16.sp, color = AppColors.TextMain, textAlign = TextAlign.Center)
                else Text("Вы действительно хотите покинуть комнату?", fontSize = 16.sp, color = AppColors.TextMain, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showLeaveDialog = false }, modifier = Modifier.weight(1f).height(50.dp), border = BorderStroke(1.dp, AppColors.TextGrey)) {
                        Text("Остаться", color = AppColors.TextMain, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { showLeaveDialog = false; onLeave() }, modifier = Modifier.weight(1f).height(50.dp), colors = ButtonDefaults.buttonColors(containerColor = AppColors.LoseRed)) {
                        Text("Выйти", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (roomState.status == "waiting") {
        Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).padding(24.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("ОЖИДАНИЕ СОПЕРНИКА", fontSize = 24.sp, color = AppColors.AccentPrimary, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(24.dp))
            if (roomState.isRanked) {
                Text("Соперник еще не найден...", fontSize = 16.sp, color = AppColors.TextGrey)
                Spacer(modifier = Modifier.height(32.dp)); CircularProgressIndicator(color = AppColors.AccentPrimary)
            } else {
                Text("Сообщите другу код комнаты:", fontSize = 16.sp, color = AppColors.TextGrey)
                Spacer(modifier = Modifier.height(8.dp))
                Text(roomId, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = AppColors.TextMain)
                Spacer(modifier = Modifier.height(32.dp)); CircularProgressIndicator(color = AppColors.AccentPrimary)
            }
            Spacer(modifier = Modifier.height(48.dp))
            Text("ОТМЕНА", color = AppColors.LoseRed, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { showLeaveDialog = true })
        }
        return
    }

    val isMyTurn = (isHost && roomState.hostChoice.isEmpty()) || (!isHost && roomState.guestChoice.isEmpty())
    val myChoiceStr = if (isHost) roomState.hostChoice else roomState.guestChoice
    val oppChoiceStr = if (isHost) roomState.guestChoice else roomState.hostChoice
    val myScore = if (isHost) roomState.hostScore else roomState.guestScore
    val oppScore = if (isHost) roomState.guestScore else roomState.hostScore
    val oppName = if (isHost) roomState.guestName else roomState.hostName

    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding()) {
        Spacer(modifier = Modifier.statusBarsPadding())
        Row(modifier = Modifier.fillMaxWidth().padding(20.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("ВЫ: $myScore", color = AppColors.WinGreen, fontWeight = FontWeight.Bold, fontSize = 20.sp)
            Text("РАУНД ${roomState.round}/5", color = AppColors.TextMain, fontWeight = FontWeight.Bold)
            Text("$oppName: $oppScore", color = AppColors.LoseRed, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (isMyTurn) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ТВОЙ ХОД", color = AppColors.AccentPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    Spacer(modifier = Modifier.height(32.dp))
                    Row(modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically) {
                        ChoiceCard("КАМЕНЬ") { onChoice(Choice.ROCK) }
                        ChoiceCard("НОЖНИЦЫ") { onChoice(Choice.SCISSORS) }
                        ChoiceCard("БУМАГА") { onChoice(Choice.PAPER) }
                    }
                }
            } else if (myChoiceStr.isNotEmpty() && oppChoiceStr.isEmpty()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ХОД СОПЕРНИКА...", color = AppColors.TextGrey, fontSize = 20.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(16.dp)); CircularProgressIndicator(color = AppColors.AccentPrimary)
                }
            } else if (myChoiceStr.isNotEmpty() && oppChoiceStr.isNotEmpty()) {
                val myChoiceEnum = Choice.valueOf(myChoiceStr)
                val oppChoiceEnum = Choice.valueOf(oppChoiceStr)
                val result = determineResult(myChoiceEnum, oppChoiceEnum)
                val resultText = when (result) { GameResult.WIN -> "ТЫ ПОБЕДИЛ!"; GameResult.LOSE -> "ТЫ ПРОИГРАЛ"; GameResult.DRAW -> "НИЧЬЯ" }
                val resultColor = when (result) { GameResult.WIN -> AppColors.WinGreen; GameResult.LOSE -> AppColors.LoseRed; GameResult.DRAW -> AppColors.DrawYellow }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(resultText, color = resultColor, fontSize = 32.sp, fontWeight = FontWeight.Black)
                    Spacer(modifier = Modifier.height(32.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Вы", color = AppColors.TextGrey)
                            Text(myChoiceEnum.displayName, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                color = if (result == GameResult.WIN) AppColors.WinGreen else AppColors.TextMain)
                        }
                        Text("VS", fontSize = 18.sp, color = AppColors.TextGrey, modifier = Modifier.padding(top = 16.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Враг", color = AppColors.TextGrey)
                            Text(oppChoiceEnum.displayName, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                color = if (result == GameResult.LOSE) AppColors.LoseRed else AppColors.TextMain)
                        }
                    }
                    Spacer(modifier = Modifier.height(32.dp))
                    Text("Ожидание следующего раунда...", color = AppColors.TextGrey)
                }
            }
        }
        TextButton(onClick = { showLeaveDialog = true }, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp)) {
            Text("ПОКИНУТЬ ИГРУ", color = AppColors.LoseRed, fontWeight = FontWeight.Bold)
        }
    }
}

// ============ ЭКРАН СЛОЖНОСТИ ============
@Composable
fun DifficultySelectScreen(onDifficultySelected: (BotDifficulty) -> Unit, onBack: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding()) {
        Spacer(modifier = Modifier.statusBarsPadding())
        TopBar(title = "СЛОЖНОСТЬ", leftContent = {
            Text("НАЗАД", fontSize = 14.sp, color = AppColors.TextGrey, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onBack() })
        })
        Column(modifier = Modifier.fillMaxSize().padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            DifficultyCard("ЛЕГКО", "Бот делает случайные ходы", AppColors.WinGreen) { onDifficultySelected(BotDifficulty.EASY) }
            Spacer(modifier = Modifier.height(16.dp))
            DifficultyCard("СРЕДНЕ", "Бот иногда предугадывает", AppColors.DrawYellow) { onDifficultySelected(BotDifficulty.NORMAL) }
            Spacer(modifier = Modifier.height(16.dp))
            DifficultyCard("СЛОЖНО", "Бот анализирует ваши ходы", AppColors.LoseRed) { onDifficultySelected(BotDifficulty.HARD) }
        }
    }
}

// ============ ОНЛАЙН-ЛОББИ ============
@Composable
fun OnlineLobbyScreen(onBack: () -> Unit, onCreateRoom: () -> Unit, onJoinRoom: (String) -> Unit) {
    var roomCode by remember { mutableStateOf("") }
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding()) {
        Spacer(modifier = Modifier.statusBarsPadding())
        TopBar(title = "ОНЛАЙН С ДРУГОМ", leftContent = {
            Text("НАЗАД", fontSize = 14.sp, color = AppColors.TextGrey, fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable { onBack() })
        })
        Column(modifier = Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(modifier = Modifier.height(40.dp))
            Button(onClick = onCreateRoom,
                modifier = Modifier.width(320.dp).height(64.dp).clip(RoundedCornerShape(20.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentPrimary)) {
                Text("СОЗДАТЬ КОМНАТУ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Spacer(modifier = Modifier.height(32.dp))
            Text("ИЛИ ВОЙТИ ПО КОДУ", color = AppColors.TextGrey, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedTextField(value = roomCode,
                onValueChange = { if (it.length <= 4) roomCode = it.filter { c -> c.isDigit() } },
                label = { Text("Код комнаты") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(320.dp), shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = AppColors.TextMain, unfocusedTextColor = AppColors.TextMain,
                    focusedBorderColor = AppColors.AccentPrimary, unfocusedBorderColor = AppColors.SurfaceLight))
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = { if (roomCode.length == 4) onJoinRoom(roomCode) },
                modifier = Modifier.width(320.dp).height(64.dp).clip(RoundedCornerShape(20.dp)),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.WinGreen)) {
                Text("ПОДКЛЮЧИТЬСЯ", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

// ============ РЕЗУЛЬТАТ МАТЧА ============
@Composable
fun MatchResultScreen(playerScore: Int, botScore: Int, isRanked: Boolean, oldElo: Int, newElo: Int, xpEarned: Int, onPlayAgain: () -> Unit, onLobby: () -> Unit) {
    val isWin = playerScore > botScore
    val isDraw = playerScore == botScore
    val title = when { isWin -> "ПОБЕДА"; isDraw -> "НИЧЬЯ"; else -> "ПОРАЖЕНИЕ" }
    val color = when { isWin -> AppColors.WinGreen; isDraw -> AppColors.DrawYellow; else -> AppColors.LoseRed }
    val eloChange = newElo - oldElo
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).padding(24.dp).navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(title, fontSize = 48.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Spacer(modifier = Modifier.height(16.dp))
        Text("$playerScore : $botScore", fontSize = 64.sp, fontWeight = FontWeight.ExtraBold, color = AppColors.TextMain)
        if (xpEarned > 0) {
            Spacer(modifier = Modifier.height(24.dp))
            Box(modifier = Modifier.modernCard(12).padding(horizontal = 24.dp, vertical = 12.dp)) {
                Text("+$xpEarned XP", color = AppColors.DrawYellow, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (isRanked) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(modifier = Modifier.modernCard(16).padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("ELO: $newElo", color = AppColors.TextMain, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.width(12.dp))
                val deltaText = if (eloChange > 0) "+$eloChange" else if (eloChange < 0) "$eloChange" else "0"
                val deltaColor = if (eloChange > 0) AppColors.WinGreen else if (eloChange < 0) AppColors.LoseRed else AppColors.TextGrey
                Text(deltaText, color = deltaColor, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(48.dp))
        Button(onClick = onPlayAgain, modifier = Modifier.width(280.dp).height(60.dp).clip(RoundedCornerShape(18.dp)),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentPrimary)) {
            Text("ИГРАТЬ СНОВА", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onLobby, modifier = Modifier.width(280.dp).height(60.dp).clip(RoundedCornerShape(18.dp)),
            border = BorderStroke(2.dp, AppColors.TextGrey)) {
            Text("В МЕНЮ", color = AppColors.TextGrey, fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }
    }
}

// ============ ПРОФИЛЬ ============
@Composable
fun ProfileScreen(nickname: String, avatarId: Int, currentElo: Int, wins: Int, losses: Int, bestStreak: Int,
                  currentLevel: Int, xpInCurrentLevel: Int, onEditProfile: () -> Unit, onBack: () -> Unit, onRating: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).verticalScroll(rememberScrollState()).padding(bottom = 24.dp).navigationBarsPadding()) {
        Spacer(modifier = Modifier.statusBarsPadding())
        TopBar(leftContent = {
            Text("НАЗАД", fontSize = 14.sp, color = AppColors.TextGrey, fontWeight = FontWeight.Black,
                modifier = Modifier.clickable { onBack() }, letterSpacing = 1.sp)
        })
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(modifier = Modifier.clickable { onEditProfile() }) {
                UserAvatar(nickname, avatarId, size = 100)
                Box(modifier = Modifier.size(28.dp).background(AppColors.AccentPrimary, CircleShape).align(Alignment.BottomEnd),
                    contentAlignment = Alignment.Center) {
                    Text("✎", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(nickname, fontSize = 28.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 1.sp)
            Text("УРОВЕНЬ $currentLevel", fontSize = 16.sp, color = AppColors.AccentPrimary, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(24.dp))
            Column(modifier = Modifier.width(280.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("ОПЫТ", color = AppColors.TextGrey, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text("$xpInCurrentLevel / 500 XP", color = AppColors.DrawYellow, fontSize = 12.sp, fontWeight = FontWeight.Black)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(6.dp)).background(AppColors.SurfaceLight)) {
                    val animatedXp by animateFloatAsState(xpInCurrentLevel / 500f, tween(1000), label = "xpAnim")
                    Box(modifier = Modifier.fillMaxWidth(animatedXp).fillMaxHeight().background(AppColors.DrawYellow))
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
        Column(modifier = Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("ПОБЕДЫ", "$wins", AppColors.WinGreen, Modifier.weight(1f))
                StatCard("ПОРАЖ.", "$losses", AppColors.LoseRed, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("СЕРИЯ", "$bestStreak", AppColors.DrawYellow, Modifier.weight(1f))
                StatCard("РЕЙТИНГ", "$currentElo", Color.White, Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(32.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(modifier = Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp)), onClick = onRating,
                    border = BorderStroke(1.dp, AppColors.TextGrey)) { Text("ЛИДЕРЫ", color = Color.White, fontWeight = FontWeight.Bold) }
                OutlinedButton(modifier = Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(16.dp)), onClick = onEditProfile,
                    border = BorderStroke(1.dp, AppColors.TextGrey)) { Text("ИЗМЕНИТЬ", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

// ============ РЕЙТИНГ ============
@Composable
fun RatingScreen(myUid: String, database: DatabaseReference, onBack: () -> Unit) {
    var leaderboard by remember { mutableStateOf<List<LeaderboardEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val ref = database.child("users")
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val list = mutableListOf<LeaderboardEntry>()
                for (child in snapshot.children) {
                    val name = child.child("nickname").getValue(String::class.java) ?: "Unknown"
                    val elo = child.child("elo").getValue(Int::class.java) ?: 1000
                    val av = child.child("avatarId").getValue(Int::class.java) ?: 0
                    list.add(LeaderboardEntry(name = name, score = elo, avatarId = av, isCurrentUser = child.key == myUid))
                }
                leaderboard = list.sortedByDescending { it.score }.mapIndexed { i, e -> e.copy(rank = i + 1) }
                isLoading = false
            }
            override fun onCancelled(error: DatabaseError) { isLoading = false }
        }
        ref.addValueEventListener(listener)
        onDispose { ref.removeEventListener(listener) }
    }
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding()) {
        Spacer(modifier = Modifier.statusBarsPadding())
        TopBar(title = "ТАБЛИЦА ЛИДЕРОВ", leftContent = {
            Text("НАЗАД", fontSize = 14.sp, color = AppColors.TextGrey, fontWeight = FontWeight.Black,
                modifier = Modifier.clickable { onBack() })
        })
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
            Text("#", color = AppColors.TextGrey, modifier = Modifier.width(40.dp), fontWeight = FontWeight.Bold)
            Text("ИГРОК", color = AppColors.TextGrey, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold)
            Text("ELO", color = AppColors.TextGrey, fontWeight = FontWeight.Bold)
        }
        if (isLoading) Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = AppColors.AccentPrimary) }
        else if (leaderboard.isEmpty()) Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Пока нет игроков в рейтинге", color = AppColors.TextGrey) }
        else LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
            itemsIndexed(leaderboard) { index, leader ->
                var visible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { delay(index * 50L); visible = true }
                AnimatedVisibility(visible = visible, enter = fadeIn() + slideInVertically()) {
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).modernCard(16)
                        .background(if (leader.isCurrentUser) AppColors.AccentPrimary.copy(alpha = 0.15f) else Color.Transparent)
                        .padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${leader.rank}", color = if (leader.rank <= 3) AppColors.DrawYellow else AppColors.TextGrey,
                            fontWeight = FontWeight.Black, fontSize = 20.sp, modifier = Modifier.width(40.dp))
                        UserAvatar(leader.name, leader.avatarId, size = 36)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(leader.name, color = AppColors.TextMain,
                            fontWeight = if (leader.isCurrentUser) FontWeight.Black else FontWeight.Medium,
                            modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Text("${leader.score}", color = AppColors.AccentPrimary, fontWeight = FontWeight.Black, fontSize = 18.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

// ============ ИГРА С БОТОМ ============
@Composable
fun GameScreen(round: Int, maxRounds: Int, streak: Int, playerScore: Int, botScore: Int,
               isRanked: Boolean, opponentName: String, onChoice: (Choice) -> Unit, onLeave: () -> Unit) {
    var timeLeft by remember { mutableIntStateOf(10) }
    val haptic = LocalHapticFeedback.current
    var showLeaveDialog by remember { mutableStateOf(false) }
    LaunchedEffect(round) {
        timeLeft = 10
        while (timeLeft > 0) { delay(1000L); timeLeft-- }
        if (timeLeft == 0) onChoice(Choice.values().random())
    }
    Column(modifier = Modifier.fillMaxSize().background(AppColors.BgDark).navigationBarsPadding()) {
        Spacer(modifier = Modifier.statusBarsPadding())
        Row(modifier = Modifier.fillMaxWidth().padding(20.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(if (isRanked) "РЕЙТИНГОВЫЙ" else "РАУНД $round/$maxRounds",
                    color = if(isRanked) AppColors.AccentPrimary else AppColors.TextMain, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (isRanked) Text("Против: $opponentName", color = AppColors.TextGrey, fontSize = 12.sp)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedContent(targetState = playerScore,
                    transitionSpec = { slideInVertically { -it } + fadeIn() togetherWith slideOutVertically { it } + fadeOut() },
                    label = "scoreAnim") { score -> Text("$score", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = AppColors.WinGreen) }
                Text(" : ", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = AppColors.TextGrey)
                AnimatedContent(targetState = botScore,
                    transitionSpec = { slideInVertically { -it } + fadeIn() togetherWith slideOutVertically { it } + fadeOut() },
                    label = "scoreAnim2") { score -> Text("$score", fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = AppColors.LoseRed) }
            }
            Box(modifier = Modifier.size(56.dp).background(AppColors.Surface, CircleShape), contentAlignment = Alignment.Center) {
                Text("$timeLeft", fontSize = 22.sp, color = if(timeLeft <= 3) AppColors.LoseRed else AppColors.TextMain, fontWeight = FontWeight.Bold)
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(6.dp).background(AppColors.Surface)) {
            Box(modifier = Modifier.fillMaxWidth(round.toFloat() / maxRounds).fillMaxHeight().background(PrimaryGradient))
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically) {
                ChoiceCard("КАМЕНЬ") { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onChoice(Choice.ROCK) }
                ChoiceCard("НОЖНИЦЫ") { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onChoice(Choice.SCISSORS) }
                ChoiceCard("БУМАГА") { haptic.performHapticFeedback(HapticFeedbackType.LongPress); onChoice(Choice.PAPER) }
            }
        }
        TextButton(onClick = { showLeaveDialog = true }, modifier = Modifier.align(Alignment.CenterHorizontally).padding(bottom = 24.dp)) {
            Text("ПОКИНУТЬ ИГРУ", color = AppColors.LoseRed, fontWeight = FontWeight.Bold)
        }
    }
    if (showLeaveDialog) {
        Dialog(onDismissRequest = { showLeaveDialog = false }) {
            Column(modifier = Modifier.fillMaxWidth().modernCard(24).background(AppColors.BgDark).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ВНИМАНИЕ", fontSize = 22.sp, fontWeight = FontWeight.Black, color = AppColors.LoseRed)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Вы действительно хотите покинуть игру?", fontSize = 16.sp, color = AppColors.TextMain, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(24.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = { showLeaveDialog = false }, modifier = Modifier.weight(1f).height(50.dp), border = BorderStroke(1.dp, AppColors.TextGrey)) {
                        Text("Остаться", color = AppColors.TextMain, fontWeight = FontWeight.Bold)
                    }
                    Button(onClick = { showLeaveDialog = false; onLeave() }, modifier = Modifier.weight(1f).height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.LoseRed)) {
                        Text("Выйти", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// ============ РЕЗУЛЬТАТ РАУНДА ============
@Composable
fun RoundResultScreen(playerChoice: Choice, botChoice: Choice, result: GameResult, round: Int, maxRounds: Int,
                      playerScore: Int, botScore: Int, onNext: () -> Unit) {
    val title = when (result) { GameResult.WIN -> "ТЫ ПОБЕДИЛ!"; GameResult.LOSE -> "ТЫ ПРОИГРАЛ"; GameResult.DRAW -> "НИЧЬЯ" }
    val color = when (result) { GameResult.WIN -> AppColors.WinGreen; GameResult.LOSE -> AppColors.LoseRed; GameResult.DRAW -> AppColors.DrawYellow }
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(result) {
        if (result == GameResult.LOSE) {
            shakeOffset.animateTo(10f, tween(50)); shakeOffset.animateTo(-10f, tween(50))
            shakeOffset.animateTo(10f, tween(50)); shakeOffset.animateTo(0f, tween(50))
        }
    }
    Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)), contentAlignment = Alignment.Center) {
        AnimatedVisibility(visible = true, enter = scaleIn(spring(dampingRatio = 0.7f, stiffness = 200f)) + fadeIn()) {
            Column(modifier = Modifier.width(320.dp).offset(x = shakeOffset.value.dp).modernCard(28).padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, fontSize = 28.sp, fontWeight = FontWeight.Black, color = color)
                Spacer(modifier = Modifier.height(32.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(32.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(playerChoice.displayName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMain)
                    Text("VS", fontSize = 14.sp, color = AppColors.TextGrey, fontWeight = FontWeight.Bold)
                    Text(botChoice.displayName, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMain)
                }
                Spacer(modifier = Modifier.height(32.dp))
                Text("$playerScore : $botScore", color = AppColors.TextMain, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                Spacer(modifier = Modifier.height(32.dp))
                Button(onClick = onNext, modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentPrimary)) {
                    Text(if (round < maxRounds) "СЛЕДУЮЩИЙ РАУНД" else "ИТОГИ МАТЧА", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}