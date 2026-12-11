package com.example.knb

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Outline
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.knb.ui.theme.KNBTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlin.math.max
import kotlin.random.Random

// ============ ЭКРАН АВТОРА ============
class AuthorActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(AndroidColor.parseColor("#0B1120"))
            val pad = (32 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, pad)
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
        root.addView(Space(this).apply { layoutParams = LinearLayout.LayoutParams(0, 0, 1f) })
        val sizePx = (160 * resources.displayMetrics.density).toInt()
        val avatar = ImageView(this).apply {
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
            setImageResource(R.mipmap.ic_launcher)
            setBackgroundColor(AndroidColor.parseColor("#1E293B"))
            val inner = (40 * resources.displayMetrics.density).toInt()
            setPadding(inner, inner, inner, inner)
            scaleType = ImageView.ScaleType.FIT_CENTER
            clipToOutline = true
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) { outline.setOval(0, 0, view.width, view.height) }
            }
            contentDescription = "Фото автора проекта"
        }
        root.addView(avatar)
        root.addView(TextView(this).apply {
            text = "ИНДИВИДУАЛЬНЫЙ ПРОЕКТ"
            setTextColor(AndroidColor.parseColor("#6366F1"))
            textSize = 14f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            letterSpacing = 0.15f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = (24 * resources.displayMetrics.density).toInt() }
        })
        val descriptionText = """
            Индивидуальный проект на тему
            «Камень-Ножницы-Бумага»
            по дисциплине
            «МДК.01.03. Разработка мобильных приложений».

            Проект подготовил
            студент группы 407-ИС-23
            Бойко Ярослав Сергеевич.

            Руководитель проекта
            Кусков Фёдор Витальевич
        """.trimIndent()
        root.addView(TextView(this).apply {
            text = descriptionText
            setTextColor(AndroidColor.parseColor("#F8FAFC"))
            textSize = 15f
            gravity = Gravity.CENTER
            setLineSpacing(0f, 1.3f)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = (16 * resources.displayMetrics.density).toInt() }
        })
        root.addView(Space(this).apply { layoutParams = LinearLayout.LayoutParams(0, 0, 1f) })
        val backBtn = TextView(this).apply {
            text = "НАЗАД"
            setTextColor(AndroidColor.WHITE)
            textSize = 16f
            setTypeface(typeface, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
            letterSpacing = 0.1f
            isClickable = true
            isFocusable = true
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 20 * resources.displayMetrics.density
                setColor(AndroidColor.parseColor("#6366F1"))
            }
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (60 * resources.displayMetrics.density).toInt())
            setOnClickListener { finish() }
        }
        root.addView(backBtn)
        setContentView(root)
    }
}

// ============ ГЛАВНАЯ ACTIVITY ============
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KNBTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = AppColors.BgDark) { AppRoot() }
            }
        }
    }
}

// ============ ДИАЛОГ ПРОФИЛЯ ============
@Composable
fun EditProfileDialog(currentName: String, currentAvatarId: Int, onSave: (String, Int) -> Unit, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(currentName) }
    var selectedAvatar by remember { mutableIntStateOf(currentAvatarId) }
    Dialog(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().modernCard(28).background(AppColors.BgDark).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("ПРОФИЛЬ", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, letterSpacing = 1.sp)
            Spacer(modifier = Modifier.height(24.dp))
            OutlinedTextField(value = name, onValueChange = { if (it.length <= 15) name = it },
                label = { Text("Твой никнейм") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = AppColors.AccentPrimary, unfocusedBorderColor = AppColors.SurfaceLight))
            Spacer(modifier = Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                AvatarGradients.forEachIndexed { index, gradient ->
                    Box(modifier = Modifier.size(48.dp).background(gradient, CircleShape)
                        .border(width = if (selectedAvatar == index) 3.dp else 0.dp,
                            color = if (selectedAvatar == index) Color.White else Color.Transparent, shape = CircleShape)
                        .clickable { selectedAvatar = index }, contentAlignment = Alignment.Center) {
                        if (selectedAvatar == index) Text("OK", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                    }
                }
            }
            Spacer(modifier = Modifier.height(32.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(50.dp), border = BorderStroke(1.dp, AppColors.TextGrey)) {
                    Text("Отмена", color = AppColors.TextGrey, fontWeight = FontWeight.Bold)
                }
                Button(onClick = { if (name.isNotBlank()) onSave(name, selectedAvatar) },
                    modifier = Modifier.weight(1f).height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentPrimary)) {
                    Text("Сохранить", color = Color.White, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

// ============ ГЛАВНЫЙ КОНТРОЛЛЕР ============
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("knb_prefs", Context.MODE_PRIVATE) }
    val auth = remember { FirebaseAuth.getInstance() }
    val database = remember { FirebaseDatabase.getInstance().reference }
    var myUid by remember { mutableStateOf("") }

    var nickname by remember { mutableStateOf(prefs.getString("nickname", "PlayerOne") ?: "PlayerOne") }
    var avatarId by remember { mutableIntStateOf(prefs.getInt("avatar_id", 0)) }
    var currentElo by remember { mutableIntStateOf(prefs.getInt("elo", 1000)) }
    var totalWins by remember { mutableIntStateOf(prefs.getInt("wins", 0)) }
    var totalLosses by remember { mutableIntStateOf(prefs.getInt("losses", 0)) }
    var bestStreak by remember { mutableIntStateOf(prefs.getInt("best_streak", 0)) }
    var totalXp by remember { mutableIntStateOf(prefs.getInt("xp", 0)) }

    val currentLevel = (totalXp / 500) + 1
    val xpInCurrentLevel = totalXp % 500

    fun syncUserToFirebase(uid: String, name: String, avId: Int, elo: Int, wins: Int, losses: Int, xp: Int) {
        if (uid.isEmpty()) return
        val userMap = mapOf("nickname" to name, "avatarId" to avId, "elo" to elo,
            "wins" to wins, "losses" to losses, "xp" to xp)
        database.child("users").child(uid).setValue(userMap)
    }

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            auth.signInAnonymously().addOnSuccessListener {
                myUid = it.user?.uid ?: ""
                syncUserToFirebase(myUid, nickname, avatarId, currentElo, totalWins, totalLosses, totalXp)
            }
        } else {
            myUid = auth.currentUser!!.uid
            syncUserToFirebase(myUid, nickname, avatarId, currentElo, totalWins, totalLosses, totalXp)
        }
    }

    LaunchedEffect(Unit) { database.child("rooms").keepSynced(true) }

    DisposableEffect(myUid) {
        if (myUid.isEmpty()) return@DisposableEffect onDispose {}
        val userRef = database.child("users").child(myUid)
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val dbElo = snapshot.child("elo").getValue(Int::class.java) ?: currentElo
                val dbWins = snapshot.child("wins").getValue(Int::class.java) ?: totalWins
                val dbLosses = snapshot.child("losses").getValue(Int::class.java) ?: totalLosses
                val dbXp = snapshot.child("xp").getValue(Int::class.java) ?: totalXp
                if (dbElo != currentElo || dbWins != totalWins || dbLosses != totalLosses || dbXp != totalXp) {
                    currentElo = dbElo; totalWins = dbWins; totalLosses = dbLosses; totalXp = dbXp
                    prefs.edit().putInt("elo", currentElo).putInt("wins", totalWins)
                        .putInt("losses", totalLosses).putInt("xp", totalXp).apply()
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        userRef.addValueEventListener(listener)
        onDispose { userRef.removeEventListener(listener) }
    }

    var screen by remember { mutableStateOf(Screen.LOBBY) }
    var round by remember { mutableIntStateOf(1) }
    val maxRounds = 5
    var streak by remember { mutableIntStateOf(0) }
    var playerScore by remember { mutableIntStateOf(0) }
    var botScore by remember { mutableIntStateOf(0) }
    var playerChoice by remember { mutableStateOf<Choice?>(null) }
    var botChoice by remember { mutableStateOf<Choice?>(null) }
    var lastResult by remember { mutableStateOf<GameResult?>(null) }
    var isRankedMode by remember { mutableStateOf(false) }
    var oldEloForMatch by remember { mutableIntStateOf(1000) }
    var newEloForMatch by remember { mutableIntStateOf(1000) }
    var xpForMatch by remember { mutableIntStateOf(0) }
    var selectedDifficulty by remember { mutableStateOf(BotDifficulty.NORMAL) }
    var opponentName by remember { mutableStateOf("Соперник") }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showOpponentLeftDialog by remember { mutableStateOf(false) }
    var roomId by remember { mutableStateOf("") }
    var isHost by remember { mutableStateOf(false) }
    var roomState by remember { mutableStateOf<OnlineRoom?>(null) }
    var isCreatingRoom by remember { mutableStateOf(false) }
    var isJoiningRoom by remember { mutableStateOf(false) }

    DisposableEffect(roomId) {
        if (roomId.isEmpty()) return@DisposableEffect onDispose {}
        val roomRef = database.child("rooms").child(roomId)
        val onlineKey = if (isHost) "hostOnline" else "guestOnline"
        val onlineRef = roomRef.child(onlineKey)
        onlineRef.onDisconnect().setValue(false)
        onlineRef.setValue(true)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val room = snapshot.getValue(OnlineRoom::class.java) ?: return
                roomState = room

                if (room.status == "abandoned" && screen != Screen.LOBBY && screen != Screen.ONLINE_RESULT) {
                    showOpponentLeftDialog = true; return
                }

                val oppExists = if (isHost) room.guestId.isNotEmpty() else room.hostId.isNotEmpty()
                val oppOnline = if (isHost) room.guestOnline else room.hostOnline
                if (room.status == "playing" && oppExists && !oppOnline && screen == Screen.ONLINE_GAME) {
                    showOpponentLeftDialog = true; return
                }

                if (room.hostChoice.isNotEmpty() && room.guestChoice.isNotEmpty() && room.status == "playing" && isHost) {
                    val hChoice = Choice.valueOf(room.hostChoice)
                    val gChoice = Choice.valueOf(room.guestChoice)
                    var newHostScore = room.hostScore
                    var newGuestScore = room.guestScore
                    if (hChoice != gChoice) {
                        if ((hChoice == Choice.ROCK && gChoice == Choice.SCISSORS) ||
                            (hChoice == Choice.PAPER && gChoice == Choice.ROCK) ||
                            (hChoice == Choice.SCISSORS && gChoice == Choice.PAPER)
                        ) newHostScore++ else newGuestScore++
                    }
                    val capturedRound = room.round
                    Handler(Looper.getMainLooper()).postDelayed({
                        roomRef.runTransaction(object : Transaction.Handler {
                            override fun doTransaction(currentData: MutableData): Transaction.Result {
                                if (currentData.value == null) return Transaction.abort()
                                val status = currentData.child("status").getValue(String::class.java)
                                val curRound = currentData.child("round").getValue(Int::class.java) ?: 1
                                if (status != "playing" || curRound != capturedRound) return Transaction.abort()
                                currentData.child("hostChoice").value = ""
                                currentData.child("guestChoice").value = ""
                                currentData.child("hostScore").value = newHostScore
                                currentData.child("guestScore").value = newGuestScore
                                if (capturedRound >= 5) currentData.child("status").value = "finished"
                                else currentData.child("round").value = capturedRound + 1
                                return Transaction.success(currentData)
                            }
                            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {}
                        })
                    }, 3500)
                } else if (room.status == "finished" && screen != Screen.ONLINE_RESULT) {
                    if (isRankedMode) {
                        val myFinalScore = if (isHost) room.hostScore else room.guestScore
                        val oppFinalScore = if (isHost) room.guestScore else room.hostScore
                        val oppElo = if (isHost) room.guestElo else room.hostElo
                        val isWin = myFinalScore > oppFinalScore
                        val isDraw = myFinalScore == oppFinalScore
                        val eloChange = calculateEloChange(currentElo, oppElo, isWin, isDraw)
                        newEloForMatch = max(0, currentElo + eloChange)
                        currentElo = newEloForMatch
                        totalXp += 50
                        prefs.edit().putInt("elo", currentElo).putInt("xp", totalXp).apply()
                        syncUserToFirebase(myUid, nickname, avatarId, currentElo, totalWins, totalLosses, totalXp)
                    }
                    screen = Screen.ONLINE_RESULT
                }
            }
            override fun onCancelled(error: DatabaseError) {}
        }
        roomRef.addValueEventListener(listener)
        onDispose {
            roomRef.removeEventListener(listener)
            onlineRef.onDisconnect().cancel()
        }
    }

    fun startGame(ranked: Boolean) {
        round = 1; playerScore = 0; botScore = 0; isRankedMode = ranked
        oldEloForMatch = currentElo; newEloForMatch = currentElo; xpForMatch = 0
        screen = Screen.GAME
    }

    if (showOpponentLeftDialog) {
        Box(modifier = Modifier.fillMaxSize().background(AppColors.BgDark), contentAlignment = Alignment.Center) {
            Column(modifier = Modifier.width(320.dp).modernCard(24).background(AppColors.BgDark).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("МАТЧ ОТМЕНЕН", fontSize = 24.sp, fontWeight = FontWeight.Black, color = AppColors.LoseRed)
                Spacer(modifier = Modifier.height(24.dp))
                Text("Противник покинул матч.", fontSize = 18.sp, color = AppColors.TextMain, textAlign = TextAlign.Center)
                Text("Вы возвращены в лобби.", fontSize = 16.sp, color = AppColors.TextGrey, textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.height(32.dp))
                Button(onClick = { showOpponentLeftDialog = false; roomId = ""; roomState = null; screen = Screen.LOBBY },
                    modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp)),
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.AccentPrimary)) {
                    Text("ПОНЯТНО", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
        }
        return
    }

    AnimatedContent(targetState = screen, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "screen") { targetScreen ->
        when (targetScreen) {
            Screen.LOBBY -> LobbyScreen(nickname, avatarId, currentElo,
                onPlayClassic = { screen = Screen.DIFFICULTY_SELECT },
                onPlayRanked = { if (myUid.isEmpty()) Toast.makeText(context, "Подключение...", Toast.LENGTH_SHORT).show() else screen = Screen.MATCHMAKING },
                onPlayOnline = { if (myUid.isEmpty()) Toast.makeText(context, "Подключение...", Toast.LENGTH_SHORT).show() else screen = Screen.ONLINE_LOBBY },
                onProfile = { screen = Screen.PROFILE },
                onRating = { screen = Screen.RATING },
                onOpenAuthor = { context.startActivity(Intent(context, AuthorActivity::class.java)) })

            Screen.DIFFICULTY_SELECT -> DifficultySelectScreen(
                onDifficultySelected = { diff -> selectedDifficulty = diff; startGame(false) },
                onBack = { screen = Screen.LOBBY })

            Screen.MATCHMAKING -> MatchmakingScreen(myUid, currentElo, nickname, database,
                onMatchFound = { id, host ->
                    roomState = null; roomId = id; isHost = host; isRankedMode = true; oldEloForMatch = currentElo; screen = Screen.ONLINE_GAME
                },
                onCancel = { screen = Screen.LOBBY })

            Screen.GAME -> GameScreen(round, maxRounds, streak, playerScore, botScore, isRankedMode, opponentName,
                onChoice = { choice ->
                    if (screen == Screen.GAME) {
                        val diff = if (isRankedMode) BotDifficulty.HARD else selectedDifficulty
                        val bot = chooseBotMove(diff, playerChoice)
                        val result = determineResult(choice, bot)
                        playerChoice = choice; botChoice = bot; lastResult = result
                        if (result == GameResult.WIN) {
                            playerScore++; streak++
                            if (streak > bestStreak) { bestStreak = streak; prefs.edit().putInt("best_streak", bestStreak).apply() }
                        } else if (result == GameResult.LOSE) { botScore++; streak = 0 }
                        screen = Screen.ROUND_RESULT
                    }
                },
                onLeave = { screen = Screen.LOBBY })

            Screen.ROUND_RESULT -> RoundResultScreen(playerChoice!!, botChoice!!, lastResult!!, round, maxRounds, playerScore, botScore, onNext = {
                if (round < maxRounds) { round++; screen = Screen.GAME }
                else {
                    val prefsEditor = prefs.edit()
                    xpForMatch = when { playerScore > botScore -> 50; playerScore < botScore -> 10; else -> 20 }
                    totalXp += xpForMatch; prefsEditor.putInt("xp", totalXp)
                    if (playerScore > botScore) { totalWins++; prefsEditor.putInt("wins", totalWins) }
                    else if (playerScore < botScore) { totalLosses++; prefsEditor.putInt("losses", totalLosses) }
                    prefsEditor.apply()
                    screen = Screen.MATCH_RESULT
                }
            })

            Screen.MATCH_RESULT -> MatchResultScreen(playerScore, botScore, isRankedMode, oldEloForMatch, newEloForMatch, xpForMatch,
                onPlayAgain = { if (isRankedMode) screen = Screen.MATCHMAKING else startGame(false) },
                onLobby = { screen = Screen.LOBBY })

            Screen.ONLINE_LOBBY -> OnlineLobbyScreen(
                onBack = { screen = Screen.LOBBY },
                onCreateRoom = {
                    if (!isCreatingRoom) {
                        isCreatingRoom = true
                        val code = Random.nextInt(1000, 10000).toString()
                        val roomRef = database.child("rooms").child(code)

                        val newRoom = OnlineRoom(
                            hostId = myUid, hostName = nickname, hostElo = currentElo, hostOnline = true,
                            status = "waiting", isRanked = false
                        )

                        roomRef.setValue(newRoom).addOnCompleteListener { task ->
                            isCreatingRoom = false
                            if (task.isSuccessful) {
                                roomState = null
                                roomId = code; isHost = true; isRankedMode = false
                                screen = Screen.ONLINE_GAME
                            } else {
                                Toast.makeText(context, "Ошибка Firebase: ${task.exception?.message}", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                },
                onJoinRoom = { code ->
                    if (!isJoiningRoom && code != roomId) {
                        isJoiningRoom = true
                        val roomRef = database.child("rooms").child(code)
                        roomRef.runTransaction(object : Transaction.Handler {
                            override fun doTransaction(currentData: MutableData): Transaction.Result {
                                if (currentData.value == null) return Transaction.success(currentData)
                                val hId = currentData.child("hostId").getValue(String::class.java) ?: return Transaction.abort()
                                val gId = currentData.child("guestId").getValue(String::class.java) ?: ""
                                val st = currentData.child("status").getValue(String::class.java) ?: ""
                                if (st != "waiting" || gId.isNotEmpty() || hId == myUid) return Transaction.abort()
                                currentData.child("guestId").value = myUid
                                currentData.child("guestName").value = nickname
                                currentData.child("guestElo").value = currentElo
                                currentData.child("guestOnline").value = true
                                currentData.child("status").value = "playing"
                                return Transaction.success(currentData)
                            }
                            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                                isJoiningRoom = false
                                if (error != null) { Toast.makeText(context, "Ошибка сети", Toast.LENGTH_SHORT).show(); return }
                                if (!committed) { Toast.makeText(context, "Комната уже занята", Toast.LENGTH_SHORT).show(); return }
                                if (snapshot == null || snapshot.value == null) { Toast.makeText(context, "Комната не существует", Toast.LENGTH_SHORT).show(); return }
                                if (snapshot.child("guestId").getValue(String::class.java) == myUid) {
                                    roomState = null
                                    roomId = code; isHost = false; isRankedMode = false
                                    screen = Screen.ONLINE_GAME
                                } else Toast.makeText(context, "Комната уже занята", Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                })

            Screen.ONLINE_GAME -> OnlineGameScreen(roomId, isHost, roomState,
                onChoice = { choice ->
                    val myKey = if (isHost) "hostChoice" else "guestChoice"
                    val capturedRoomId = roomId
                    database.child("rooms").child(capturedRoomId).runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.abort()
                            val existing = currentData.child(myKey).getValue(String::class.java) ?: ""
                            if (existing.isNotEmpty()) return Transaction.abort()
                            currentData.child(myKey).value = choice.name
                            return Transaction.success(currentData)
                        }
                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {}
                    })
                },
                onLeave = {
                    val currentRoomId = roomId
                    val wasRanked = isRankedMode
                    screen = Screen.LOBBY; roomId = ""; roomState = null
                    if (wasRanked) {
                        currentElo = max(0, currentElo - 25)
                        prefs.edit().putInt("elo", currentElo).apply()
                        syncUserToFirebase(myUid, nickname, avatarId, currentElo, totalWins, totalLosses, totalXp)
                    }
                    if (currentRoomId.isNotEmpty()) {
                        database.child("rooms").child(currentRoomId).child("status").setValue("abandoned")
                    }
                })

            Screen.ONLINE_RESULT -> {
                val myFinalScore = if (isHost) roomState?.hostScore ?: 0 else roomState?.guestScore ?: 0
                val oppFinalScore = if (isHost) roomState?.guestScore ?: 0 else roomState?.hostScore ?: 0
                MatchResultScreen(myFinalScore, oppFinalScore, isRankedMode, oldEloForMatch, newEloForMatch, if (isRankedMode) 50 else 0,
                    onPlayAgain = { roomId = ""; roomState = null; if (isRankedMode) screen = Screen.MATCHMAKING else screen = Screen.ONLINE_LOBBY },
                    onLobby = { roomId = ""; roomState = null; screen = Screen.LOBBY })
            }

            Screen.PROFILE -> ProfileScreen(nickname, avatarId, currentElo, totalWins, totalLosses, bestStreak, currentLevel, xpInCurrentLevel,
                { showEditProfileDialog = true }, { screen = Screen.LOBBY }, { screen = Screen.RATING })

            Screen.RATING -> RatingScreen(myUid, database, { screen = Screen.LOBBY })
        }
    }

    if (showEditProfileDialog) {
        EditProfileDialog(nickname, avatarId, onSave = { newName, newAvatarId ->
            nickname = newName; avatarId = newAvatarId
            prefs.edit().putString("nickname", newName).putInt("avatar_id", newAvatarId).apply()
            showEditProfileDialog = false
            syncUserToFirebase(myUid, newName, newAvatarId, currentElo, totalWins, totalLosses, totalXp)
        }, onDismiss = { showEditProfileDialog = false })
    }
}