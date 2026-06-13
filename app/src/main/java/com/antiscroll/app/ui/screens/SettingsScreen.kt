package com.antiscroll.app.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.ui.theme.AntiScrollColors
import com.antiscroll.app.viewmodel.MainViewModel

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onNavigateToFeedback: () -> Unit
) {
    val state   by viewModel.state.collectAsState()
    val context = LocalContext.current

    Box(modifier = Modifier.fillMaxSize().background(
        Brush.verticalGradient(listOf(AntiScrollColors.DeepCharcoal, AntiScrollColors.Charcoal))
    )) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {

            // ── Top bar ──────────────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth().padding(22.dp, 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(38.dp)
                    .background(AntiScrollColors.SurfaceCard, CircleShape)
                    .clip(CircleShape).clickable { onBack() },
                    contentAlignment = Alignment.Center) {
                    Text("←", color = AntiScrollColors.White, fontSize = 16.sp)
                }
                Text("SETTINGS", style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = 3.sp, color = AntiScrollColors.White))
                Spacer(Modifier.size(38.dp))
            }

            Column(modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {

                // ── Accessibility warning ─────────────────────────────────────
                if (!state.isAccessibilityEnabled) {
                    Box(modifier = Modifier.fillMaxWidth()
                        .background(AntiScrollColors.RedOrange.copy(.12f), RoundedCornerShape(12.dp))
                        .border(1.dp, AntiScrollColors.RedOrange.copy(.4f), RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        .padding(14.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("⚠️", fontSize = 18.sp)
                            Column {
                                Text("Accessibility Not Enabled", style = TextStyle(fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold, color = AntiScrollColors.RedOrange))
                                Text("Tap to open Accessibility Settings → enable AntiScroll",
                                    style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.BurntOrange, lineHeight = 15.sp))
                            }
                        }
                    }
                }

                // ── Blocking ─────────────────────────────────────────────────
                SettingsGroup("BLOCKING") {
                    ToggleRow("🚫", "YouTube Shorts", "Auto-detect and close Shorts",
                        state.blockYouTubeShorts) { viewModel.setBlockYouTubeShorts(it) }
                    Divider(color = AntiScrollColors.Divider)
                    ToggleRow("📸", "Instagram Reels", "Block Reels, Explore, and Reel Player",
                        state.blockInstagramReels) { viewModel.setBlockInstagramReels(it) }
                    Divider(color = AntiScrollColors.Divider)
                    ToggleRow("👻", "Snapchat Spotlight", "Block Spotlight, Discover & Stories",
                        state.blockSnapchat) { viewModel.setBlockSnapchat(it) }
                }

                // ── Motivation ───────────────────────────────────────────────
                SettingsGroup("MOTIVATION") {
                    ToggleRow("💬", "Quote Notifications", "Every 9 minutes",
                        state.quotesEnabled) { viewModel.setQuotesEnabled(it) }
                    Divider(color = AntiScrollColors.Divider)
                    ToggleRow("📳", "Haptic Feedback", "Vibrate when content blocked",
                        state.hapticEnabled) { viewModel.setHapticEnabled(it) }
                }

                // ── Bypass ───────────────────────────────────────────────────
                SettingsGroup("BYPASS") {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🛡 Emergency 5-Min Bypass", style = TextStyle(fontSize = 13.sp,
                                fontWeight = FontWeight.Medium, color = AntiScrollColors.White))
                            Text("Temporarily disable for 5 minutes (breaks streak)",
                                style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText))
                        }
                        Box(modifier = Modifier
                            .background(AntiScrollColors.BurntOrange.copy(.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, AntiScrollColors.BurntOrange.copy(.4f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.activateEmergencyBypass() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text(if (state.emergencyBypassActive) "ACTIVE" else "ACTIVATE",
                                style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp, color = AntiScrollColors.BurntOrange))
                        }
                    }
                }

                // ── Support ──────────────────────────────────────────────────
                SettingsGroup("SUPPORT") {
                    Row(modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(bottomStart = 14.dp, bottomEnd = 14.dp))
                        .clickable { onNavigateToFeedback() }
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("💌", fontSize = 16.sp)
                            Column {
                                Text("Feedback & Support", style = TextStyle(fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium, color = AntiScrollColors.White))
                                Text("Rate, suggest, or report an issue",
                                    style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.DimText))
                            }
                        }
                        Text("→", fontSize = 16.sp, color = AntiScrollColors.GrayText)
                    }
                }

                // ── Privacy ──────────────────────────────────────────────────
                SettingsGroup("PRIVACY") {
                    InfoRow("🔒", "No Data Collection", "All data stays on your device")
                    Divider(color = AntiScrollColors.Divider)
                    InfoRow("📴", "Offline First", "Works without internet connection")
                    Divider(color = AntiScrollColors.Divider)
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("🗑 Reset All Statistics", style = TextStyle(fontSize = 13.sp,
                                fontWeight = FontWeight.Medium, color = AntiScrollColors.White))
                            Text("Clear all analytics data", style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText))
                        }
                        Box(modifier = Modifier
                            .background(Color(0xFFCC3300).copy(.15f), RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFFCC3300).copy(.4f), RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.resetStatistics() }
                            .padding(horizontal = 12.dp, vertical = 6.dp)) {
                            Text("RESET", style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp, color = Color(0xFFCC3300)))
                        }
                    }
                }

                Text("Reclaim your attention.\nReclaim your life.",
                    style = TextStyle(fontSize = 12.sp, color = AntiScrollColors.DimText, lineHeight = 18.sp),
                    modifier = Modifier.padding(4.dp))
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column {
        Text(title, style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
            letterSpacing = 3.sp, color = AntiScrollColors.RedOrange),
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp))
        Box(modifier = Modifier.fillMaxWidth()
            .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(14.dp))
            .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))) {
            Column(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun ToggleRow(icon: String, title: String, sub: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 16.sp)
            Column {
                Text(title, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AntiScrollColors.White))
                Text(sub, style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.DimText))
            }
        }
        Switch(checked = on, onCheckedChange = onToggle, colors = SwitchDefaults.colors(
            checkedThumbColor = Color.White, checkedTrackColor = AntiScrollColors.RedOrange,
            uncheckedThumbColor = AntiScrollColors.DimText, uncheckedTrackColor = AntiScrollColors.SurfaceElev,
            uncheckedBorderColor = AntiScrollColors.Divider))
    }
}

@Composable
private fun InfoRow(icon: String, title: String, sub: String) {
    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(icon, fontSize = 16.sp)
        Column {
            Text(title, style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = AntiScrollColors.White))
            Text(sub, style = TextStyle(fontSize = 10.sp, color = AntiScrollColors.DimText))
        }
    }
}
