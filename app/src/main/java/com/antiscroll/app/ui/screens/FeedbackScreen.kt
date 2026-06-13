package com.antiscroll.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.ui.theme.AntiScrollColors

@Composable
fun FeedbackScreen(onBack: () -> Unit) {
    val context         = LocalContext.current
    var rating          by remember { mutableIntStateOf(0) }
    var suggestionText  by remember { mutableStateOf("") }
    var reportText      by remember { mutableStateOf("") }
    var submitted       by remember { mutableStateOf(false) }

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
                Text("FEEDBACK & SUPPORT", style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.sp, color = AntiScrollColors.White))
                Spacer(Modifier.size(38.dp))
            }

            Column(modifier = Modifier.padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {

                // ── Rate App ─────────────────────────────────────────────────
                FeedbackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SectionLabel("⭐  RATE THE APP")
                        Text("Enjoying AntiScroll? Leave us a rating.",
                            style = TextStyle(fontSize = 12.sp, color = AntiScrollColors.GrayText, lineHeight = 17.sp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            (1..5).forEach { star ->
                                Text(
                                    if (star <= rating) "⭐" else "☆",
                                    fontSize = 30.sp,
                                    modifier = Modifier.clickable { rating = star }
                                )
                            }
                        }
                        if (rating > 0) {
                            ActionButton(
                                label = "Submit Rating  →",
                                onClick = {
                                    try {
                                        context.startActivity(Intent(Intent.ACTION_VIEW,
                                            Uri.parse("market://details?id=${context.packageName}")))
                                    } catch (_: Exception) {
                                        context.startActivity(Intent(Intent.ACTION_VIEW,
                                            Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")))
                                    }
                                }
                            )
                        }
                    }
                }

                // ── Suggestion Box ────────────────────────────────────────────
                FeedbackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("💡  SUGGESTION BOX")
                        Text("Have an idea to make AntiScroll better?",
                            style = TextStyle(fontSize = 12.sp, color = AntiScrollColors.GrayText))
                        MultilineInput(
                            value = suggestionText,
                            onValueChange = { suggestionText = it },
                            placeholder = "Type your suggestion here…"
                        )
                        if (suggestionText.isNotBlank()) {
                            ActionButton(label = "Send Suggestion  →", onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf("avyaktra@gmail.com"))
                                    putExtra(Intent.EXTRA_SUBJECT, "AntiScroll Suggestion")
                                    putExtra(Intent.EXTRA_TEXT, suggestionText)
                                }
                                try { context.startActivity(intent) } catch (_: Exception) {}
                            })
                        }
                    }
                }

                // ── Report Issue ──────────────────────────────────────────────
                FeedbackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionLabel("🐛  REPORT ISSUE")
                        Text("Blocking not working? Something broken?",
                            style = TextStyle(fontSize = 12.sp, color = AntiScrollColors.GrayText))
                        MultilineInput(
                            value = reportText,
                            onValueChange = { reportText = it },
                            placeholder = "Describe the issue in detail…"
                        )
                        if (reportText.isNotBlank()) {
                            ActionButton(label = "Send Report  →", onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:")
                                    putExtra(Intent.EXTRA_EMAIL, arrayOf("avyaktra@gmail.com"))
                                    putExtra(Intent.EXTRA_SUBJECT, "AntiScroll Bug Report")
                                    putExtra(Intent.EXTRA_TEXT, reportText)
                                }
                                try { context.startActivity(intent) } catch (_: Exception) {}
                            })
                        }
                    }
                }

                // ── Contact Us ────────────────────────────────────────────────
                FeedbackCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionLabel("📬  CONTACT US")
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    val intent = Intent(Intent.ACTION_SENDTO).apply {
                                        data = Uri.parse("mailto:avyaktra@gmail.com")
                                    }
                                    try { context.startActivity(intent) } catch (_: Exception) {}
                                }
                                .padding(4.dp)
                        ) {
                            Text("✉️", fontSize = 18.sp)
                            Text("avyaktra@gmail.com", style = TextStyle(fontSize = 13.sp,
                                color = AntiScrollColors.GlowOrange, fontWeight = FontWeight.Medium))
                        }
                        Text("We usually respond within 24–48 hours.",
                            style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText))
                    }
                }

                // ── Footer ────────────────────────────────────────────────────
                Text("Made with ❤️ to help you focus.\nAntiScroll — Reclaim your attention.",
                    style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText, lineHeight = 17.sp),
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 4.dp))

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun FeedbackCard(content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxWidth()
        .background(AntiScrollColors.SurfaceCard, RoundedCornerShape(16.dp))
        .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(16.dp))
        .padding(18.dp)) {
        Column(content = content)
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = TextStyle(fontSize = 9.sp, fontWeight = FontWeight.Bold,
        letterSpacing = 3.sp, color = AntiScrollColors.RedOrange))
}

@Composable
private fun MultilineInput(value: String, onValueChange: (String) -> Unit, placeholder: String) {
    Box(modifier = Modifier.fillMaxWidth()
        .background(AntiScrollColors.SurfaceElev, RoundedCornerShape(10.dp))
        .border(1.dp, AntiScrollColors.Divider, RoundedCornerShape(10.dp))
        .padding(12.dp)
        .heightIn(min = 90.dp)) {
        if (value.isEmpty()) {
            Text(placeholder, style = TextStyle(fontSize = 13.sp, color = AntiScrollColors.DimText))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = TextStyle(fontSize = 13.sp, color = AntiScrollColors.White, lineHeight = 20.sp),
            cursorBrush = SolidColor(AntiScrollColors.RedOrange),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ActionButton(label: String, onClick: () -> Unit) {
    Box(modifier = Modifier
        .background(
            Brush.horizontalGradient(listOf(AntiScrollColors.RedOrange, AntiScrollColors.GlowOrange)),
            RoundedCornerShape(10.dp))
        .clip(RoundedCornerShape(10.dp))
        .clickable { onClick() }
        .padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text(label, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold,
            color = Color.White, letterSpacing = .5.sp))
    }
}
