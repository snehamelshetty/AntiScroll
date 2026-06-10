package com.antiscroll.app.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.ui.theme.AntiScrollColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var logoAlpha by remember { mutableFloatStateOf(0f) }
    var logoScale by remember { mutableFloatStateOf(0.7f) }
    var quoteAlpha by remember { mutableFloatStateOf(0f) }

    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.4f, targetValue = 0.9f,
        animationSpec = infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "p"
    )

    LaunchedEffect(Unit) {
        animate(0f, 1f, animationSpec = tween(700)) { v, _ -> logoAlpha = v }
        animate(0.7f, 1f, animationSpec = tween(700, easing = FastOutSlowInEasing)) { v, _ -> logoScale = v }
        delay(400)
        animate(0f, 1f, animationSpec = tween(600)) { v, _ -> quoteAlpha = v }
        delay(1600)
        onFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(AntiScrollColors.DeepCharcoal, Color(0xFF0D0500), AntiScrollColors.DeepCharcoal))
        ),
        contentAlignment = Alignment.Center
    ) {
        // Glow
        Box(modifier = Modifier.size(280.dp).alpha(pulse * 0.4f).background(
            Brush.radialGradient(listOf(AntiScrollColors.RedOrange.copy(alpha = 0.35f), Color.Transparent))
        ))

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(28.dp)) {
            // Logo
            Box(modifier = Modifier.scale(logoScale).alpha(logoAlpha), contentAlignment = Alignment.Center) {
                Box(modifier = Modifier.size(90.dp).alpha(pulse * 0.5f).background(
                    Brush.radialGradient(listOf(AntiScrollColors.RedOrange.copy(alpha = 0.5f), Color.Transparent))
                ))
                Box(
                    modifier = Modifier.size(70.dp).background(
                        Brush.linearGradient(listOf(AntiScrollColors.RedOrange, AntiScrollColors.BurntOrange)),
                        CircleShape
                    ),
                    contentAlignment = Alignment.Center
                ) { Text("⊗", fontSize = 30.sp, color = Color.White, fontWeight = FontWeight.Black) }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ANTI", modifier = Modifier.alpha(logoAlpha), style = TextStyle(
                    fontSize = 44.sp, fontWeight = FontWeight.Black, letterSpacing = 12.sp,
                    brush = Brush.linearGradient(listOf(AntiScrollColors.RedOrange, AntiScrollColors.GlowOrange))
                ))
                Text("SCROLL", modifier = Modifier.alpha(logoAlpha), style = TextStyle(
                    fontSize = 44.sp, fontWeight = FontWeight.Thin, letterSpacing = 8.sp, color = AntiScrollColors.White
                ))
            }

            Text(
                text = "\"Your attention is your life.\"",
                modifier = Modifier.alpha(quoteAlpha).padding(horizontal = 40.dp),
                style = TextStyle(
                    fontSize = 15.sp, fontWeight = FontWeight.Light, fontStyle = FontStyle.Italic,
                    textAlign = TextAlign.Center, color = AntiScrollColors.GrayText
                )
            )

            Text("RECLAIM YOUR FOCUS", modifier = Modifier.alpha(quoteAlpha * 0.6f),
                style = TextStyle(fontSize = 9.sp, letterSpacing = 4.sp, color = AntiScrollColors.DimText))
        }
    }
}
