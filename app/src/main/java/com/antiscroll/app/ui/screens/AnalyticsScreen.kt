package com.antiscroll.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.data.StreakInfo
import com.antiscroll.app.ui.theme.AntiScrollColors
import com.antiscroll.app.viewmodel.MainViewModel

@Composable
fun AnalyticsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val state  by viewModel.state.collectAsState()
    val days   = state.weeklyDates.ifEmpty { List(7) { "" } }
    val data   = state.weeklyStats.let { if (it.size == 7) it else List(7) { 0 } }
    val maxV   = data.maxOrNull()?.coerceAtLeast(1) ?: 1
    val total  = data.sum()
    var barsOn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { barsOn = true }

    // today's slot (0=Mon..6=Sun)
    val todaySlot = run {
        val cal = java.util.Calendar.getInstance()
        when (cal.get(java.util.Calendar.DAY_OF_WEEK)) {
            java.util.Calendar.MONDAY    -> 0
            java.util.Calendar.TUESDAY   -> 1
            java.util.Calendar.WEDNESDAY -> 2
            java.util.Calendar.THURSDAY  -> 3
            java.util.Calendar.FRIDAY    -> 4
            java.util.Calendar.SATURDAY  -> 5
            else                         -> 6
        }
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(AntiScrollColors.DeepCharcoal, AntiScrollColors.Charcoal))
        )
    ) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ── Top bar ──────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth().padding(22.dp, 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(38.dp)
                        .background(AntiScrollColors.SurfaceCard, CircleShape)
                        .clip(CircleShape).clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) { Text("←", color = AntiScrollColors.White, fontSize = 16.sp) }
                Text("ANALYTICS", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp, color = AntiScrollColors.White))
                Spacer(Modifier.size(38.dp))
            }

            Column(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                // ── Summary cards ─────────────────────────────────────────────
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SCard("🚫", "$total", "Week Total", AntiScrollColors.RedOrange, Modifier.weight(1f))
                    SCard("⏱", "${total * 7}m", "Time Saved", AntiScrollColors.GlowOrange, Modifier.weight(1f))
                }

                // ── Bar chart ────────────────────────────────────────────────
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(16.dp))
                        .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("THIS WEEK", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp, color = AntiScrollColors.RedOrange))
                        Row(
                            modifier = Modifier.fillMaxWidth().height(140.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            data.forEachIndexed { i, count ->
                                val isToday  = i == todaySlot
                                val targetH  = if (barsOn) count.toFloat() / maxV else 0f
                                val animH by animateFloatAsState(targetH, tween(700, i * 70, FastOutSlowInEasing), label = "bar$i")
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom
                                ) {
                                    if (count > 0) Text("$count", style = TextStyle(fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isToday) AntiScrollColors.RedOrange else AntiScrollColors.GrayText))
                                    Spacer(Modifier.height(3.dp))
                                    Box(
                                        modifier = Modifier.fillMaxWidth()
                                            .height((animH * 90).dp.coerceAtLeast(3.dp))
                                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                            .background(
                                                if (isToday)
                                                    Brush.verticalGradient(listOf(AntiScrollColors.GlowOrange, AntiScrollColors.RedOrange))
                                                else Brush.verticalGradient(listOf(AntiScrollColors.SurfaceElev, AntiScrollColors.Divider))
                                            )
                                    )
                                    Spacer(Modifier.height(5.dp))
                                    // Show "Mon\n12" style label
                                    val parts = days.getOrNull(i)?.split("\n") ?: listOf("", "")
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(parts.getOrElse(0) { "" }, style = TextStyle(fontSize = 7.sp,
                                            color = if (isToday) AntiScrollColors.RedOrange else AntiScrollColors.DimText,
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal))
                                        Text(parts.getOrElse(1) { "" }, style = TextStyle(fontSize = 7.sp,
                                            color = if (isToday) AntiScrollColors.GlowOrange else AntiScrollColors.DimText))
                                    }
                                }
                            }
                        }
                    }
                }

                // ── Focus Streak ─────────────────────────────────────────────
                StreakCard(state.streakInfo)

                // ── Insights ─────────────────────────────────────────────────
                Box(
                    modifier = Modifier.fillMaxWidth()
                        .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(16.dp))
                        .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(16.dp))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text("INSIGHTS", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp, color = AntiScrollColors.RedOrange))
                        Spacer(Modifier.height(14.dp))
                        listOf(
                            Triple("📱", "Most blocked", if (data.sum() == 0) "—" else "YouTube Shorts"),
                            Triple("💡", "Avg / day", "${if (total > 0) total / 7 else 0} blocks"),
                            Triple("🧠", "Dopamine saved", "${total * 7} min"),
                            Triple("🔥", "Focus streak", "${state.focusStreak} days"),
                            Triple("🏆", "Current level", "Level ${state.streakInfo.level}"),
                        ).forEach { (icon, label, value) ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(icon, fontSize = 14.sp)
                                    Text(label, style = TextStyle(fontSize = 13.sp, color = AntiScrollColors.GrayText))
                                }
                                Text(value, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AntiScrollColors.White))
                            }
                            Box(Modifier.fillMaxWidth().height(1.dp).background(AntiScrollColors.Divider))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun StreakCard(streak: StreakInfo) {
    val animProg by animateFloatAsState(streak.progressFraction, tween(900, easing = FastOutSlowInEasing), label = "streak_prog")

    Box(
        modifier = Modifier.fillMaxWidth()
            .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(16.dp))
            .border(1.dp, AntiScrollColors.GlowOrange.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("🔥 FOCUS STREAK", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 3.sp, color = AntiScrollColors.GlowOrange))
                Box(
                    modifier = Modifier
                        .background(AntiScrollColors.GlowOrange.copy(alpha = 0.15f), RoundedCornerShape(8.dp))
                        .border(1.dp, AntiScrollColors.GlowOrange.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("LEVEL ${streak.level}", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp, color = AntiScrollColors.GlowOrange))
                }
            }

            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${streak.currentStreak}", style = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Black,
                    color = AntiScrollColors.White, letterSpacing = (-2).sp))
                Text("DAYS", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    color = AntiScrollColors.DimText, letterSpacing = 2.sp),
                    modifier = Modifier.padding(bottom = 10.dp))
            }

            // Progress bar toward next level
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Level ${streak.level}", style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.DimText))
                    Text("Level ${streak.level + 1}", style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.GlowOrange))
                }
                Box(
                    modifier = Modifier.fillMaxWidth().height(6.dp)
                        .background(AntiScrollColors.SurfaceElev, RoundedCornerShape(3.dp))
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(animProg).fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(listOf(AntiScrollColors.RedOrange, AntiScrollColors.GlowOrange)),
                                RoundedCornerShape(3.dp)
                            )
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(streak.message, style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.GrayText, lineHeight = 15.sp),
                        modifier = Modifier.weight(1f))
                    Text("${streak.daysToNextLevel}d left", style = TextStyle(fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold, color = AntiScrollColors.GlowOrange))
                }
            }

            // Milestone chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(21 to "L1", 42 to "L2", 63 to "L3", 84 to "L4").forEach { (days, label) ->
                    val achieved = streak.currentStreak >= days
                    Box(
                        modifier = Modifier
                            .background(
                                if (achieved) AntiScrollColors.GlowOrange.copy(.2f) else AntiScrollColors.SurfaceElev,
                                RoundedCornerShape(6.dp)
                            )
                            .border(1.dp,
                                if (achieved) AntiScrollColors.GlowOrange.copy(.6f) else AntiScrollColors.Divider,
                                RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("$label · ${days}d", style = TextStyle(fontSize = 8.sp,
                            color = if (achieved) AntiScrollColors.GlowOrange else AntiScrollColors.DimText,
                            fontWeight = if (achieved) FontWeight.Bold else FontWeight.Normal))
                    }
                }
            }
        }
    }
}

@Composable
private fun SCard(icon: String, value: String, label: String, color: Color, modifier: Modifier) {
    Box(
        modifier = modifier.background(AntiScrollColors.SurfaceCard, RoundedCornerShape(14.dp))
            .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(14.dp)).padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(icon, fontSize = 18.sp)
            Text(value, style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Black, color = color, letterSpacing = (-1).sp))
            Text(label, style = TextStyle(fontSize = 9.sp, color = AntiScrollColors.GrayText, letterSpacing = .3.sp))
        }
    }
}
