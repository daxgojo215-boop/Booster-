package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CyanGlow
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GunmetalCard
import com.example.ui.theme.HyperLime
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.OrbitronFamily
import com.example.ui.theme.SteelBorder

@Composable
fun CyberCard(
    modifier: Modifier = Modifier,
    borderColor: Color = SteelBorder,
    backgroundColor: Color = GunmetalCard,
    cornerRadius: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun StatusPill(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    dotActive: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (dotActive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor),
                )
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun TelemetryGaugeRing(
    valuePercent: Int,
    label: String,
    accentColor: Color,
    secondaryColor: Color = HyperLime,
    size: Dp = 148.dp,
    strokeWidth: Dp = 11.dp,
    modifier: Modifier = Modifier,
) {
    val animatedFraction by animateFloatAsState(
        targetValue = (valuePercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 220f),
        label = "gauge_progress",
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f + 6f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Outer hairline tick ring
            drawCircle(
                color = accentColor.copy(alpha = 0.18f),
                radius = this.size.minDimension / 2f - 1f,
                style = Stroke(width = 1.5f),
            )

            // Track arc
            drawArc(
                color = Color(0xFF1A2940),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            // Soft glow arc
            drawArc(
                color = accentColor.copy(alpha = 0.24f),
                startAngle = 135f,
                sweepAngle = 270f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 1.9f, cap = StrokeCap.Round),
            )

            // Active gradient arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(accentColor, secondaryColor, accentColor),
                ),
                startAngle = 135f,
                sweepAngle = 270f * animatedFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$valuePercent",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = OrbitronFamily,
                    fontSize = 36.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                ),
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = accentColor,
                    letterSpacing = 1.3.sp,
                    fontWeight = FontWeight.Bold,
                ),
            )
        }
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    progressFraction: Float? = null,
    modifier: Modifier = Modifier,
) {
    CyberCard(
        modifier = modifier,
        borderColor = accentColor.copy(alpha = 0.28f),
        cornerRadius = 16.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = 0.8.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontFamily = OrbitronFamily,
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onBackground,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFamily,
                color = accentColor,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (progressFraction != null) {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFF1A283D)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progressFraction.coerceIn(0.02f, 1f))
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(accentColor.copy(alpha = 0.7f), accentColor),
                            ),
                        ),
                )
            }
        }
    }
}

@Composable
fun FpsSparklineChart(
    samples: List<Float>,
    accentColor: Color = HyperLime,
    targetFps: Float = 60f,
    modifier: Modifier = Modifier,
) {
    val maxScale = maxOf(targetFps * 1.15f, samples.maxOrNull() ?: targetFps, 60f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF070C14)),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            val w = size.width
            val h = size.height

            // Grid lines
            for (i in 0..2) {
                val y = h * (i / 2f)
                drawLine(
                    color = SteelBorder.copy(alpha = 0.45f),
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1f,
                )
            }

            // Target 60 FPS guide
            val targetY = h - (targetFps / maxScale).coerceIn(0f, 1f) * h
            drawLine(
                color = ElectricCyan.copy(alpha = 0.45f),
                start = Offset(0f, targetY),
                end = Offset(w, targetY),
                strokeWidth = 1.5f,
            )

            if (samples.size < 2) return@Canvas

            val stepX = w / (samples.size - 1).coerceAtLeast(1)
            val linePath = Path()
            val fillPath = Path()

            samples.forEachIndexed { idx, value ->
                val x = idx * stepX
                val y = h - (value / maxScale).coerceIn(0f, 1f) * h
                if (idx == 0) {
                    linePath.moveTo(x, y)
                    fillPath.moveTo(x, h)
                    fillPath.lineTo(x, y)
                } else {
                    linePath.lineTo(x, y)
                    fillPath.lineTo(x, y)
                }
            }
            fillPath.lineTo(w, h)
            fillPath.close()

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.32f), Color.Transparent),
                ),
            )
            drawPath(
                path = linePath,
                color = accentColor,
                style = Stroke(width = 2.6f, cap = StrokeCap.Round),
            )
        }

        Text(
            text = "${targetFps.toInt()} FPS REF",
            style = MaterialTheme.typography.labelSmall.copy(
                color = ElectricCyan.copy(alpha = 0.8f),
                fontSize = 9.sp,
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ElectricCyan),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = MaterialTheme.colorScheme.onBackground,
                    letterSpacing = 1.4.sp,
                ),
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = CyanGlow.copy(alpha = 1f).let { ElectricCyan },
                ),
            )
        }
    }
}
