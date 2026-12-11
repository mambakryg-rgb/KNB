package com.example.knb

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ============ ЦВЕТА И ТЕМА ============
object AppColors {
    val BgDark = Color(0xFF0B1120)
    val Surface = Color(0xFF1E293B)
    val SurfaceLight = Color(0xFF334155)
    val AccentPrimary = Color(0xFF6366F1)
    val AccentSecondary = Color(0xFF8B5CF6)
    val WinGreen = Color(0xFF10B981)
    val LoseRed = Color(0xFFEF4444)
    val DrawYellow = Color(0xFFF59E0B)
    val TextMain = Color(0xFFF8FAFC)
    val TextGrey = Color(0xFF94A3B8)
}

val PrimaryGradient = Brush.linearGradient(listOf(AppColors.AccentPrimary, AppColors.AccentSecondary))
val AvatarGradients = listOf(
    Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))),
    Brush.linearGradient(listOf(Color(0xFF10B981), Color(0xFF059669))),
    Brush.linearGradient(listOf(Color(0xFF3B82F6), Color(0xFF2563EB))),
    Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFD97706))),
    Brush.linearGradient(listOf(Color(0xFFEC4899), Color(0xFFBE185D)))
)

// ============ ПЕРЕИСПОЛЬЗУЕМЫЕ КОМПОНЕНТЫ ============
fun Modifier.modernCard(radius: Int = 24): Modifier = this
    .clip(RoundedCornerShape(radius.dp))
    .background(AppColors.Surface)
    .border(1.dp, AppColors.SurfaceLight, RoundedCornerShape(radius.dp))

@Composable
fun UserAvatar(name: String, avatarId: Int, size: Int = 88) {
    val firstLetter = if (name.isNotEmpty()) name.take(1).uppercase() else "?"
    Box(modifier = Modifier.size(size.dp).background(AvatarGradients.getOrElse(avatarId) { AvatarGradients[0] }, CircleShape), contentAlignment = Alignment.Center) {
        Text(firstLetter, fontSize = (size / 2.5f).sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
fun TopBar(title: String = "", leftContent: @Composable () -> Unit = {}, rightContent: @Composable () -> Unit = {}) {
    Row(modifier = Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { leftContent() }
        Box(contentAlignment = Alignment.Center) { if (title.isNotEmpty()) Text(title, color = AppColors.TextMain, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) { rightContent() }
    }
}

@Composable
fun FloatingLobbyHeader(nickname: String, avatarId: Int, currentElo: Int, onProfile: () -> Unit, onRating: () -> Unit) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(1f, 1.05f, infiniteRepeatable(tween(1000), RepeatMode.Reverse), label = "pulseScale")
    Box(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(modifier = Modifier.fillMaxWidth().modernCard(24).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { onProfile() }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                UserAvatar(nickname, avatarId, size = 38)
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(nickname, color = AppColors.TextMain, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("ELO: $currentElo", color = AppColors.AccentPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                }
            }
            Box(modifier = Modifier.graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                .background(AppColors.AccentPrimary.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                .border(1.dp, AppColors.AccentPrimary.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                .clickable { onRating() }.padding(horizontal = 14.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) { Text("ТОП", color = AppColors.AccentPrimary, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp) }
        }
    }
}

@Composable
fun GameModeCard(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "scale")
    Box(modifier = Modifier.fillMaxWidth().height(88.dp).graphicsLayer(scaleX = scale, scaleY = scale).modernCard(20)
        .clickable(interactionSource = interactionSource, indication = null) { onClick() }) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(6.dp).fillMaxHeight(0.6f).background(color, RoundedCornerShape(3.dp)))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMain)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, fontSize = 13.sp, color = AppColors.TextGrey)
            }
            Spacer(modifier = Modifier.weight(1f))
            Text(">", fontSize = 22.sp, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ChoiceCard(text: String, onClick: () -> Unit) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (isPressed) 1.05f else 1f, label = "scale")
    Button(onClick = { isPressed = true; onClick() },
        modifier = Modifier.width(100.dp).height(140.dp).graphicsLayer(scaleX = scale, scaleY = scale),
        shape = RoundedCornerShape(20.dp), colors = ButtonDefaults.buttonColors(containerColor = AppColors.Surface),
        border = BorderStroke(1.dp, AppColors.SurfaceLight), contentPadding = PaddingValues(0.dp)
    ) { Text(text, color = AppColors.TextMain, fontWeight = FontWeight.Bold, fontSize = 14.sp, textAlign = TextAlign.Center) }
}

@Composable
fun DifficultyCard(title: String, subtitle: String, color: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (isPressed) 0.96f else 1f, label = "scale")
    Box(modifier = Modifier.fillMaxWidth().height(90.dp).graphicsLayer(scaleX = scale, scaleY = scale)
        .modernCard(20).clickable(interactionSource = interactionSource, indication = null) { onClick() }) {
        Row(modifier = Modifier.fillMaxSize().padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(6.dp).fillMaxHeight().background(color, RoundedCornerShape(3.dp)))
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = AppColors.TextMain)
                Text(subtitle, fontSize = 13.sp, color = AppColors.TextGrey)
            }
        }
    }
}

@Composable
fun StatCard(title: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.height(90.dp).modernCard(18).padding(16.dp), verticalArrangement = Arrangement.Center) {
        Text(title, fontSize = 12.sp, color = AppColors.TextGrey, fontWeight = FontWeight.Bold)
        Text(value, fontSize = 28.sp, fontWeight = FontWeight.Black, color = color)
    }
}