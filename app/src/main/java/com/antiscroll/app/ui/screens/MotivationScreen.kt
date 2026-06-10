package com.antiscroll.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.data.QuoteRepository
import com.antiscroll.app.ui.theme.AntiScrollColors
import com.antiscroll.app.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun MotivationScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val quotes = QuoteRepository.ALL_QUOTES
    var idx by remember { mutableIntStateOf(0) }
    var visible by remember { mutableStateOf(true) }
    var progress by remember { mutableFloatStateOf(0f) }

    val glow by rememberInfiniteTransition(label = "g").animateFloat(
        initialValue = 0.3f,
        targetValue = 0.8f,
        animationSpec = infiniteRepeatable(tween(2000), RepeatMode.Reverse),
        label = "glow"
    )

    LaunchedEffect(Unit) {
        while (true) {
            val totalSteps = 200
            repeat(totalSteps) { step ->
                delay(540_000L / totalSteps)
                progress = (step + 1f) / totalSteps
            }
            visible = false
            delay(400)
            idx = (idx + 1) % quotes.size
            progress = 0f
            visible = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black, Color(0xFF0D0500), Color(0xFF150800), Color.Black)
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(360.dp)
                .offset(x = (-50).dp, y = 100.dp)
                .alpha(glow * 0.12f)
                .background(
                    Brush.radialGradient(listOf(AntiScrollColors.RedOrange, Color.Transparent))
                )
        )

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White.copy(alpha = .08f), CircleShape)
                        .clip(CircleShape)
                        .clickable { onBack() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("←", color = AntiScrollColors.White, fontSize = 16.sp)
                }
                Text(
                    "FOCUS FUEL",
                    style = TextStyle(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = AntiScrollColors.DimText
                    )
                )
                Text(
                    "${idx + 1}/${quotes.size}",
                    style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText)
                )
            }

            // Quote area — using alpha/offset instead of AnimatedVisibility
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 32.dp)
                        .alpha(if (visible) 1f else 0f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    Text(
                        "❝",
                        style = TextStyle(
                            fontSize = 60.sp,
                            brush = Brush.linearGradient(
                                listOf(
                                    AntiScrollColors.RedOrange.copy(alpha = 0.6f),
                                    AntiScrollColors.BurntOrange.copy(alpha = 0.3f)
                                )
                            )
                        )
                    )
                    Text(
                        quotes[idx].text,
                        style = TextStyle(
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Light,
                            fontStyle = FontStyle.Italic,
                            lineHeight = 36.sp,
                            textAlign = TextAlign.Center,
                            color = AntiScrollColors.White,
                            letterSpacing = .3.sp
                        )
                    )
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(2.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color.Transparent, AntiScrollColors.RedOrange, Color.Transparent)
                                )
                            )
                    )
                    Text(
                        quotes[idx].category.uppercase(),
                        style = TextStyle(
                            fontSize = 9.sp,
                            letterSpacing = 3.sp,
                            color = AntiScrollColors.RedOrange.copy(alpha = 0.7f),
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            // Bottom progress
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(AntiScrollColors.Divider, RoundedCornerShape(1.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(AntiScrollColors.RedOrange, AntiScrollColors.GlowOrange)
                                ),
                                RoundedCornerShape(1.dp)
                            )
                    )
                }
                Text(
                    "Auto-advances every 9 minutes",
                    style = TextStyle(
                        fontSize = 10.sp,
                        color = AntiScrollColors.DimText,
                        textAlign = TextAlign.Center
                    )
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(minOf(quotes.size, 8)) { i ->
                        Box(
                            modifier = Modifier
                                .size(if (i == idx % 8) 8.dp else 4.dp)
                                .background(
                                    if (i == idx % 8) AntiScrollColors.RedOrange else AntiScrollColors.DimText,
                                    CircleShape
                                )
                        )
                    }
                }
            }
        }
    }
}