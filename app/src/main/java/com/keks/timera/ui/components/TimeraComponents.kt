package com.keks.timera.ui.components
import com.keks.timera.data.model.TimeraTask
import com.keks.timera.ui.theme.*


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
fun TaskRow(task: TimeraTask, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) PaleIndigo else Color.White,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(if (selected) Indigo else Sky))
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(task.title, color = Ink, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(task.category, color = Muted, fontSize = 10.sp)
            }
            if (selected) Text("SELECTED", color = Indigo, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .5.sp)
            else Icon(Icons.Outlined.ChevronRight, null, tint = Muted, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
fun SectionHeading(title: String, action: String, onPlanner: (() -> Unit)? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = Ink, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
        Text(action, color = Indigo, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, modifier = if (onPlanner != null) Modifier.clickable(onClick = onPlanner) else Modifier)
    }
}

@Composable
fun MetricCard(title: String, value: String, background: Color, foreground: Color, modifier: Modifier = Modifier) {
    Surface(color = Color.White, shape = RoundedCornerShape(20.dp), modifier = modifier) {
        Column(Modifier.padding(16.dp)) {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(10.dp)).background(background), Alignment.Center) {
                Icon(Icons.Outlined.Analytics, null, tint = foreground, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.height(13.dp))
            Text(value, color = Ink, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text(title, color = Muted, fontSize = 10.sp)
        }
    }
}
