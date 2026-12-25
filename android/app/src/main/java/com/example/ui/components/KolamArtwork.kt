package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class TaraPose { HAPPY, CHEER, THINK, LIGHTBULB }

/**
 * Kolam Loop app icon mark rendered cleanly using the bundled generated brand logo.
 */
@Composable
fun KolamLoopIcon(
    size: Dp = 64.dp,
    cornerRadius: Dp = size * 0.26f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(NamoboColors.Teal),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_kolam_launcher_1797823546729),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** Kolam Loop icon paired with the "NaMoBo" teal display wordmark. */
@Composable
fun KolamLogoLockup(
    iconSize: Dp = 32.dp,
    textSize: Int = 18,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        KolamLoopIcon(size = iconSize, cornerRadius = iconSize * 0.26f)
        Text(
            text = "NaMoBo",
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = textSize.sp,
            color = NamoboColors.TealDeep
        )
    }
}

/**
 * Tara — NaMoBo's round, smiling turmeric-yellow star mascot with a layered marigold flower.
 * Rendered crisply with high-resolution radial shading & vector paths so every pose stays
 * locked to the exact same pixel bounds.
 */
@Composable
fun TaraMascot(
    pose: TaraPose = TaraPose.HAPPY,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    // Keep outer layout box strictly equal to `size` so Tara never shifts vertically across poses.
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val outerR = this.size.minDimension * 0.46f
            val innerR = outerR * 0.62f

            // Build a plump 5-point rounded star path
            val path = Path()
            val pts = mutableListOf<Offset>()
            val totalPts = 10
            for (i in 0 until totalPts) {
                val angle = -PI / 2.0 + i * (PI / 5.0)
                val r = if (i % 2 == 0) outerR else innerR
                pts.add(Offset(cx + (cos(angle) * r).toFloat(), cy + (sin(angle) * r).toFloat()))
            }
            for (i in 0 until totalPts) {
                val prev = pts[(i - 1 + totalPts) % totalPts]
                val curr = pts[i]
                val next = pts[(i + 1) % totalPts]
                val startX = curr.x + (prev.x - curr.x) * 0.34f
                val startY = curr.y + (prev.y - curr.y) * 0.34f
                val endX = curr.x + (next.x - curr.x) * 0.34f
                val endY = curr.y + (next.y - curr.y) * 0.34f
                if (i == 0) path.moveTo(startX, startY) else path.lineTo(startX, startY)
                path.quadraticTo(curr.x, curr.y, endX, endY)
            }
            path.close()

            // Soft dimensional turmeric-haldi radial shading
            drawPath(
                path,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE57F), NamoboColors.StarYellow, Color(0xFFF3A712)),
                    center = Offset(cx - outerR * 0.22f, cy - outerR * 0.28f),
                    radius = outerR * 1.45f
                )
            )
            // Soft warm inner edge for plushness
            drawPath(
                path,
                color = NamoboColors.Marigold.copy(alpha = 0.24f),
                style = Stroke(width = this.size.minDimension * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            // Crisp warm outline
            drawPath(
                path,
                color = Color(0xFFD68910),
                style = Stroke(width = this.size.minDimension * 0.026f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Tiny glossy highlight arc near upper-left point
            val gloss = Path().apply {
                moveTo(cx - outerR * 0.17f, cy - outerR * 0.43f)
                quadraticTo(cx - outerR * 0.08f, cy - outerR * 0.56f, cx + outerR * 0.02f, cy - outerR * 0.53f)
            }
            drawPath(
                gloss,
                color = Color.White.copy(alpha = 0.55f),
                style = Stroke(width = this.size.minDimension * 0.028f, cap = StrokeCap.Round)
            )

            // Soft feathered rosy cheeks
            val cheekY = cy + outerR * 0.14f
            val cheekOffX = outerR * 0.30f
            listOf(-cheekOffX, cheekOffX).forEach { ox ->
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFF48FB1).copy(alpha = 0.78f), Color(0xFFF48FB1).copy(alpha = 0f)),
                        center = Offset(cx + ox, cheekY),
                        radius = outerR * 0.14f
                    ),
                    topLeft = Offset(cx + ox - outerR * 0.14f, cheekY - outerR * 0.09f),
                    size = Size(outerR * 0.28f, outerR * 0.18f)
                )
            }

            // Eyes & mouth
            val eyeY = cy - outerR * 0.02f
            val eyeOffX = outerR * 0.19f
            val strokeW = this.size.minDimension * 0.042f
            when (pose) {
                TaraPose.CHEER -> {
                    listOf(-eyeOffX, eyeOffX).forEach { ox ->
                        val arc = Path().apply {
                            moveTo(cx + ox - outerR * 0.09f, eyeY + outerR * 0.03f)
                            quadraticTo(cx + ox, eyeY - outerR * 0.11f, cx + ox + outerR * 0.09f, eyeY + outerR * 0.03f)
                        }
                        drawPath(arc, color = NamoboColors.Kajal, style = Stroke(width = strokeW, cap = StrokeCap.Round))
                    }
                    // Open happy mouth with tiny coral tongue
                    val mouth = Path().apply {
                        moveTo(cx - outerR * 0.12f, cy + outerR * 0.15f)
                        quadraticTo(cx, cy + outerR * 0.36f, cx + outerR * 0.12f, cy + outerR * 0.15f)
                        close()
                    }
                    drawPath(mouth, color = NamoboColors.TerracottaDeep)
                    drawOval(
                        color = Color(0xFFE57373),
                        topLeft = Offset(cx - outerR * 0.06f, cy + outerR * 0.20f),
                        size = Size(outerR * 0.12f, outerR * 0.065f)
                    )
                }
                TaraPose.THINK, TaraPose.LIGHTBULB -> {
                    listOf(-eyeOffX, eyeOffX).forEach { ox ->
                        drawCircle(NamoboColors.Kajal, radius = outerR * 0.072f, center = Offset(cx + ox, eyeY - outerR * 0.02f))
                        drawCircle(Color.White, radius = outerR * 0.026f, center = Offset(cx + ox + outerR * 0.022f, eyeY - outerR * 0.042f))
                        drawCircle(Color.White.copy(alpha = 0.8f), radius = outerR * 0.012f, center = Offset(cx + ox - outerR * 0.02f, eyeY + outerR * 0.004f))
                    }
                    val smile = Path().apply {
                        moveTo(cx - outerR * 0.06f, cy + outerR * 0.18f)
                        quadraticTo(cx + outerR * 0.01f, cy + outerR * 0.24f, cx + outerR * 0.07f, cy + outerR * 0.16f)
                    }
                    drawPath(smile, color = NamoboColors.Kajal, style = Stroke(width = strokeW * 0.82f, cap = StrokeCap.Round))
                }
                TaraPose.HAPPY -> {
                    listOf(-eyeOffX, eyeOffX).forEach { ox ->
                        drawCircle(NamoboColors.Kajal, radius = outerR * 0.072f, center = Offset(cx + ox, eyeY))
                        drawCircle(Color.White, radius = outerR * 0.026f, center = Offset(cx + ox + outerR * 0.022f, eyeY - outerR * 0.024f))
                        drawCircle(Color.White.copy(alpha = 0.8f), radius = outerR * 0.012f, center = Offset(cx + ox - outerR * 0.02f, eyeY + outerR * 0.022f))
                    }
                    val smile = Path().apply {
                        moveTo(cx - outerR * 0.10f, cy + outerR * 0.15f)
                        quadraticTo(cx, cy + outerR * 0.27f, cx + outerR * 0.10f, cy + outerR * 0.15f)
                    }
                    drawPath(smile, color = NamoboColors.Kajal, style = Stroke(width = strokeW * 0.86f, cap = StrokeCap.Round))
                }
            }

            // Layered marigold flower tucked on upper-right point
            val fx = cx + outerR * 0.36f
            val fy = cy - outerR * 0.41f
            val leafPath = Path().apply {
                moveTo(fx, fy)
                quadraticTo(fx + outerR * 0.17f, fy - outerR * 0.17f, fx + outerR * 0.26f, fy - outerR * 0.04f)
                quadraticTo(fx + outerR * 0.12f, fy + outerR * 0.05f, fx, fy)
                close()
            }
            drawPath(leafPath, color = NamoboColors.SuccessGreen)
            val petalCount = 8
            val pDist = outerR * 0.098f
            val pRad = outerR * 0.068f
            for (p in 0 until petalCount) {
                val a = p * (2.0 * PI / petalCount)
                drawCircle(
                    color = if (p % 2 == 0) NamoboColors.Marigold else Color(0xFFFFA726),
                    radius = pRad,
                    center = Offset(fx + (cos(a) * pDist).toFloat(), fy + (sin(a) * pDist).toFloat())
                )
            }
            drawCircle(color = NamoboColors.StarYellow, radius = outerR * 0.062f, center = Offset(fx, fy))
            drawCircle(color = NamoboColors.TerracottaDeep, radius = outerR * 0.036f, center = Offset(fx, fy))
        }

        if (pose == TaraPose.LIGHTBULB) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 4.dp, y = (-2).dp)
                    .size((size.value * 0.30f).dp.coerceIn(26.dp, 38.dp))
                    .clip(CircleShape)
                    .background(NamoboColors.StarYellowLight)
                    .border(2.dp, NamoboColors.Kajal, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = NamoboColors.StarInk,
                    modifier = Modifier.size((size.value * 0.18f).dp.coerceIn(15.dp, 22.dp))
                )
            }
        }
    }
}

/** Decorative marigold-and-mango-leaf toran garland across the top edge. */
@Composable
fun MarigoldToran(
    modifier: Modifier = Modifier,
    height: Dp = 28.dp
) {
    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val w = size.width
        val h = size.height
        val count = (w / 46f).toInt().coerceAtLeast(7)
        val segW = w / count

        // Warm festive double cord
        drawLine(
            color = NamoboColors.StarYellow,
            start = Offset(0f, 3.dp.toPx()),
            end = Offset(w, 3.dp.toPx()),
            strokeWidth = 2.4.dp.toPx()
        )
        drawLine(
            color = NamoboColors.Marigold.copy(alpha = 0.6f),
            start = Offset(0f, 4.5.dp.toPx()),
            end = Offset(w, 4.5.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        for (i in 0 until count) {
            val midX = segW * i + segW / 2f
            // Crisp mango leaf with center vein
            val leaf = Path().apply {
                moveTo(midX - segW * 0.24f, 4.dp.toPx())
                quadraticTo(midX, h * 0.94f, midX + segW * 0.24f, 4.dp.toPx())
                close()
            }
            drawPath(leaf, color = if (i % 2 == 0) Color(0xFF3E8E41) else Color(0xFF4B9E4E))
            drawLine(
                color = Color(0xFF66BB6A).copy(alpha = 0.65f),
                start = Offset(midX, 5.dp.toPx()),
                end = Offset(midX, h * 0.72f),
                strokeWidth = 1.dp.toPx()
            )
            // Symmetrical layered marigold blossoms centered on segment dividers
            if (i > 0) {
                val rx = segW * i
                val rOuter = (h * 0.24f).coerceAtLeast(6.5f)
                val blossomColor = if (i % 2 == 0) NamoboColors.Marigold else NamoboColors.StarYellow
                drawCircle(color = blossomColor, radius = rOuter, center = Offset(rx, h * 0.34f))
                drawCircle(color = Color.White.copy(alpha = 0.28f), radius = rOuter * 0.58f, center = Offset(rx - rOuter * 0.14f, h * 0.30f))
                drawCircle(color = NamoboColors.Terracotta, radius = (h * 0.085f).coerceAtLeast(2.4f), center = Offset(rx, h * 0.34f))
            }
        }
    }
}

/** Subtle repeating terracotta jaali lattice pattern fading cleanly into cream. */
@Composable
fun JaaliPatternBackground(
    modifier: Modifier = Modifier,
    alpha: Float = 0.14f,
    fadeHeightFraction: Float = 1f
) {
    Canvas(modifier = modifier) {
        val tile = 34.dp.toPx()
        val maxY = size.height * fadeHeightFraction.coerceIn(0.1f, 1f)
        val cols = (size.width / tile).toInt() + 2
        val rows = (maxY / tile).toInt() + 1

        for (r in 0..rows) {
            val yRatio = (r * tile / maxY).coerceIn(0f, 1f)
            val rowAlpha = alpha * (1f - yRatio * 0.72f).coerceAtLeast(0.08f)
            val strokeColor = NamoboColors.Terracotta.copy(alpha = rowAlpha)
            for (c in 0..cols) {
                val cx = c * tile
                val cy = r * tile
                drawCircle(
                    color = strokeColor,
                    radius = tile * 0.42f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.1.dp.toPx())
                )
                drawCircle(
                    color = strokeColor,
                    radius = tile * 0.18f,
                    center = Offset(cx + tile / 2f, cy + tile / 2f),
                    style = Stroke(width = 1.dp.toPx())
                )
                val diamond = Path().apply {
                    moveTo(cx, cy - tile * 0.28f)
                    lineTo(cx + tile * 0.28f, cy)
                    lineTo(cx, cy + tile * 0.28f)
                    lineTo(cx - tile * 0.28f, cy)
                    close()
                }
                drawPath(diamond, color = strokeColor, style = Stroke(width = 0.9.dp.toPx()))
            }
        }
    }
}

/**
 * Delicate 8-petal woven sikku-kolam lotus mandala with pulli dots,
 * matching NaMoBo's handcrafted Kolam Loop brand identity.
 */
fun DrawScope.drawKolamMotif(
    center: Offset,
    radius: Float,
    color: Color,
    accentColor: Color = color,
    strokeScale: Float = 1f
) {
    val sw = (radius * 0.052f * strokeScale).coerceIn(1.2f, 6f)
    val petalCount = 8

    // Delicate outer scalloped lotus petals
    val outerPath = Path()
    for (i in 0 until petalCount) {
        val baseAngle = (i * (2.0 * PI / petalCount))
        val prevAngle = baseAngle - (PI / petalCount)
        val nextAngle = baseAngle + (PI / petalCount)
        val tipR = radius * 0.98f
        val valleyR = radius * 0.62f
        val ctrlR = radius * 0.94f

        val pStart = Offset(
            center.x + (cos(prevAngle) * valleyR).toFloat(),
            center.y + (sin(prevAngle) * valleyR).toFloat()
        )
        val pCtrl1 = Offset(
            center.x + (cos(baseAngle - PI / (petalCount * 2.2)) * ctrlR).toFloat(),
            center.y + (sin(baseAngle - PI / (petalCount * 2.2)) * ctrlR).toFloat()
        )
        val pTip = Offset(
            center.x + (cos(baseAngle) * tipR).toFloat(),
            center.y + (sin(baseAngle) * tipR).toFloat()
        )
        val pCtrl2 = Offset(
            center.x + (cos(baseAngle + PI / (petalCount * 2.2)) * ctrlR).toFloat(),
            center.y + (sin(baseAngle + PI / (petalCount * 2.2)) * ctrlR).toFloat()
        )
        val pEnd = Offset(
            center.x + (cos(nextAngle) * valleyR).toFloat(),
            center.y + (sin(nextAngle) * valleyR).toFloat()
        )
        if (i == 0) outerPath.moveTo(pStart.x, pStart.y)
        outerPath.cubicTo(pCtrl1.x, pCtrl1.y, pTip.x, pTip.y, pTip.x, pTip.y)
        outerPath.cubicTo(pTip.x, pTip.y, pCtrl2.x, pCtrl2.y, pEnd.x, pEnd.y)
    }
    outerPath.close()
    drawPath(outerPath, color = color, style = Stroke(width = sw, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Woven 4-lobe inner sikku diamond star (shifted 45° for rich interlocking contrast)
    val innerPath = Path()
    val innerSteps = petalCount
    for (i in 0 until innerSteps) {
        val a = i * (2.0 * PI / innerSteps) + (PI / innerSteps)
        val nextA = (i + 1) * (2.0 * PI / innerSteps) + (PI / innerSteps)
        val midA = (a + nextA) / 2.0
        val rPt = radius * 0.50f
        val rCtrl = radius * 0.78f
        val sx = center.x + (cos(a) * rPt).toFloat()
        val sy = center.y + (sin(a) * rPt).toFloat()
        val ex = center.x + (cos(nextA) * rPt).toFloat()
        val ey = center.y + (sin(nextA) * rPt).toFloat()
        val cx = center.x + (cos(midA) * rCtrl).toFloat()
        val cy = center.y + (sin(midA) * rCtrl).toFloat()
        if (i == 0) innerPath.moveTo(sx, sy)
        innerPath.quadraticTo(cx, cy, ex, ey)
    }
    innerPath.close()
    drawPath(innerPath, color = color, style = Stroke(width = sw * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    // Crisp concentric guide ring
    drawCircle(
        color = color.copy(alpha = color.alpha * 0.72f),
        radius = radius * 0.34f,
        center = center,
        style = Stroke(width = sw * 0.85f)
    )

    // Pulli dots inside each outer petal & diagonal valleys
    val dotR = (radius * 0.045f).coerceIn(1.5f, 5.5f)
    for (i in 0 until petalCount) {
        val a = i * (2.0 * PI / petalCount)
        val dotPos = Offset(
            center.x + (cos(a) * radius * 0.76f).toFloat(),
            center.y + (sin(a) * radius * 0.76f).toFloat()
        )
        drawCircle(color = accentColor, radius = dotR, center = dotPos)

        // Fine outer accent bead at each tip
        val tipBeadPos = Offset(
            center.x + (cos(a) * radius * 1.10f).toFloat(),
            center.y + (sin(a) * radius * 1.10f).toFloat()
        )
        drawCircle(color = color.copy(alpha = color.alpha * 0.8f), radius = dotR * 0.65f, center = tipBeadPos)
    }

    // Center lotus bindu
    drawCircle(color = accentColor, radius = (radius * 0.095f).coerceIn(2.5f, 8f), center = center)
    drawCircle(
        color = color.copy(alpha = color.alpha * 0.7f),
        radius = (radius * 0.18f).coerceIn(4f, 14f),
        center = center,
        style = Stroke(width = sw * 0.8f)
    )
}

/** Draw a flat perspective-foreshortened Kolam rangoli mat onto a celebration floor oval. */
private fun DrawScope.drawKolamFloorRug(
    center: Offset,
    rx: Float,
    ry: Float
) {
    val rugTopLeft = Offset(center.x - rx, center.y - ry)
    val rugSize = Size(rx * 2f, ry * 2f)

    // Soft ambient floor shadow beneath the mat
    drawOval(
        color = NamoboColors.Kajal.copy(alpha = 0.14f),
        topLeft = Offset(rugTopLeft.x + 2.dp.toPx(), rugTopLeft.y + 4.dp.toPx()),
        size = rugSize
    )

    // Rich terracotta clay-mat gradient
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFC25B33), NamoboColors.Terracotta, Color(0xFF933D1E)),
            center = Offset(center.x, center.y - ry * 0.25f),
            radius = rx * 1.15f
        ),
        topLeft = rugTopLeft,
        size = rugSize
    )

    // Subtle crisp outer rim
    drawOval(
        color = NamoboColors.TerracottaDeep.copy(alpha = 0.55f),
        topLeft = rugTopLeft,
        size = rugSize,
        style = Stroke(width = 1.6.dp.toPx())
    )

    // Perspective-foreshortened concentric Kolam mandala woven flat onto the rug
    val squashY = ry / rx
    withTransform({
        translate(left = center.x, top = center.y)
        scale(scaleX = 1f, scaleY = squashY, pivot = Offset.Zero)
    }) {
        // Outer fine dashed rice-flour border
        drawCircle(
            color = NamoboColors.SurfaceWhite.copy(alpha = 0.82f),
            radius = rx * 0.90f,
            center = Offset.Zero,
            style = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(11f, 9f), 0f)
            )
        )
        // Thin inner framing ring
        drawCircle(
            color = NamoboColors.StarYellowLight.copy(alpha = 0.55f),
            radius = rx * 0.82f,
            center = Offset.Zero,
            style = Stroke(width = 1.3.dp.toPx())
        )
        // Full 16-petal delicate outer scalloped ring
        val scallopCount = 16
        val scallopPath = Path()
        for (i in 0 until scallopCount) {
            val a0 = i * (2.0 * PI / scallopCount)
            val a1 = (i + 1) * (2.0 * PI / scallopCount)
            val mid = (a0 + a1) / 2.0
            val p0 = Offset((cos(a0) * rx * 0.72f).toFloat(), (sin(a0) * rx * 0.72f).toFloat())
            val pm = Offset((cos(mid) * rx * 0.84f).toFloat(), (sin(mid) * rx * 0.84f).toFloat())
            val p1 = Offset((cos(a1) * rx * 0.72f).toFloat(), (sin(a1) * rx * 0.72f).toFloat())
            if (i == 0) scallopPath.moveTo(p0.x, p0.y)
            scallopPath.quadraticTo(pm.x, pm.y, p1.x, p1.y)
            // Tiny haldi-gold dot tucked in each scallop arch
            drawCircle(
                color = NamoboColors.StarYellowLight.copy(alpha = 0.9f),
                radius = 2.6.dp.toPx(),
                center = Offset((cos(mid) * rx * 0.74f).toFloat(), (sin(mid) * rx * 0.74f).toFloat())
            )
        }
        scallopPath.close()
        drawPath(
            scallopPath,
            color = NamoboColors.SurfaceWhite.copy(alpha = 0.78f),
            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Interwoven 8-petal Kolam mandala sitting flat in perspective
        drawKolamMotif(
            center = Offset.Zero,
            radius = rx * 0.60f,
            color = NamoboColors.SurfaceWhite.copy(alpha = 0.82f),
            accentColor = NamoboColors.StarYellowLight.copy(alpha = 0.95f),
            strokeScale = 0.9f
        )
    }

    // Soft grounded shadow right beneath Tara's star points
    drawOval(
        color = NamoboColors.TerracottaDeep.copy(alpha = 0.34f),
        topLeft = Offset(center.x - rx * 0.34f, center.y - ry * 0.30f),
        size = Size(rx * 0.68f, ry * 0.44f)
    )
}

/** Tiny 4-point sparkle star used as festive confetti in RewardScene. */
private fun DrawScope.drawSparkle(center: Offset, r: Float, color: Color) {
    val p = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x, center.y, center.x + r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + r)
        quadraticTo(center.x, center.y, center.x - r, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - r)
        close()
    }
    drawPath(p, color = color)
}

/** Rounded terracotta header with faint kolam motifs and optional marigold toran (Kid Mode screens). */
@Composable
fun KolamHeader(
    modifier: Modifier = Modifier,
    height: Dp = 236.dp,
    showToran: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(
                Brush.verticalGradient(
                    listOf(NamoboColors.Terracotta, Color(0xFFA24421))
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val motifColor = Color.White.copy(alpha = 0.16f)
            val accentColor = NamoboColors.StarYellowLight.copy(alpha = 0.25f)
            drawKolamMotif(Offset(size.width * 0.08f, size.height * 0.56f), size.height * 0.28f, motifColor, accentColor)
            drawKolamMotif(Offset(size.width * 0.92f, size.height * 0.48f), size.height * 0.32f, motifColor, accentColor)
        }
        if (showToran) {
            MarigoldToran(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
            )
        }
        Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
            content()
        }
    }
}

/** Celebration pedestal scene with toran, jaali, warm halo, perspective kolam rug, sparkles, and grounded Tara. */
@Composable
fun RewardScene(
    modifier: Modifier = Modifier,
    height: Dp = 224.dp,
    taraPose: TaraPose = TaraPose.CHEER
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(26.dp))
            .background(NamoboColors.SurfaceWhite)
            .border(1.5.dp, NamoboColors.CardBorder, RoundedCornerShape(26.dp))
    ) {
        JaaliPatternBackground(modifier = Modifier.fillMaxSize(), alpha = 0.20f)
        MarigoldToran(modifier = Modifier.align(Alignment.TopCenter))

        // Warm soft spotlight behind Tara + perspective terracotta kolam floor rug & festive sparkles
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(NamoboColors.StarYellowLight.copy(alpha = 0.48f), Color.Transparent),
                    center = Offset(size.width / 2f, size.height * 0.48f),
                    radius = size.minDimension * 0.52f
                ),
                radius = size.minDimension * 0.52f,
                center = Offset(size.width / 2f, size.height * 0.48f)
            )

            val rx = size.width * 0.36f
            val ry = size.height * 0.17f
            val rugCenter = Offset(size.width / 2f, size.height - ry - 10.dp.toPx())
            drawKolamFloorRug(center = rugCenter, rx = rx, ry = ry)

            // Festive confetti dots & crisp sparkles placed symmetrically around Tara
            listOf(
                Triple(0.14f, 0.31f, NamoboColors.Teal),
                Triple(0.86f, 0.31f, NamoboColors.Marigold),
                Triple(0.19f, 0.56f, NamoboColors.Terracotta),
                Triple(0.81f, 0.56f, NamoboColors.Teal),
                Triple(0.10f, 0.44f, NamoboColors.StarYellow),
                Triple(0.90f, 0.44f, NamoboColors.SubjectEnglish)
            ).forEach { (xf, yf, col) ->
                drawCircle(col, radius = 4.2.dp.toPx(), center = Offset(size.width * xf, size.height * yf))
            }
            drawSparkle(Offset(size.width * 0.24f, size.height * 0.35f), 8.dp.toPx(), NamoboColors.Marigold)
            drawSparkle(Offset(size.width * 0.76f, size.height * 0.35f), 7.5.dp.toPx(), NamoboColors.Teal)
            drawSparkle(Offset(size.width * 0.16f, size.height * 0.67f), 6.dp.toPx(), NamoboColors.StarYellow)
            drawSparkle(Offset(size.width * 0.84f, size.height * 0.67f), 6.dp.toPx(), NamoboColors.Terracotta)
        }

        TaraMascot(
            pose = taraPose,
            size = (height.value * 0.54f).dp.coerceIn(92.dp, 132.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = (height.value * 0.20f).dp)
        )
    }
}

/** Small terracotta dotted divider used between sections. */
@Composable
fun KolamDotDivider(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.fillMaxWidth().height(10.dp)) {
        val spacing = 14.dp.toPx()
        var x = spacing / 2f
        while (x < size.width) {
            drawCircle(
                color = NamoboColors.Terracotta.copy(alpha = 0.35f),
                radius = 2.dp.toPx(),
                center = Offset(x, size.height / 2f)
            )
            x += spacing
        }
    }
}

/**
 * Hatched progress bar — 16dp tall, kajal outline, white track, haldi fill with fine diagonal ink hatching.
 */
@Composable
fun HatchedProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 16.dp
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .height(height)
            .clip(CircleShape)
            .background(NamoboColors.PureWhite)
            .border(2.dp, NamoboColors.Kajal, CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val fillW = size.width * clamped
            if (fillW > 2f) {
                drawRoundRect(
                    color = NamoboColors.StarYellow,
                    topLeft = Offset.Zero,
                    size = Size(fillW, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
                // Fine diagonal hatching stripes clipped inside fill width
                val step = 10.dp.toPx()
                var x = -size.height
                while (x < fillW) {
                    val xStart = x.coerceAtLeast(0f)
                    val xEnd = (x + size.height * 0.6f).coerceAtMost(fillW)
                    if (xEnd > xStart) {
                        drawLine(
                            color = NamoboColors.Terracotta.copy(alpha = 0.35f),
                            start = Offset(xStart, size.height),
                            end = Offset(xEnd, 0f),
                            strokeWidth = 2.dp.toPx()
                        )
                    }
                    x += step
                }
            }
        }
    }
}

/** Animated teal sound-level waveform bars used while Reading Lab listens. */
@Composable
fun SoundLevelBars(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "ra_wave")
    val heights = listOf(0.4f, 0.85f, 0.55f, 1.0f, 0.65f, 0.9f, 0.45f).mapIndexed { i, base ->
        transition.animateFloat(
            initialValue = base * 0.3f,
            targetValue = base,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 360 + i * 65, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "wave_$i"
        )
    }
    Row(
        modifier = modifier.height(34.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight(h.value.coerceIn(0.2f, 1f))
                    .clip(CircleShape)
                    .background(NamoboColors.Teal)
            )
        }
    }
}

/**
 * Hidden Parent Door for Kid Mode (K1 & K2):
 * Centered plain-looking NaMoBo logo + wordmark. Short tap does nothing.
 * Press and hold for 3 seconds: ONLY a crisp teal circular progress ring fills around the icon
 * (no toast, no dimmed screen per user instruction). On completion: haptic pulse & open passkey.
 */
@Composable
fun HiddenParentLogoDoor(
    onUnlocked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val logoLabel = stringResource(R.string.gate_logo_label)
    val progress = remember { Animatable(0f) }

    Box(
        modifier = modifier
            .semantics { contentDescription = logoLabel }
            .testTag("hidden_parent_logo_door")
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        coroutineScope {
                            var unlocked = false
                            val animJob = launch {
                                progress.snapTo(0f)
                                progress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = tween(durationMillis = 3000, easing = LinearEasing)
                                )
                                if (progress.value >= 0.999f) {
                                    unlocked = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    progress.snapTo(0f)
                                    onUnlocked()
                                }
                            }
                            tryAwaitRelease()
                            animJob.cancel()
                            if (!unlocked) {
                                progress.animateTo(0f, tween(180))
                            }
                        }
                    }
                )
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                if (progress.value > 0.01f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 4.5.dp.toPx()
                        drawCircle(
                            color = NamoboColors.TealTint,
                            style = Stroke(width = stroke)
                        )
                        drawArc(
                            color = NamoboColors.Teal,
                            startAngle = -90f,
                            sweepAngle = 360f * progress.value,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                }
                KolamLoopIcon(size = 32.dp, cornerRadius = 8.dp)
            }
            Text(
                text = "NaMoBo",
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = NamoboColors.TealDeep
            )
        }
    }
}
