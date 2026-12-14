package com.example.ui.stage

import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.BlendyCatalog
import com.example.data.FlavourSpec
import com.example.data.FruitPieceSpec
import com.example.data.LoadedSheet
import com.example.data.SpriteBox
import com.example.ui.motion.LayerOffsetsPx
import com.example.ui.theme.FloorShadowCenter
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

private val CssEaseInOut = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)

@Composable
fun FlavourSlide(
    flavour: FlavourSpec,
    sheet: LoadedSheet?,
    metrics: StageMetrics,
    poppinsBold: Typeface?,
    layerOffsetsProvider: () -> LayerOffsetsPx,
    bobClockMsProvider: () -> Long,
    reduceMotion: Boolean,
    clipShapeProvider: (() -> Shape)? = null,
    pieceTriggersProvider: () -> Map<String, Long> = { emptyMap() },
    burstTimestampMsProvider: () -> Long = { -1L },
    onFruitTapped: (String) -> Unit = {},
    onBottleTapped: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val wordLayout = remember(flavour.name, metrics.isMobile, metrics.viewportWidthDp, metrics.uDp, poppinsBold) {
        FlavourWordCalculator.compute(flavour.name, metrics, poppinsBold)
    }

    val sharpFruits = remember(flavour.id) { flavour.fruits.filter { !it.isCorner } }
    val cornerFruits = remember(flavour.id) { flavour.fruits.filter { it.isCorner } }

    val frameWidthDp = (BlendyCatalog.DESIGN_WIDTH * metrics.uDp).dp
    val frameHeightDp = (BlendyCatalog.DESIGN_HEIGHT * metrics.uDp).dp

    val containerModifier = modifier
        .fillMaxSize()
        .let { base ->
            if (clipShapeProvider != null) {
                base.graphicsLayer {
                    clip = true
                    shape = clipShapeProvider()
                }
            } else {
                base
            }
        }
        .background(flavour.backdropColor)
        .semantics { contentDescription = "${flavour.name} smoothie" }

    Box(modifier = containerModifier) {
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = metrics.frameLeftPx.roundToInt(),
                        y = metrics.frameTopPx.roundToInt()
                    )
                }
                .size(width = frameWidthDp, height = frameHeightDp)
        ) {
            // Layer 1: Giant white flavour word (bottom layer)
            FlavourWordLayer(
                word = flavour.name,
                wordLayout = wordLayout,
                metrics = metrics,
                poppinsBold = poppinsBold,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = layerOffsetsProvider().word }
            )

            // Layer 2: Floor shadows (4 ellipses shared across all slides)
            FloorShadowsLayer(
                metrics = metrics,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = layerOffsetsProvider().shadow }
            )

            // Layer 3: Centered smoothie bottle with creamy juice swirl back & front overlays
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = layerOffsetsProvider().bottle }
            ) {
                BottleCreamyBackSplash(
                    flavour = flavour,
                    metrics = metrics,
                    clockMsProvider = bobClockMsProvider,
                    burstTimestampMsProvider = burstTimestampMsProvider,
                    reduceMotion = reduceMotion
                )

                val bottleBox = flavour.items[0]
                val bottleW = flavour.bottle.w
                val bottleH = bottleBox.height * (bottleW / bottleBox.width.toFloat())
                SpriteCropCanvas(
                    sheet = sheet,
                    cropBox = bottleBox,
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (flavour.bottle.x * metrics.uPx).roundToInt(),
                                y = (flavour.bottle.y * metrics.uPx).roundToInt()
                            )
                        }
                        .size(
                            width = (bottleW * metrics.uDp).dp,
                            height = (bottleH * metrics.uDp).dp
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onBottleTapped
                        )
                )

                BottleCreamyFrontOverlay(
                    flavour = flavour,
                    metrics = metrics,
                    clockMsProvider = bobClockMsProvider,
                    burstTimestampMsProvider = burstTimestampMsProvider,
                    reduceMotion = reduceMotion
                )
            }

            // Layer 4: 5 sharp floating fruit pieces that slice with creamy juice pouring onto the bottle
            SlicedFruitsAndJuiceLayer(
                flavour = flavour,
                sharpFruits = sharpFruits,
                sheet = sheet,
                metrics = metrics,
                clockMsProvider = bobClockMsProvider,
                pieceTriggersProvider = pieceTriggersProvider,
                reduceMotion = reduceMotion,
                onFruitTapped = onFruitTapped,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = layerOffsetsProvider().fruit }
            )

            // Layer 5: 2 large blurred corner fruit pieces (filter blur 9u)
            val cornerBlurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(
                    radius = (9f * metrics.uDp).dp,
                    edgeTreatment = BlurredEdgeTreatment.Unbounded
                )
            } else {
                Modifier
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { translationX = layerOffsetsProvider().corner }
                    .then(cornerBlurModifier)
            ) {
                cornerFruits.forEach { piece ->
                    FruitPieceView(
                        piece = piece,
                        cropBox = flavour.items[piece.itemIndex],
                        sheet = sheet,
                        metrics = metrics,
                        bobClockMsProvider = bobClockMsProvider,
                        reduceMotion = reduceMotion,
                        alphaOverride = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) 0.82f else 1f
                    )
                }
            }
        }
    }
}

@Composable
private fun FlavourWordLayer(
    word: String,
    wordLayout: FlavourWordLayout,
    metrics: StageMetrics,
    poppinsBold: Typeface?,
    modifier: Modifier = Modifier
) {
    val textPaint = remember(wordLayout, metrics.uPx, poppinsBold) {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = PureWhite.toArgb()
            typeface = poppinsBold ?: Typeface.DEFAULT_BOLD
            textSize = wordLayout.fontSizeDesign * metrics.uPx
            letterSpacing = wordLayout.letterSpacingEm
            textAlign = Paint.Align.LEFT
        }
    }
    val textBounds = remember(word, textPaint) {
        Rect().also { textPaint.getTextBounds(word, 0, word.length, it) }
    }

    Canvas(modifier = modifier) {
        val visualCenterOffset = (textBounds.left + textBounds.right) / 2f
        val drawX = size.width / 2f - visualCenterOffset
        val baselineY = wordLayout.baselineDesignY * metrics.uPx
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawText(word, drawX, baselineY, textPaint)
        }
    }
}

@Composable
private fun FloorShadowsLayer(
    metrics: StageMetrics,
    modifier: Modifier = Modifier
) {
    val shadowBlurModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(
            radius = (4f * metrics.uDp).dp,
            edgeTreatment = BlurredEdgeTreatment.Unbounded
        )
    } else {
        Modifier
    }

    Canvas(modifier = modifier.then(shadowBlurModifier)) {
        BlendyCatalog.floorShadows.forEach { shadow ->
            val cx = shadow.cx * metrics.uPx
            val cy = shadow.cy * metrics.uPx
            val rx = (shadow.w / 2f) * metrics.uPx
            val ry = (shadow.h / 2f) * metrics.uPx
            if (rx > 0f && ry > 0f) {
                // Draw an elliptical closest-side radial gradient by scaling a circle brush
                scale(scaleX = 1f, scaleY = ry / rx, pivot = Offset(cx, cy)) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to FloorShadowCenter,
                                0.45f to FloorShadowCenter.copy(alpha = 0.14f),
                                0.80f to FloorShadowCenter.copy(alpha = 0.04f),
                                1.0f to Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = rx
                        ),
                        radius = rx,
                        center = Offset(cx, cy)
                    )
                }
            }
        }
    }
}

@Composable
private fun FruitPieceView(
    piece: FruitPieceSpec,
    cropBox: SpriteBox,
    sheet: LoadedSheet?,
    metrics: StageMetrics,
    bobClockMsProvider: () -> Long,
    reduceMotion: Boolean,
    alphaOverride: Float = 1f
) {
    val pieceW = piece.w
    val pieceH = cropBox.height * (pieceW / cropBox.width.toFloat())

    // Outer container handles position, size, and optional horizontal mirror so mirror & rotation never fight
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
            .graphicsLayer {
                scaleX = if (piece.mirrorX) -1f else 1f
                alpha = alphaOverride
            }
    ) {
        // Inner element handles sprite crop + idle bobbing & base rotation
        SpriteCropCanvas(
            sheet = sheet,
            cropBox = cropBox,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (reduceMotion) {
                        translationY = 0f
                        rotationZ = piece.baseRotationDeg
                    } else {
                        val halfPeriod = piece.bobDurationMs.toFloat()
                        val fullCycle = halfPeriod * 2f
                        val elapsed = (bobClockMsProvider() + piece.bobDelayOffsetMs) % fullCycle
                        val leg = if (elapsed < halfPeriod) {
                            elapsed / halfPeriod
                        } else {
                            (fullCycle - elapsed) / halfPeriod
                        }
                        val wave = CssEaseInOut.transform(leg.coerceIn(0f, 1f)) * 2f - 1f
                        translationY = wave * 7f * metrics.uPx
                        rotationZ = piece.baseRotationDeg + wave * 3f
                    }
                }
        )
    }
}

@Composable
private fun SpriteCropCanvas(
    sheet: LoadedSheet?,
    cropBox: SpriteBox,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val loaded = sheet ?: return@Canvas
        val srcX = (cropBox.x * loaded.scaleX).roundToInt().coerceIn(0, loaded.pixelWidth - 1)
        val srcY = (cropBox.y * loaded.scaleY).roundToInt().coerceIn(0, loaded.pixelHeight - 1)
        val srcW = (cropBox.width * loaded.scaleX).roundToInt().coerceIn(1, loaded.pixelWidth - srcX)
        val srcH = (cropBox.height * loaded.scaleY).roundToInt().coerceIn(1, loaded.pixelHeight - srcY)
        val dstW = size.width.roundToInt().coerceAtLeast(1)
        val dstH = size.height.roundToInt().coerceAtLeast(1)

        drawImage(
            image = loaded.imageBitmap,
            srcOffset = IntOffset(srcX, srcY),
            srcSize = IntSize(srcW, srcH),
            dstOffset = IntOffset.Zero,
            dstSize = IntSize(dstW, dstH),
            filterQuality = FilterQuality.High
        )
    }
}
