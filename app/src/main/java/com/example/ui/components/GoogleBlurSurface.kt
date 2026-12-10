package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ExlAdminCrimson
import com.example.ui.theme.ExlDevTeal
import com.example.ui.theme.ExlPremiumGold
import com.example.ui.theme.ExlPremiumViolet
import com.example.ui.theme.GoogleBrandBlue
import com.example.ui.theme.GoogleBrandGreen
import com.example.ui.theme.GoogleBrandRed
import com.example.ui.theme.GoogleBrandYellow

/**
 * High-performance soft Google 4-color blurred aurora background.
 * Uses multi-stop Gaussian-falloff radial gradients cached via drawWithCache by default (zero frame drops / zero offscreen blur overdraw),
 * with optional smooth drift animation when [motionEnabled] is true.
 */
@Composable
fun GoogleBlurredBackground(
    blurIntensity: String = "medium",
    motionEnabled: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val alphaScale = when (blurIntensity) {
        "soft" -> if (isDark) 0.14f else 0.12f
        "vivid" -> if (isDark) 0.30f else 0.26f
        else -> if (isDark) 0.21f else 0.19f
    }

    val drift = if (motionEnabled) {
        val transition = rememberInfiniteTransition(label = "google_aurora")
        val animated by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 16000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "aurora_drift"
        )
        animated
    } else {
        0.35f
    }

    val bgColor = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val maxDim = maxOf(w, h)

                val c1 = Offset(w * (0.14f + 0.08f * drift), h * (0.12f + 0.05f * drift))
                val r1 = maxDim * 0.64f
                val b1 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to GoogleBrandBlue.copy(alpha = alphaScale * 1.05f),
                        0.38f to GoogleBrandBlue.copy(alpha = alphaScale * 0.50f),
                        0.72f to GoogleBrandBlue.copy(alpha = alphaScale * 0.14f),
                        1.0f to Color.Transparent
                    ),
                    center = c1,
                    radius = r1
                )

                val c2 = Offset(w * (0.88f - 0.07f * drift), h * (0.18f + 0.06f * drift))
                val r2 = maxDim * 0.56f
                val b2 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to GoogleBrandRed.copy(alpha = alphaScale * 0.88f),
                        0.40f to GoogleBrandRed.copy(alpha = alphaScale * 0.40f),
                        0.75f to GoogleBrandRed.copy(alpha = alphaScale * 0.10f),
                        1.0f to Color.Transparent
                    ),
                    center = c2,
                    radius = r2
                )

                val c3 = Offset(w * (0.20f + 0.10f * drift), h * (0.62f - 0.07f * drift))
                val r3 = maxDim * 0.54f
                val b3 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to GoogleBrandYellow.copy(alpha = alphaScale * 0.78f),
                        0.40f to GoogleBrandYellow.copy(alpha = alphaScale * 0.34f),
                        0.75f to GoogleBrandYellow.copy(alpha = alphaScale * 0.09f),
                        1.0f to Color.Transparent
                    ),
                    center = c3,
                    radius = r3
                )

                val c4 = Offset(w * (0.82f - 0.08f * drift), h * (0.84f - 0.05f * drift))
                val r4 = maxDim * 0.60f
                val b4 = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to GoogleBrandGreen.copy(alpha = alphaScale * 0.95f),
                        0.38f to GoogleBrandGreen.copy(alpha = alphaScale * 0.42f),
                        0.72f to GoogleBrandGreen.copy(alpha = alphaScale * 0.12f),
                        1.0f to Color.Transparent
                    ),
                    center = c4,
                    radius = r4
                )

                onDrawBehind {
                    drawCircle(brush = b1, center = c1, radius = r1)
                    drawCircle(brush = b2, center = c2, radius = r2)
                    drawCircle(brush = b3, center = c3, radius = r3)
                    drawCircle(brush = b4, center = c4, radius = r4)
                }
            }
    ) {
        content()
    }
}

@Composable
fun FrostedGlassSurface(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    alpha: Float = 0.80f,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = alpha),
        border = BorderStroke(
            width = 0.8.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    GoogleBrandBlue.copy(alpha = 0.24f),
                    GoogleBrandRed.copy(alpha = 0.16f),
                    GoogleBrandYellow.copy(alpha = 0.18f),
                    GoogleBrandGreen.copy(alpha = 0.22f)
                )
            )
        ),
        tonalElevation = 1.dp,
        content = content
    )
}

/**
 * Custom Exlgram Premium 4-point sparkle emblem in Google's 4 colors (NO Telegram logo).
 */
@Composable
fun ExlPremiumEmblem(
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val r = this.size.minDimension / 2f
        val inner = r * 0.30f

        val sparklePath = Path().apply {
            moveTo(cx, cy - r)
            quadraticTo(cx + inner * 0.4f, cy - inner * 0.4f, cx + r, cy)
            quadraticTo(cx + inner * 0.4f, cy + inner * 0.4f, cx, cy + r)
            quadraticTo(cx - inner * 0.4f, cy + inner * 0.4f, cx - r, cy)
            quadraticTo(cx - inner * 0.4f, cy - inner * 0.4f, cx, cy - r)
            close()
        }

        drawPath(
            path = sparklePath,
            brush = Brush.sweepGradient(
                colors = listOf(
                    GoogleBrandBlue,
                    GoogleBrandRed,
                    GoogleBrandYellow,
                    GoogleBrandGreen,
                    GoogleBrandBlue
                ),
                center = Offset(cx, cy)
            )
        )
    }
}

@Composable
fun UserRoleAndPremiumChip(
    roleBadge: String?,
    premiumActive: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        if (roleBadge == "dev" || roleBadge == "admin") {
            Surface(
                shape = CircleShape,
                color = if (roleBadge == "dev") ExlDevTeal.copy(alpha = 0.16f) else ExlAdminCrimson.copy(alpha = 0.16f),
                border = BorderStroke(
                    0.8.dp,
                    if (roleBadge == "dev") ExlDevTeal.copy(alpha = 0.55f) else ExlAdminCrimson.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp)
                ) {
                    Icon(
                        imageVector = if (roleBadge == "dev") Icons.Filled.Code else Icons.Filled.Shield,
                        contentDescription = roleBadge,
                        tint = if (roleBadge == "dev") ExlDevTeal else ExlAdminCrimson,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (roleBadge == "dev") "DEV" else "ADMIN",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (roleBadge == "dev") ExlDevTeal else ExlAdminCrimson
                    )
                }
            }
        }
        if (premiumActive) {
            if (roleBadge == "dev" || roleBadge == "admin") {
                Spacer(modifier = Modifier.width(4.dp))
            }
            Surface(
                shape = CircleShape,
                color = ExlPremiumViolet.copy(alpha = 0.16f),
                border = BorderStroke(0.8.dp, ExlPremiumGold.copy(alpha = 0.6f))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = "Exl premium",
                        tint = ExlPremiumGold,
                        modifier = Modifier.size(11.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "EXL+",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = GoogleBrandBlue
                    )
                }
            }
        }
    }
}
