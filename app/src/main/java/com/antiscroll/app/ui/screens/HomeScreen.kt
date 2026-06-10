package com.antiscroll.app.ui.screens

import androidx.compose.ui.graphics.graphicsLayer
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.ui.theme.AntiScrollColors
import com.antiscroll.app.viewmodel.MainViewModel

@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onNavigateToMotivation: () -> Unit,
    onNavigateToAnalytics: () -> Unit,
    onNavigateToSettings: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scroll = rememberScrollState()

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        1f, 1.07f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "p"
    )

    Box(modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(AntiScrollColors.DeepCharcoal, Color(0xFF0D0500), AntiScrollColors.Charcoal))
    )) {
        if (state.isProtectionEnabled) {
            Box(modifier = Modifier.size(260.dp).offset(y = 60.dp).align(Alignment.TopCenter).alpha(0.2f)
                .background(Brush.radialGradient(listOf(AntiScrollColors.RedOrange, Color.Transparent))))
        }

        Column(modifier = Modifier.fillMaxSize().verticalScroll(scroll), horizontalAlignment = Alignment.CenterHorizontally) {
            // Top bar
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("ANTISCROLL", style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Black,
                        letterSpacing = 4.sp,
                        brush = Brush.linearGradient(listOf(AntiScrollColors.RedOrange, AntiScrollColors.GlowOrange))))
                    Text("Focus Protection", style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.DimText))
                }
                Box(modifier = Modifier.size(38.dp).background(AntiScrollColors.SurfaceCard, CircleShape)
                    .clip(CircleShape).clickable { onNavigateToSettings() },
                    contentAlignment = Alignment.Center) {
                    Text("⚙", fontSize = 15.sp, color = AntiScrollColors.GrayText)
                }
            }

            Spacer(Modifier.height(20.dp))

            // Toggle
            Box(modifier = Modifier.size(130.dp), contentAlignment = Alignment.Center) {
                if (state.isProtectionEnabled) {
                    Box(modifier = Modifier.size(160.dp).alpha(0.35f).background(
                        Brush.radialGradient(listOf(AntiScrollColors.RedOrange, Color.Transparent)), CircleShape))
                }
                Box(
                    modifier = Modifier.size(110.dp)
                        .then(if (state.isProtectionEnabled) Modifier.graphicsLayer { scaleX = pulse; scaleY = pulse } else Modifier)
                        .background(
                            if (state.isProtectionEnabled)
                                Brush.linearGradient(listOf(AntiScrollColors.RedOrange, AntiScrollColors.BurntOrange))
                            else Brush.linearGradient(listOf(AntiScrollColors.SurfaceCard, AntiScrollColors.SurfaceElev)),
                            CircleShape
                        )
                        .border(2.dp, if (state.isProtectionEnabled) AntiScrollColors.GlowOrange else AntiScrollColors.Divider, CircleShape)
                        .clip(CircleShape)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (!state.isAccessibilityEnabled) {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            } else {
                                viewModel.toggleProtection()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("⊗", fontSize = 28.sp, color = if (state.isProtectionEnabled) Color.White else AntiScrollColors.DimText)
                        Text(if (state.isProtectionEnabled) "ON" else "OFF",
                            style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp,
                                color = if (state.isProtectionEnabled) Color.White else AntiScrollColors.DimText))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            Text(
                if (!state.isAccessibilityEnabled) "Tap to Enable" else if (state.isProtectionEnabled) "Protected" else "Protection Off",
                style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold,
                    color = if (state.isProtectionEnabled) AntiScrollColors.White else AntiScrollColors.GrayText)
            )
            if (state.isProtectionEnabled) {
                Text("Blocking Shorts · Active", style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.RedOrange, letterSpacing = .5.sp))
            } else if (!state.isAccessibilityEnabled) {
                Text("Accessibility permission required", style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText))
            }

            Spacer(Modifier.height(28.dp))

            // Stats
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("🚫", "${state.shortsBlockedToday}", "Blocked Today", AntiScrollColors.RedOrange, Modifier.weight(1f))
                StatCard("⏱", "${state.minutesSaved}m", "Time Saved", AntiScrollColors.GlowOrange, Modifier.weight(1f))
                StatCard("🔥", "${state.focusStreak}d", "Streak", AntiScrollColors.BurntOrange, Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            // Quote card
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(18.dp))
                .border(1.dp, AntiScrollColors.RedOrange.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                .clip(RoundedCornerShape(18.dp)).clickable { onNavigateToMotivation() }
                .padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("TODAY'S REMINDER", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                            letterSpacing = 3.sp, color = AntiScrollColors.RedOrange))
                        Text("See All →", style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.RedOrange))
                    }
                    Text("\"${state.currentQuote}\"", style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Light,
                        fontStyle = FontStyle.Italic, lineHeight = 24.sp, color = AntiScrollColors.White))
                    Box(Modifier.height(1.dp).fillMaxWidth().background(
                        Brush.horizontalGradient(listOf(AntiScrollColors.RedOrange.copy(alpha = .35f), AntiScrollColors.Divider))))
                    Text("Next quote in ${state.minutesUntilNextQuote}m",
                        style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.DimText))
                }
            }

            Spacer(Modifier.height(12.dp))

            // Analytics shortcut
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
                .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(14.dp))
                .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp)).clickable { onNavigateToAnalytics() }.padding(16.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Weekly Analytics", style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = AntiScrollColors.White))
                        Text("View your focus report", style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText))
                    }
                    Text("📊 →", fontSize = 16.sp, color = AntiScrollColors.GrayText)
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun StatCard(icon: String, value: String, label: String, color: Color, modifier: Modifier) {
    Box(modifier = modifier.background(AntiScrollColors.SurfaceCard, RoundedCornerShape(14.dp))
        .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(14.dp)).padding(14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(icon, fontSize = 18.sp)
            Text(value, style = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Black, color = color, letterSpacing = (-1).sp))
            Text(label, style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Medium, letterSpacing = .3.sp, color = AntiScrollColors.GrayText))
        }
    }
}
