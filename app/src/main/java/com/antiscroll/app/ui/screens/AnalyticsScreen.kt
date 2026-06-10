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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.ui.theme.AntiScrollColors
import com.antiscroll.app.viewmodel.MainViewModel

@Composable
fun AnalyticsScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val days  = listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
    val data  = state.weeklyStats.take(6) + listOf(state.shortsBlockedToday)
    val maxV  = data.maxOrNull()?.coerceAtLeast(1) ?: 1
    val total = data.sum()
    var barsOn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { barsOn = true }

    Box(modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(AntiScrollColors.DeepCharcoal, AntiScrollColors.Charcoal)))) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            // Top bar
            Row(modifier = Modifier.fillMaxWidth().padding(22.dp, 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(38.dp).background(AntiScrollColors.SurfaceCard, CircleShape)
                    .clip(CircleShape).clickable { onBack() }, contentAlignment = Alignment.Center) {
                    Text("←", color = AntiScrollColors.White, fontSize = 16.sp)
                }
                Text("ANALYTICS", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp, color = AntiScrollColors.White))
                Spacer(Modifier.size(38.dp))
            }

            Column(modifier = Modifier.padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SCard("🚫", "$total", "Week Total", AntiScrollColors.RedOrange, Modifier.weight(1f))
                    SCard("⏱", "${total*7}m", "Time Saved", AntiScrollColors.GlowOrange, Modifier.weight(1f))
                }

                // Bar chart
                Box(modifier = Modifier.fillMaxWidth().background(AntiScrollColors.SurfaceCard, RoundedCornerShape(16.dp))
                    .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(16.dp)).padding(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("THIS WEEK", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp, color = AntiScrollColors.RedOrange))
                        Row(modifier = Modifier.fillMaxWidth().height(130.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                            data.forEachIndexed { i, count ->
                                val isToday = i == 6
                                val targetH = if (barsOn) (count.toFloat() / maxV) else 0f
                                val animH by animateFloatAsState(targetH, tween(700, i * 70, FastOutSlowInEasing), label = "bar$i")
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom) {
                                    if (count > 0) Text("$count", style = TextStyle(fontSize = 8.sp, fontWeight = FontWeight.Bold,
                                        color = if (isToday) AntiScrollColors.RedOrange else AntiScrollColors.GrayText))
                                    Spacer(Modifier.height(3.dp))
                                    Box(modifier = Modifier.fillMaxWidth()
                                        .height((animH * 90).dp.coerceAtLeast(3.dp))
                                        .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                        .background(if (isToday)
                                            Brush.verticalGradient(listOf(AntiScrollColors.GlowOrange, AntiScrollColors.RedOrange))
                                        else Brush.verticalGradient(listOf(AntiScrollColors.SurfaceElev, AntiScrollColors.Divider))))
                                    Spacer(Modifier.height(5.dp))
                                    Text(days[i], style = TextStyle(fontSize = 8.sp,
                                        color = if (isToday) AntiScrollColors.RedOrange else AntiScrollColors.DimText,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal))
                                }
                            }
                        }
                    }
                }

                // Insights
                Box(modifier = Modifier.fillMaxWidth().background(AntiScrollColors.SurfaceCard, RoundedCornerShape(16.dp))
                    .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(16.dp)).padding(18.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                        Text("INSIGHTS", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp, color = AntiScrollColors.RedOrange, ))
                        Spacer(Modifier.height(14.dp))
                        listOf(
                            Triple("📈", "Peak blocking time", "8–10 PM"),
                            Triple("📱", "Most blocked app", "YouTube Shorts"),
                            Triple("💡", "Avg. shorts / day", "${total/7}"),
                            Triple("🧠", "Dopamine saved", "${total*7} min"),
                            Triple("🔥", "Focus streak", "${state.focusStreak} days"),
                        ).forEach { (icon, label, value) ->
                            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp)
                                .border(0.dp, Color.Transparent),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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
private fun SCard(icon: String, value: String, label: String, color: Color, modifier: Modifier) {
    Box(modifier = modifier.background(AntiScrollColors.SurfaceCard, RoundedCornerShape(14.dp))
        .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(14.dp)).padding(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(icon, fontSize = 18.sp)
            Text(value, style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Black, color = color, letterSpacing = (-1).sp))
            Text(label, style = TextStyle(fontSize = 9.sp, color = AntiScrollColors.GrayText, letterSpacing = .3.sp))
        }
    }
}
