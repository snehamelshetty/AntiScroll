package com.antiscroll.app.ui.screens

import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antiscroll.app.data.QuoteRepository
import com.antiscroll.app.ui.theme.AntiScrollColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MotivationScreen(onBack: () -> Unit) {
    val quotes      = QuoteRepository.ALL_QUOTES
    val context     = LocalContext.current
    val scope       = rememberCoroutineScope()

    var idx         by remember { mutableIntStateOf(0) }
    var visible     by remember { mutableStateOf(true) }
    var progress    by remember { mutableFloatStateOf(0f) }
    var favorites   by remember { mutableStateOf(setOf<Int>()) }
    var autoScroll  by remember { mutableStateOf(true) }
    var dragDeltaX  by remember { mutableFloatStateOf(0f) }

    val glow by rememberInfiniteTransition(label = "g").animateFloat(
        0.3f, 0.8f, infiniteRepeatable(tween(2000), RepeatMode.Reverse), label = "glow"
    )

    // Navigate between quotes with fade animation
    fun goTo(newIdx: Int) {
        scope.launch {
            visible = false
            delay(250)
            idx = ((newIdx % quotes.size) + quotes.size) % quotes.size
            progress = 0f
            visible = true
        }
    }

    // Auto-advance every 9 minutes
    LaunchedEffect(autoScroll, idx) {
        if (!autoScroll) return@LaunchedEffect
        val steps = 200
        repeat(steps) { step ->
            delay(540_000L / steps)
            progress = (step + 1f) / steps
        }
        goTo(idx + 1)
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)
        .pointerInput(Unit) {
            detectHorizontalDragGestures(
                onDragStart = { dragDeltaX = 0f },
                onHorizontalDrag = { _, delta -> dragDeltaX += delta },
                onDragEnd = {
                    if (dragDeltaX < -60) goTo(idx + 1)
                    else if (dragDeltaX > 60) goTo(idx - 1)
                    dragDeltaX = 0f
                }
            )
        }
    ) {
        // Background gradient
        Box(modifier = Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color.Black, Color(0xFF0D0500), Color(0xFF150800), Color.Black))
        ))
        Box(modifier = Modifier.size(360.dp).offset(x = (-50).dp, y = 100.dp)
            .alpha(glow * 0.12f)
            .background(Brush.radialGradient(listOf(AntiScrollColors.RedOrange, Color.Transparent))))

        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ───────────────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.size(38.dp)
                    .background(Color.White.copy(alpha = .08f), CircleShape)
                    .clip(CircleShape).clickable { onBack() },
                    contentAlignment = Alignment.Center) {
                    Text("←", color = AntiScrollColors.White, fontSize = 16.sp)
                }
                Text("FOCUS FUEL", style = TextStyle(fontSize = 10.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 4.sp, color = AntiScrollColors.DimText))
                Text("${idx + 1}/${quotes.size}", style = TextStyle(fontSize = 11.sp, color = AntiScrollColors.DimText))
            }

            // ── Quote area ────────────────────────────────────────────────────
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(modifier = Modifier.padding(horizontal = 32.dp).alpha(if (visible) 1f else 0f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp)) {
                    Text("❝", style = TextStyle(fontSize = 60.sp,
                        brush = Brush.linearGradient(listOf(AntiScrollColors.RedOrange.copy(.6f),
                            AntiScrollColors.BurntOrange.copy(.3f)))))
                    Text(quotes[idx].text, style = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Light,
                        fontStyle = FontStyle.Italic, lineHeight = 34.sp,
                        textAlign = TextAlign.Center, color = AntiScrollColors.White, letterSpacing = .3.sp))
                    Box(modifier = Modifier.width(50.dp).height(2.dp).background(
                        Brush.horizontalGradient(listOf(Color.Transparent, AntiScrollColors.RedOrange, Color.Transparent))))
                    Text(quotes[idx].category.uppercase(), style = TextStyle(fontSize = 9.sp,
                        letterSpacing = 3.sp, color = AntiScrollColors.RedOrange.copy(.7f),
                        fontWeight = FontWeight.Medium))
                }
            }

            // ── Action row ────────────────────────────────────────────────────
            Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {

                // Prev
                IconBtn("←") { goTo(idx - 1) }

                // Favorite
                IconBtn(if (favorites.contains(idx)) "❤️" else "🤍") {
                    favorites = if (favorites.contains(idx)) favorites - idx else favorites + idx
                }

                // Random
                IconBtn("🎲") { goTo(quotes.indices.random()) }

                // Share
                IconBtn("↗") {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "\"${quotes[idx].text}\"\n\n— via AntiScroll")
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share Quote"))
                }

                // Next
                IconBtn("→") { goTo(idx + 1) }
            }

            // ── Progress & dots ───────────────────────────────────────────────
            Column(modifier = Modifier.fillMaxWidth().padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {

                Box(modifier = Modifier.fillMaxWidth().height(2.dp)
                    .background(AntiScrollColors.Divider, RoundedCornerShape(1.dp))) {
                    Box(modifier = Modifier.fillMaxWidth(progress).fillMaxHeight()
                        .background(Brush.horizontalGradient(
                            listOf(AntiScrollColors.RedOrange, AntiScrollColors.GlowOrange)),
                            RoundedCornerShape(1.dp)))
                }

                Text("Swipe left/right to navigate · auto-advances every 9 min",
                    style = TextStyle(fontSize = 9.sp, color = AntiScrollColors.DimText, textAlign = TextAlign.Center))

                // Dot indicators — max 8 visible
                val dotCount    = minOf(quotes.size, 8)
                val dotGroupStart = (idx / dotCount) * dotCount
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(dotCount) { i ->
                        val actualIdx = dotGroupStart + i
                        Box(modifier = Modifier.size(if (actualIdx == idx) 8.dp else 4.dp)
                            .background(
                                if (actualIdx == idx) AntiScrollColors.RedOrange else AntiScrollColors.DimText,
                                CircleShape))
                    }
                }
            }
        }
    }
}

@Composable
private fun IconBtn(label: String, onClick: () -> Unit) {
    Box(modifier = Modifier.size(40.dp)
        .background(AntiScrollColors.SurfaceCard, CircleShape)
        .border(1.dp, AntiScrollColors.Divider, CircleShape)
        .clip(CircleShape).clickable { onClick() },
        contentAlignment = Alignment.Center) {
        Text(label, fontSize = 16.sp, color = AntiScrollColors.White)
    }
}
