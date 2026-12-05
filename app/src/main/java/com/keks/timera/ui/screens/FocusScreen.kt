package com.keks.timera.ui.screens
import com.keks.timera.ui.theme.*
import com.keks.timera.util.formatClock


import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale


@Composable
fun FocusScreen(
    seconds: Int,
    running: Boolean,
    completed: Int,
    isBreak: Boolean,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onShortBreak: () -> Unit
) {
    val timerDuration = if (isBreak) 5f * 60f else 25f * 60f
    val progress by animateFloatAsState(targetValue = (seconds / timerDuration).coerceIn(0f, 1f), label = "focus-progress")
    Column(
        Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("FOCUS ON WHAT MATTERS", color = Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
        Spacer(Modifier.height(7.dp))
        Text(if (isBreak) "Take a breather" else "Focus mode", color = Ink, fontSize = 27.sp, fontWeight = FontWeight.Bold)
        Text(if (isBreak) "Step away for a moment. You've earned it." else "One thing at a time. You've got this.", color = Muted, fontSize = 13.sp)
        Spacer(Modifier.height(38.dp))
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(260.dp)) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = Indigo,
                trackColor = PaleIndigo,
                strokeWidth = 12.dp,
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (isBreak) "REST AND RESET" else if (running) "STAY IN FLOW" else "READY WHEN YOU ARE", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.height(9.dp))
                AnimatedContent(targetState = formatClock(seconds), label = "focus-clock") { time ->
                    Text(time, color = Ink, fontSize = 48.sp, fontWeight = FontWeight.Bold, letterSpacing = (-2).sp)
                }
                Text(if (isBreak) "SHORT BREAK" else "FOCUS SESSION", color = if (isBreak) Color(0xFF059669) else Indigo, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }
        }
        Spacer(Modifier.height(34.dp))
        Button(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(17.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Indigo)
        ) {
            Icon(if (running) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, null)
            Spacer(Modifier.width(8.dp))
            Text(if (running) "Pause timer" else if (isBreak) "Start break" else "Start focusing", fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Outlined.Stop, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Reset")
            }
            OutlinedButton(onClick = onShortBreak, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Outlined.Schedule, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("5 min break")
            }
        }
        Spacer(Modifier.height(24.dp))
        Surface(color = Color.White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(17.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(PaleMint), Alignment.Center) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = Color(0xFF059669))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Sessions completed", color = Muted, fontSize = 11.sp)
                    Text("$completed sessions", color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Text("Keep it up", color = Color(0xFF059669), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
