package com.example.ui.stage

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlavourJuicePalette
import com.example.data.FlavourSpec
import com.example.data.FruitPieceSpec
import com.example.data.LoadedSheet
import com.example.data.SpriteBox
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin

private val SliceEaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SliceEaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

private const val AUTO_SLICE_CYCLE_MS = 5200f
private const val SLICE_ACTIVE_WINDOW_MS = 1850f
private const val PIECE_STAGGER_MS = 1040f

/**
 * Computes the normalized slice phase (0f..1f) for a given fruit piece at [clockMs],
 * blending the continuous slow-motion showcase loop with any user-triggered slice burst.
 */
private fun computeSlicePhase(
    pieceIndex: Int,
    clockMs: Long,
    manualTriggerMs: Long?,
    reduceMotion: Boolean
): Float {
    if (reduceMotion) return -1f

    // Manual tap or "Creamy Cut" burst overrides the ambient loop cleanly
    if (manualTriggerMs != null) {
        val elapsedManual = (clockMs - manualTriggerMs).toFloat()
        if (elapsedManual in 0f..SLICE_ACTIVE_WINDOW_MS) {
            return (elapsedManual / SLICE_ACTIVE_WINDOW_MS).coerceIn(0f, 1f)
        }
    }

    // Continuous staggered cinematic loop across the 5 hero fruits
    val loopTime = ((clockMs.toFloat() + pieceIndex * PIECE_STAGGER_MS) % AUTO_SLICE_CYCLE_MS)
    return if (loopTime <= SLICE_ACTIVE_WINDOW_MS) {
        (loopTime / SLICE_ACTIVE_WINDOW_MS).coerceIn(0f, 1f)
    } else {
        -1f
    }
}

/**
 * Draws the lush back creamy smoothie swirl cresting behind the bottle.
 */
@Composable
fun BottleCreamyBackSplash(
    flavour: FlavourSpec,
    metrics: StageMetrics,
    clockMsProvider: () -> Long,
    burstTimestampMsProvider: () -> Long,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val bottleBox = flavour.items[0]
    val bottleW = flavour.bottle.w
    val bottleH = bottleBox.height * (bottleW / bottleBox.width.toFloat())
    val palette = flavour.juicePalette

    Canvas(modifier = modifier.fillMaxSize()) {
        val u = metrics.uPx
        val cx = (flavour.bottle.x + bottleW * 0.5f) * u
        val cy = (flavour.bottle.y + bottleH * 0.56f) * u
        val radiusX = bottleW * 0.64f * u
        val radiusY = bottleH * 0.24f * u

        val t = if (reduceMotion) 0.4f else clockMsProvider() / 1000f
        val burstBoost = computeBurstIntensity(clockMsProvider(), burstTimestampMsProvider(), reduceMotion)

        val waveShiftA = sin(t * 1.45f) * 16f * u
        val waveShiftB = cos(t * 1.15f) * 14f * u
        val surgeScale = 1f + burstBoost * 0.14f

        // Soft studio photography halo behind the bottle so silhouette & green leaves pop cleanly
        val haloRadius = bottleW * 0.92f * u * (1f + burstBoost * 0.08f)
        drawCircle(
            brush = Brush.radialGradient(
                colorStops = arrayOf(
                    0.0f to palette.creamHighlight.copy(alpha = 0.30f + burstBoost * 0.12f),
                    0.48f to palette.creamRibbon.copy(alpha = 0.14f + burstBoost * 0.06f),
                    1.0f to Color.Transparent
                ),
                center = Offset(cx, cy - 28f * u),
                radius = haloRadius
            ),
            radius = haloRadius,
            center = Offset(cx, cy - 28f * u)
        )

        // Subtle drifting bokeh mist particles for flagship beverage commercial atmosphere
        for (b in 0 until 6) {
            val phase = t * (0.28f + b * 0.05f) + b * 1.1f
            val bx = cx + sin(phase) * bottleW * (0.55f + (b % 3) * 0.22f) * u
            val by = cy - 90f * u + cos(phase * 0.85f) * bottleH * 0.26f * u
            val br = (14f + (b % 3) * 10f) * u
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        palette.creamHighlight.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = Offset(bx, by),
                    radius = br
                ),
                radius = br,
                center = Offset(bx, by)
            )
        }

        // Flowing back juice wave cresting behind bottle midsection
        val backPath = Path().apply {
            val leftX = cx - radiusX * 1.08f * surgeScale
            val rightX = cx + radiusX * 1.08f * surgeScale
            val topY = cy - radiusY * 0.65f
            moveTo(leftX, cy + 28f * u + waveShiftB * 0.4f)
            cubicTo(
                cx - radiusX * 0.62f, topY - 46f * u * surgeScale + waveShiftA,
                cx + radiusX * 0.52f, topY - 22f * u * surgeScale - waveShiftB,
                rightX, cy - 12f * u + waveShiftA * 0.5f
            )
            cubicTo(
                cx + radiusX * 0.82f, cy + 56f * u + waveShiftB * 0.6f,
                cx - radiusX * 0.48f, cy + 72f * u - waveShiftA * 0.4f,
                leftX, cy + 28f * u + waveShiftB * 0.4f
            )
            close()
        }

        drawPath(
            path = backPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.juiceBright.copy(alpha = 0.55f),
                    palette.creamRibbon.copy(alpha = 0.80f),
                    palette.juicePrimary.copy(alpha = 0.48f)
                ),
                start = Offset(cx - radiusX, cy - radiusY),
                end = Offset(cx + radiusX, cy + radiusY)
            )
        )

        // Orbiting slow-motion creamy droplets behind bottle shoulders
        val dropletCount = 7
        for (i in 0 until dropletCount) {
            val angle = t * (0.42f + (i % 3) * 0.11f) + i * (2f * PI.toFloat() / dropletCount)
            val orbitX = cx + cos(angle) * (bottleW * (0.56f + (i % 2) * 0.12f) * u * surgeScale)
            val orbitY = cy - 42f * u + sin(angle * 1.3f) * (bottleH * 0.16f * u)
            val r = (5.5f + (i % 3) * 3.2f) * u * (1f + burstBoost * 0.25f)
            drawGlossyDroplet(
                center = Offset(orbitX, orbitY),
                radius = r,
                fillColor = if (i % 2 == 0) palette.creamRibbon.copy(alpha = 0.88f) else palette.juiceBright.copy(alpha = 0.78f),
                highlightColor = palette.creamHighlight
            )
        }
    }
}

/**
 * Draws the creamy juice swirl ribbons, viscous sliding drips, and studio liquid sheen
 * directly across the smoothie bottle surface.
 */
@Composable
fun BottleCreamyFrontOverlay(
    flavour: FlavourSpec,
    metrics: StageMetrics,
    clockMsProvider: () -> Long,
    burstTimestampMsProvider: () -> Long,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val bottleBox = flavour.items[0]
    val bottleW = flavour.bottle.w
    val bottleH = bottleBox.height * (bottleW / bottleBox.width.toFloat())
    val palette = flavour.juicePalette

    Canvas(modifier = modifier.fillMaxSize()) {
        val u = metrics.uPx
        val bx = flavour.bottle.x * u
        val by = flavour.bottle.y * u
        val bw = bottleW * u
        val bh = bottleH * u
        val cx = bx + bw * 0.5f

        val clockMs = if (reduceMotion) 600L else clockMsProvider()
        val t = clockMs / 1000f
        val burstBoost = computeBurstIntensity(clockMs, burstTimestampMsProvider(), reduceMotion)

        // 1. Primary creamy smoothie ribbon sweeping smoothly across the front of the bottle
        val ribbonY = by + bh * 0.63f
        val undulateA = sin(t * 1.8f) * 14f * u
        val undulateB = cos(t * 1.4f + 0.9f) * 12f * u
        val ribbonLift = burstBoost * 18f * u

        val outerRibbon = Path().apply {
            val startX = bx + bw * 0.08f
            val endX = bx + bw * 0.94f
            moveTo(startX, ribbonY + 26f * u + undulateA * 0.45f)
            cubicTo(
                bx + bw * 0.32f, ribbonY - 24f * u - ribbonLift + undulateB,
                bx + bw * 0.68f, ribbonY + 34f * u + undulateA,
                endX, ribbonY - 28f * u - ribbonLift + undulateB * 0.5f
            )
            cubicTo(
                bx + bw * 0.74f, ribbonY + 62f * u + undulateA * 0.6f,
                bx + bw * 0.34f, ribbonY + 18f * u + undulateB * 0.5f,
                startX, ribbonY + 52f * u + undulateA * 0.35f
            )
            close()
        }

        drawPath(
            path = outerRibbon,
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.juicePrimary.copy(alpha = 0.78f),
                    palette.juiceBright.copy(alpha = 0.86f),
                    palette.creamRibbon.copy(alpha = 0.92f)
                ),
                start = Offset(bx, ribbonY - 30f * u),
                end = Offset(bx + bw, ribbonY + 60f * u)
            )
        )

        // Velvety white-tinted cream core ribbon nested inside the juice wave
        val innerCreamStroke = Path().apply {
            moveTo(bx + bw * 0.14f, ribbonY + 34f * u + undulateA * 0.4f)
            cubicTo(
                bx + bw * 0.36f, ribbonY - 8f * u - ribbonLift * 0.8f + undulateB * 0.85f,
                bx + bw * 0.66f, ribbonY + 42f * u + undulateA * 0.85f,
                bx + bw * 0.90f, ribbonY - 14f * u - ribbonLift * 0.7f + undulateB * 0.5f
            )
        }
        drawPath(
            path = innerCreamStroke,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    palette.creamRibbon.copy(alpha = 0.15f),
                    palette.creamRibbon.copy(alpha = 0.92f),
                    palette.creamHighlight.copy(alpha = 0.95f),
                    palette.creamRibbon.copy(alpha = 0.25f)
                ),
                startX = bx + bw * 0.12f,
                endX = bx + bw * 0.92f
            ),
            style = Stroke(
                width = (14f + burstBoost * 5f) * u,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Crisp liquid specular streak tracing the top crest of the cream ribbon
        drawPath(
            path = innerCreamStroke,
            color = palette.creamHighlight.copy(alpha = 0.72f),
            style = Stroke(
                width = 3.5f * u,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // 2. Viscous creamy juice drips sliding down the bottle shoulder & glass wall
        val dripSpecs = listOf(
            Triple(0.32f, 0.39f, 0.00f),
            Triple(0.47f, 0.36f, 0.33f),
            Triple(0.64f, 0.40f, 0.61f),
            Triple(0.55f, 0.45f, 0.18f),
            Triple(0.39f, 0.48f, 0.78f)
        )
        dripSpecs.forEachIndexed { idx, (xFrac, startYFrac, phaseOffset) ->
            val progress = if (reduceMotion) {
                0.45f
            } else {
                ((t * 0.22f + phaseOffset) % 1f)
            }
            val dripAlpha = when {
                progress < 0.12f -> progress / 0.12f
                progress > 0.82f -> (1f - progress) / 0.18f
                else -> 1f
            }.coerceIn(0f, 1f)

            val dripX = bx + bw * xFrac
            val dripTopY = by + bh * startYFrac
            val dripLength = (24f + SliceEaseInOut.transform(progress) * 96f) * u
            val dripTipY = dripTopY + dripLength
            val dripColor = if (idx % 2 == 0) palette.creamRibbon else palette.juiceBright

            // Viscous trail
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        dripColor.copy(alpha = 0f),
                        dripColor.copy(alpha = 0.72f * dripAlpha),
                        dripColor.copy(alpha = 0.92f * dripAlpha)
                    ),
                    startY = dripTopY,
                    endY = dripTipY
                ),
                start = Offset(dripX, dripTopY),
                end = Offset(dripX, dripTipY),
                strokeWidth = (4.8f + (idx % 2) * 1.4f) * u,
                cap = StrokeCap.Round
            )
            // Rounded glossy bead at drip tip
            drawGlossyDroplet(
                center = Offset(dripX, dripTipY),
                radius = (5.8f + (idx % 2) * 1.6f) * u,
                fillColor = dripColor.copy(alpha = 0.94f * dripAlpha),
                highlightColor = palette.creamHighlight.copy(alpha = dripAlpha)
            )
        }

        // 3. Soft sweeping studio sheen gliding across bottle body (slow-motion video lighting)
        val sheenPhase = if (reduceMotion) 0.35f else ((t * 0.26f) % 1f)
        val sheenX = bx + bw * (0.24f + sheenPhase * 0.52f)
        val sheenAlpha = sin(sheenPhase * PI.toFloat()).coerceIn(0f, 1f) * 0.22f
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.creamHighlight.copy(alpha = sheenAlpha),
                    palette.creamHighlight.copy(alpha = sheenAlpha * 0.6f),
                    Color.Transparent
                ),
                startY = by + bh * 0.34f,
                endY = by + bh * 0.88f
            ),
            start = Offset(sheenX, by + bh * 0.34f),
            end = Offset(sheenX - 10f * u, by + bh * 0.88f),
            strokeWidth = 22f * u,
            cap = StrokeCap.Round
        )

        // 4. Fresh splash crest droplets popping off the ribbon on burst or ambient rhythm
        val popCount = 6
        for (i in 0 until popCount) {
            val localP = if (reduceMotion) 0.5f else ((t * 0.58f + i * 0.17f) % 1f)
            val arcFade = sin(localP * PI.toFloat()).coerceIn(0f, 1f)
            val side = if (i % 2 == 0) -1f else 1f
            val px = cx + side * (bw * (0.22f + localP * 0.32f + (i % 3) * 0.05f))
            val py = ribbonY - sin(localP * PI.toFloat()) * (58f + (i % 3) * 20f) * u + localP * 24f * u
            val r = (4.2f + (i % 3) * 2.2f) * u * (0.65f + 0.55f * arcFade) * (1f + burstBoost * 0.35f)
            drawGlossyDroplet(
                center = Offset(px, py),
                radius = r,
                fillColor = if (i % 2 == 0) palette.juiceBright.copy(alpha = 0.88f * arcFade)
                else palette.creamRibbon.copy(alpha = 0.92f * arcFade),
                highlightColor = palette.creamHighlight.copy(alpha = arcFade)
            )
        }
    }
}

/**
 * Layer 4 unified stage canvas that renders the 5 sharp floating fruit pieces:
 * - Each piece slices cleanly into TWO real sprite halves along a diagonal cut plane,
 * - Emits a luminous curved blade-slice flash on impact,
 * - Launches glossy creamy juice ribbons, droplets, and tiny fruit seeds arcing directly onto the bottle,
 * - Supports tap-to-slice on any fruit piece!
 */
@Composable
fun SlicedFruitsAndJuiceLayer(
    flavour: FlavourSpec,
    sharpFruits: List<FruitPieceSpec>,
    sheet: LoadedSheet?,
    metrics: StageMetrics,
    clockMsProvider: () -> Long,
    pieceTriggersProvider: () -> Map<String, Long>,
    reduceMotion: Boolean,
    onFruitTapped: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val bottleBox = flavour.items[0]
    val bottleW = flavour.bottle.w
    val bottleH = bottleBox.height * (bottleW / bottleBox.width.toFloat())
    val bottleCenterDesignX = flavour.bottle.x + bottleW * 0.5f
    val bottleTargetDesignY = flavour.bottle.y + bottleH * 0.58f
    val palette = flavour.juicePalette

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val u = metrics.uPx
            val clockMs = clockMsProvider()
            val triggers = pieceTriggersProvider()
            val bottleTarget = Offset(bottleCenterDesignX * u, bottleTargetDesignY * u)

            sharpFruits.forEachIndexed { index, piece ->
                val cropBox = flavour.items[piece.itemIndex]
                val pieceWDesign = piece.w
                val pieceHDesign = cropBox.height * (pieceWDesign / cropBox.width.toFloat())
                val wPx = pieceWDesign * u
                val hPx = pieceHDesign * u

                // Idle bobbing wave (matches Section 6 exactly)
                val bobOffsetY: Float
                val bobRotDelta: Float
                if (reduceMotion) {
                    bobOffsetY = 0f
                    bobRotDelta = 0f
                } else {
                    val halfPeriod = piece.bobDurationMs.toFloat()
                    val fullCycle = halfPeriod * 2f
                    val elapsed = (clockMs + piece.bobDelayOffsetMs) % fullCycle
                    val leg = if (elapsed < halfPeriod) elapsed / halfPeriod else (fullCycle - elapsed) / halfPeriod
                    val wave = SliceEaseInOut.transform(leg.coerceIn(0f, 1f)) * 2f - 1f
                    bobOffsetY = wave * 7f * u
                    bobRotDelta = wave * 3f
                }

                val cx = (piece.x + pieceWDesign * 0.5f) * u
                val cy = (piece.y + pieceHDesign * 0.5f) * u + bobOffsetY
                val fruitCenter = Offset(cx, cy)

                // Slice phase (0..1 while slicing, -1 while peacefully bobbing)
                val slicePhase = computeSlicePhase(
                    pieceIndex = index,
                    clockMs = clockMs,
                    manualTriggerMs = triggers[piece.id],
                    reduceMotion = reduceMotion
                )

                // Separation curve: snappy split out -> slow-motion hover -> smooth rejoin
                val splitAmount = if (slicePhase < 0f) {
                    0f
                } else {
                    when {
                        slicePhase < 0.24f -> SliceEaseOut.transform(slicePhase / 0.24f)
                        slicePhase < 0.66f -> 1f - ((slicePhase - 0.24f) / 0.42f) * 0.12f
                        else -> (1f - SliceEaseInOut.transform((slicePhase - 0.66f) / 0.34f)) * 0.88f
                    }.coerceIn(0f, 1f)
                }

                // Cut angle tilts gracefully toward the bottle
                val isOnLeft = cx < bottleTarget.x
                val cutAngleDeg = if (isOnLeft) -30f + (index % 2) * 14f else 30f - (index % 2) * 14f
                val cutAngleRad = cutAngleDeg * (PI.toFloat() / 180f)

                // 1. Draw juice splash arc from sliced fruit onto the bottle (behind the splitting halves)
                if (slicePhase in 0.05f..0.96f) {
                    val splashT = ((slicePhase - 0.05f) / 0.91f).coerceIn(0f, 1f)
                    drawFruitToBottleJuiceSplash(
                        origin = fruitCenter,
                        bottleTarget = Offset(
                            x = bottleTarget.x + (if (isOnLeft) -bottleW * 0.24f else bottleW * 0.24f) * u,
                            y = bottleTarget.y + ((index - 2) * 32f) * u
                        ),
                        progress = splashT,
                        u = u,
                        seedHash = index * 37 + 11,
                        palette = palette
                    )
                }

                // 2. Draw the real fruit sprite (whole or cleanly sliced into two diagonal halves!)
                if (sheet != null) {
                    withTransform({
                        translate(left = cx, top = cy)
                        if (piece.mirrorX) {
                            scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero)
                        }
                        rotate(degrees = piece.baseRotationDeg + bobRotDelta, pivot = Offset.Zero)
                    }) {
                        if (splitAmount <= 0.005f) {
                            drawCroppedSpriteCentered(sheet, cropBox, wPx, hPx)
                        } else {
                            drawSlicedSpriteHalves(
                                sheet = sheet,
                                cropBox = cropBox,
                                wPx = wPx,
                                hPx = hPx,
                                cutAngleRad = cutAngleRad,
                                splitAmount = splitAmount,
                                palette = palette,
                                u = u
                            )
                        }

                        // 3. Crisp luminous blade-slice flash sweeping across the fruit cut plane
                        if (slicePhase in 0.0f..0.26f) {
                            val slashT = (slicePhase / 0.26f).coerceIn(0f, 1f)
                            drawBladeSliceFlash(
                                wPx = wPx,
                                hPx = hPx,
                                cutAngleRad = cutAngleRad,
                                progress = slashT,
                                palette = palette,
                                u = u
                            )
                        }
                    }
                }
            }
        }

        // Invisible accessible 48dp+ tap targets on each floating fruit piece for tap-to-slice!
        sharpFruits.forEach { piece ->
            val cropBox = flavour.items[piece.itemIndex]
            val pieceW = piece.w
            val pieceH = cropBox.height * (pieceW / cropBox.width.toFloat())
            val sliceDesc = stringResource(R.string.cd_slice_fruit, flavour.name)
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (piece.x * metrics.uPx).roundToInt(),
                            y = (piece.y * metrics.uPx).roundToInt()
                        )
                    }
                    .size(
                        width = (pieceW * metrics.uDp).dp,
                        height = (pieceH * metrics.uDp).dp
                    )
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onFruitTapped(piece.id) }
                    )
                    .semantics { contentDescription = sliceDesc }
                    .testTag("fruit_slice_target_${piece.id}")
            )
        }
    }
}

private fun DrawScope.drawSlicedSpriteHalves(
    sheet: LoadedSheet,
    cropBox: SpriteBox,
    wPx: Float,
    hPx: Float,
    cutAngleRad: Float,
    splitAmount: Float,
    palette: FlavourJuicePalette,
    u: Float
) {
    val tx = cos(cutAngleRad)
    val ty = sin(cutAngleRad)
    val nx = -ty
    val ny = tx
    val extent = max(wPx, hPx) * 1.45f

    val sepDist = splitAmount * (17f * u + wPx * 0.06f)
    val sepRot = splitAmount * 11f

    // Upper-left half polygon
    val pathA = Path().apply {
        moveTo(-tx * extent, -ty * extent)
        lineTo(tx * extent, ty * extent)
        lineTo(tx * extent - nx * extent, ty * extent - ny * extent)
        lineTo(-tx * extent - nx * extent, -ty * extent - ny * extent)
        close()
    }

    // Lower-right half polygon
    val pathB = Path().apply {
        moveTo(-tx * extent, -ty * extent)
        lineTo(tx * extent, ty * extent)
        lineTo(tx * extent + nx * extent, ty * extent + ny * extent)
        lineTo(-tx * extent + nx * extent, -ty * extent + ny * extent)
        close()
    }

    // Juicy glowing cut-seam mist between the separating halves
    val seamLength = max(wPx, hPx) * 0.42f
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                palette.juiceBright.copy(alpha = 0.72f * splitAmount),
                palette.creamRibbon.copy(alpha = 0.85f * splitAmount),
                Color.Transparent
            ),
            start = Offset(-tx * seamLength, -ty * seamLength),
            end = Offset(tx * seamLength, ty * seamLength)
        ),
        start = Offset(-tx * seamLength, -ty * seamLength),
        end = Offset(tx * seamLength, ty * seamLength),
        strokeWidth = (10f * splitAmount + 2f) * u,
        cap = StrokeCap.Round
    )

    // Half A
    withTransform({
        translate(left = -nx * sepDist, top = -ny * sepDist)
        rotate(degrees = -sepRot, pivot = Offset.Zero)
    }) {
        clipPath(pathA) {
            drawCroppedSpriteCentered(sheet, cropBox, wPx, hPx)
        }
    }

    // Half B
    withTransform({
        translate(left = nx * sepDist, top = ny * sepDist)
        rotate(degrees = sepRot, pivot = Offset.Zero)
    }) {
        clipPath(pathB) {
            drawCroppedSpriteCentered(sheet, cropBox, wPx, hPx)
        }
    }
}

private fun DrawScope.drawBladeSliceFlash(
    wPx: Float,
    hPx: Float,
    cutAngleRad: Float,
    progress: Float,
    palette: FlavourJuicePalette,
    u: Float
) {
    val tx = cos(cutAngleRad)
    val ty = sin(cutAngleRad)
    val fullLen = max(wPx, hPx) * 0.92f
    val head = (-0.5f + SliceEaseOut.transform(progress) * 1.15f) * fullLen
    val tail = (head - fullLen * (0.48f * (1f - progress * 0.65f))).coerceAtLeast(-fullLen * 0.62f)
    val alpha = sin(progress * PI.toFloat()).coerceIn(0f, 1f)

    val start = Offset(tx * tail, ty * tail)
    val end = Offset(tx * head, ty * head)

    // Outer flavour-tinted light glow
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                palette.juiceBright.copy(alpha = 0.55f * alpha),
                palette.creamHighlight.copy(alpha = 0.95f * alpha)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = 10f * u * (0.5f + 0.5f * alpha),
        cap = StrokeCap.Round
    )

    // Crisp white razor glint core
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.Transparent,
                Color.White.copy(alpha = 0.95f * alpha)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = 3.2f * u,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawFruitToBottleJuiceSplash(
    origin: Offset,
    bottleTarget: Offset,
    progress: Float,
    u: Float,
    seedHash: Int,
    palette: FlavourJuicePalette
) {
    // Parabolic high-arc control point arching above the straight line between fruit & bottle
    val midX = (origin.x + bottleTarget.x) * 0.5f
    val arcLift = (95f + (seedHash % 4) * 24f) * u
    val control = Offset(midX, minOf(origin.y, bottleTarget.y) - arcLift)

    // Stream head races from fruit to bottle; tail follows smoothly behind
    val headT = SliceEaseOut.transform((progress * 1.38f).coerceIn(0f, 1f))
    val tailT = SliceEaseInOut.transform(((progress - 0.18f) / 0.82f).coerceIn(0f, 1f))
    val streamFade = when {
        progress < 0.12f -> progress / 0.12f
        progress > 0.78f -> (1f - progress) / 0.22f
        else -> 1f
    }.coerceIn(0f, 1f)

    if (headT > tailT + 0.02f && streamFade > 0.01f) {
        val juiceArcPath = buildSubBezierPath(origin, control, bottleTarget, tailT, headT, steps = 16)
        // Rich fruit juice liquid stream
        drawPath(
            path = juiceArcPath,
            brush = Brush.linearGradient(
                colors = listOf(
                    palette.juiceBright.copy(alpha = 0.86f * streamFade),
                    palette.juicePrimary.copy(alpha = 0.90f * streamFade),
                    palette.creamRibbon.copy(alpha = 0.92f * streamFade)
                ),
                start = origin,
                end = bottleTarget
            ),
            style = Stroke(
                width = (10.5f * streamFade + 2.5f) * u,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        // Glossy creamy highlight filament riding inside the juice ribbon
        drawPath(
            path = juiceArcPath,
            color = palette.creamHighlight.copy(alpha = 0.78f * streamFade),
            style = Stroke(
                width = 3.2f * u * streamFade,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }

    // 10 glossy flying juice droplets + creamy beads bursting around the cut and arcing to bottle
    val dropletCount = 10
    for (i in 0 until dropletCount) {
        val delay = (i % 5) * 0.055f
        val localT = ((progress - delay) / (1f - delay)).coerceIn(0f, 1f)
        if (localT <= 0f || localT >= 1f) continue

        val alpha = sin(localT * PI.toFloat()).coerceIn(0f, 1f)
        val spreadX = (((seedHash + i * 29) % 100) / 100f - 0.5f) * 86f * u
        val spreadY = (((seedHash + i * 47) % 100) / 100f - 0.5f) * 74f * u
        val customControl = Offset(control.x + spreadX, control.y + spreadY)
        val customEnd = Offset(bottleTarget.x + spreadX * 0.55f, bottleTarget.y + spreadY * 0.5f)

        val pos = evalQuadBezier(origin, customControl, customEnd, SliceEaseOut.transform(localT))
        val radius = (4.0f + (i % 4) * 2.1f) * u * (0.55f + 0.55f * alpha)
        val dropletColor = when (i % 3) {
            0 -> palette.juiceBright
            1 -> palette.creamRibbon
            else -> palette.juicePrimary
        }

        drawGlossyDroplet(
            center = pos,
            radius = radius,
            fillColor = dropletColor.copy(alpha = 0.92f * alpha),
            highlightColor = palette.creamHighlight.copy(alpha = alpha)
        )

        // Optional tiny fruit seeds (kiwi / strawberry / berry specks)
        val seedColor = palette.seedColor
        if (seedColor != null && i % 3 == 0) {
            drawCircle(
                color = seedColor.copy(alpha = 0.78f * alpha),
                radius = 2.0f * u,
                center = Offset(pos.x + 2.5f * u, pos.y + 1.5f * u)
            )
        }
    }

    // Splash impact crown right where the juice stream lands on the bottle
    if (progress in 0.42f..0.95f) {
        val impactT = ((progress - 0.42f) / 0.53f).coerceIn(0f, 1f)
        val impactAlpha = (1f - impactT) * sin(impactT * PI.toFloat()).coerceIn(0f, 1f)
        val ringRadius = (10f + impactT * 36f) * u
        drawCircle(
            color = palette.creamRibbon.copy(alpha = 0.72f * impactAlpha),
            radius = ringRadius,
            center = bottleTarget,
            style = Stroke(width = 4.2f * u * (1f - impactT * 0.5f))
        )
        drawCircle(
            color = palette.juiceBright.copy(alpha = 0.55f * impactAlpha),
            radius = ringRadius * 0.65f,
            center = bottleTarget
        )
    }
}

private fun DrawScope.drawCroppedSpriteCentered(
    sheet: LoadedSheet,
    cropBox: SpriteBox,
    wPx: Float,
    hPx: Float
) {
    val srcX = (cropBox.x * sheet.scaleX).roundToInt().coerceIn(0, sheet.pixelWidth - 1)
    val srcY = (cropBox.y * sheet.scaleY).roundToInt().coerceIn(0, sheet.pixelHeight - 1)
    val srcW = (cropBox.width * sheet.scaleX).roundToInt().coerceIn(1, sheet.pixelWidth - srcX)
    val srcH = (cropBox.height * sheet.scaleY).roundToInt().coerceIn(1, sheet.pixelHeight - srcY)
    val dstW = wPx.roundToInt().coerceAtLeast(1)
    val dstH = hPx.roundToInt().coerceAtLeast(1)

    drawImage(
        image = sheet.imageBitmap,
        srcOffset = IntOffset(srcX, srcY),
        srcSize = IntSize(srcW, srcH),
        dstOffset = IntOffset((-wPx * 0.5f).roundToInt(), (-hPx * 0.5f).roundToInt()),
        dstSize = IntSize(dstW, dstH),
        filterQuality = FilterQuality.High
    )
}

private fun DrawScope.drawGlossyDroplet(
    center: Offset,
    radius: Float,
    fillColor: Color,
    highlightColor: Color
) {
    if (radius <= 0.5f) return
    drawCircle(
        color = fillColor,
        radius = radius,
        center = center
    )
    drawCircle(
        color = highlightColor.copy(alpha = highlightColor.alpha * 0.85f),
        radius = radius * 0.34f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )
}

private fun evalQuadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val inv = 1f - t
    return Offset(
        x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x,
        y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
    )
}

private fun buildSubBezierPath(
    p0: Offset,
    p1: Offset,
    p2: Offset,
    startT: Float,
    endT: Float,
    steps: Int
): Path {
    val path = Path()
    for (s in 0..steps) {
        val frac = s / steps.toFloat()
        val t = startT + (endT - startT) * frac
        val pt = evalQuadBezier(p0, p1, p2, t)
        if (s == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
    }
    return path
}

private fun computeBurstIntensity(
    clockMs: Long,
    burstTimestampMs: Long,
    reduceMotion: Boolean
): Float {
    if (reduceMotion || burstTimestampMs < 0L) return 0f
    val elapsed = (clockMs - burstTimestampMs).toFloat()
    if (elapsed < 0f || elapsed > 2000f) return 0f
    return sin((elapsed / 2000f) * PI.toFloat()).coerceIn(0f, 1f)
}
