package com.example.ui.stage

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.R
import com.example.data.FlavourSpec
import com.example.ui.motion.BlendyMotion
import com.example.ui.theme.Baloo2FontFamily
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.PureWhite
import com.example.ui.theme.UiTextShadowColor
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

private data class TabBounds(val leftPx: Float, val widthPx: Float)

@Composable
fun BlendyOverlayUi(
    flavours: List<FlavourSpec>,
    activeTabIndex: Int,
    cartCount: Int,
    registeredMemberName: String?,
    metrics: StageMetrics,
    revealStarted: Boolean,
    reduceMotion: Boolean,
    onLogoClick: () -> Unit,
    onTabClick: (Int) -> Unit,
    onCartClick: () -> Unit,
    onRegisterClick: () -> Unit,
    onShopNowClick: () -> Unit,
    onCreamyCutClick: () -> Unit,
    isAutoplayPaused: Boolean,
    onToggleAutoplay: () -> Unit,
    onPreviousClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textShadow = remember(density.density) {
        Shadow(
            color = UiTextShadowColor,
            offset = Offset(0f, 1f * density.density),
            blurRadius = 6f * density.density
        )
    }

    // Opening rise progress (0 -> 1) for each UI element with exact Section 8 stagger delays
    val logoReveal = rememberRevealProgress(revealStarted, BlendyMotion.DELAY_LOGO_MS, reduceMotion)
    val tabsReveal = rememberRevealProgress(revealStarted, BlendyMotion.DELAY_TABS_MS, reduceMotion)
    val accountReveal = rememberRevealProgress(revealStarted, BlendyMotion.DELAY_ACCOUNT_MS, reduceMotion)
    val prevReveal = rememberRevealProgress(revealStarted, BlendyMotion.DELAY_PREV_ARROW_MS, reduceMotion)
    val shopReveal = rememberRevealProgress(revealStarted, BlendyMotion.DELAY_SHOP_NOW_MS, reduceMotion)
    val nextReveal = rememberRevealProgress(revealStarted, BlendyMotion.DELAY_NEXT_ARROW_MS, reduceMotion)

    val risePx = with(density) { 14.dp.toPx() }
    val n = metrics.nDp

    // Safe area insets: respect status bar / cutout on top and navigation bars on bottom
    val topInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
    val bottomInsets = WindowInsets.navigationBars

    Box(modifier = modifier.fillMaxSize()) {
        // TOP HEADER AREA
        if (metrics.isMobile) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(topInsets)
            ) {
                // Row 1: Logo on left, Cart | Register on right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp)
                        .height(40.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BrandLogo(
                        fontSizeDp = 34f,
                        shadow = textShadow,
                        revealProgress = logoReveal,
                        risePx = risePx,
                        onClick = onLogoClick
                    )

                    AccountLinks(
                        fontSizeDp = 15f,
                        gapDp = 10f,
                        cartCount = cartCount,
                        registeredMemberName = registeredMemberName,
                        shadow = textShadow,
                        revealProgress = accountReveal,
                        risePx = risePx,
                        onCartClick = onCartClick,
                        onRegisterClick = onRegisterClick
                    )
                }

                // Row 2: Flavour tabs centered below header
                val mobileTabGap = if (metrics.viewportWidthDp < 375f) 14f else 22f
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    FlavourTabRow(
                        flavours = flavours,
                        activeTabIndex = activeTabIndex,
                        fontSizeDp = 15f,
                        gapDp = mobileTabGap,
                        verticalPadDp = 6f,
                        underlineGapDp = 2f,
                        shadow = textShadow,
                        revealProgress = tabsReveal,
                        risePx = risePx,
                        reduceMotion = reduceMotion,
                        onTabClick = onTabClick
                    )
                }
            }
        } else {
            // Desktop & short landscape single-row header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(topInsets)
                    .padding(
                        start = (50f * n).dp,
                        end = (50f * n).dp,
                        top = (26f * n).dp
                    )
                    .height((50f * n).coerceAtLeast(36f).dp)
            ) {
                BrandLogo(
                    fontSizeDp = 51f * n,
                    shadow = textShadow,
                    revealProgress = logoReveal,
                    risePx = risePx,
                    onClick = onLogoClick,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                FlavourTabRow(
                    flavours = flavours,
                    activeTabIndex = activeTabIndex,
                    fontSizeDp = 21f * n,
                    gapDp = 88f * n,
                    verticalPadDp = 6f * n,
                    underlineGapDp = 2f * n,
                    shadow = textShadow,
                    revealProgress = tabsReveal,
                    risePx = risePx,
                    reduceMotion = reduceMotion,
                    onTabClick = onTabClick,
                    modifier = Modifier.align(Alignment.Center)
                )

                AccountLinks(
                    fontSizeDp = 21f * n,
                    gapDp = 22f * n,
                    cartCount = cartCount,
                    registeredMemberName = registeredMemberName,
                    shadow = textShadow,
                    revealProgress = accountReveal,
                    risePx = risePx,
                    onCartClick = onCartClick,
                    onRegisterClick = onRegisterClick,
                    modifier = Modifier.align(Alignment.CenterEnd)
                )
            }
        }

        // BOTTOM CONTROLS AREA
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(bottomInsets)
        ) {
            val arrowSideInset = if (metrics.isMobile) 8.dp else (36f * n).dp
            val arrowBottomInset = if (metrics.isMobile) 12.dp else (30f * n).dp
            val arrowButtonSize = if (metrics.isMobile) 48.dp else max(52f * n, 48f).dp
            val arrowIconSize = if (metrics.isMobile) 24.dp else (28f * n).dp

            val shopBottomInset = if (metrics.isMobile) 22.dp else (36f * n).dp
            val shopFontSizeDp = if (metrics.isMobile) 15f else 21f * n
            val shopPadV = if (metrics.isMobile) 10.dp else (10f * n).dp
            val shopPadH = if (metrics.isMobile) 16.dp else (16f * n).dp

            // Previous arrow (bottom-left)
            SlideArrowButton(
                isNext = false,
                buttonSize = arrowButtonSize,
                iconSize = arrowIconSize,
                contentDesc = stringResource(R.string.cd_previous_flavour),
                revealProgress = prevReveal,
                risePx = risePx,
                onClick = onPreviousClick,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = arrowSideInset, bottom = arrowBottomInset)
                    .testTag("previous_flavour_button")
            )

            // Subtle frosted SLICE & POUR + autoplay pause/resume controls right above SHOP NOW
            val activeFlavour = flavours[activeTabIndex.coerceIn(flavours.indices)]
            val pillBottomInset = if (metrics.isMobile) 76.dp else (92f * n).dp
            val pillFontSizeSp = with(density) { (if (metrics.isMobile) 12f else 13f * n.coerceAtLeast(0.8f)).dp.toSp() }
            val creamyCutDesc = stringResource(R.string.cd_creamy_reel)
            val autoplayDesc = stringResource(
                if (isAutoplayPaused) R.string.cd_resume_autoplay else R.string.cd_pause_autoplay
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = pillBottomInset)
                    .graphicsLayer {
                        alpha = shopReveal
                        translationY = (1f - shopReveal) * risePx
                    },
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(50))
                        .background(PureWhite.copy(alpha = 0.22f))
                        .border(
                            width = 1.dp,
                            color = PureWhite.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(50)
                        )
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = PureWhite.copy(alpha = 0.35f)),
                            onClick = onCreamyCutClick
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .semantics { contentDescription = creamyCutDesc }
                        .testTag("creamy_cut_button"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(activeFlavour.juicePalette.juiceBright)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.creamy_reel_burst),
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = pillFontSizeSp,
                            letterSpacing = 0.14.em,
                            color = PureWhite,
                            shadow = textShadow
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(PureWhite.copy(alpha = 0.22f))
                        .border(
                            width = 1.dp,
                            color = PureWhite.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable(
                            role = Role.Button,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = PureWhite.copy(alpha = 0.35f)),
                            onClick = onToggleAutoplay
                        )
                        .semantics { contentDescription = autoplayDesc }
                        .testTag("autoplay_toggle_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isAutoplayPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        tint = PureWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // SHOP NOW (bottom-center)
            val shopFontSp = with(density) { shopFontSizeDp.dp.toSp() }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = shopBottomInset)
                    .graphicsLayer {
                        alpha = shopReveal
                        translationY = (1f - shopReveal) * risePx
                    }
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(
                        role = Role.Button,
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(color = PureWhite.copy(alpha = 0.35f)),
                        onClick = onShopNowClick
                    )
                    .padding(horizontal = shopPadH, vertical = shopPadV)
                    .testTag("shop_now_button"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.cta_shop_now),
                    style = TextStyle(
                        fontFamily = PoppinsFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = shopFontSp,
                        letterSpacing = 0.2.em,
                        color = PureWhite,
                        shadow = textShadow
                    ),
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Next arrow (bottom-right)
            SlideArrowButton(
                isNext = true,
                buttonSize = arrowButtonSize,
                iconSize = arrowIconSize,
                contentDesc = stringResource(R.string.cd_next_flavour),
                revealProgress = nextReveal,
                risePx = risePx,
                onClick = onNextClick,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = arrowSideInset, bottom = arrowBottomInset)
                    .testTag("next_flavour_button")
            )
        }
    }
}

@Composable
private fun rememberRevealProgress(
    revealStarted: Boolean,
    delayMs: Long,
    reduceMotion: Boolean
): Float {
    val anim = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(revealStarted, reduceMotion) {
        if (reduceMotion) {
            anim.snapTo(1f)
        } else if (revealStarted) {
            delay(delayMs)
            anim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = BlendyMotion.OPENING_UI_DURATION_MS,
                    easing = BlendyMotion.OpeningEasing
                )
            )
        }
    }
    return anim.value
}

@Composable
private fun BrandLogo(
    fontSizeDp: Float,
    shadow: Shadow,
    revealProgress: Float,
    risePx: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { fontSizeDp.dp.toSp() }
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = revealProgress
                translationY = (1f - revealProgress) * risePx
            }
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = PureWhite.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .testTag("blendy_logo_button"),
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            text = stringResource(R.string.brand_logo),
            style = TextStyle(
                fontFamily = Baloo2FontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp,
                letterSpacing = (-0.02).em,
                color = PureWhite,
                shadow = shadow
            ),
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FlavourTabRow(
    flavours: List<FlavourSpec>,
    activeTabIndex: Int,
    fontSizeDp: Float,
    gapDp: Float,
    verticalPadDp: Float,
    underlineGapDp: Float,
    shadow: Shadow,
    revealProgress: Float,
    risePx: Float,
    reduceMotion: Boolean,
    onTabClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { fontSizeDp.dp.toSp() }
    val tabBounds = remember { mutableStateMapOf<Int, TabBounds>() }

    val activeBounds = tabBounds[activeTabIndex]
    val underlineSpec = if (reduceMotion) {
        snap<Float>()
    } else {
        tween<Float>(
            durationMillis = BlendyMotion.UNDERLINE_DURATION_MS,
            easing = BlendyMotion.UnderlineEasing
        )
    }

    val animatedLeftPx by animateFloatAsState(
        targetValue = activeBounds?.leftPx ?: 0f,
        animationSpec = underlineSpec,
        label = "tabUnderlineLeft"
    )
    val animatedWidthPx by animateFloatAsState(
        targetValue = activeBounds?.widthPx ?: 0f,
        animationSpec = underlineSpec,
        label = "tabUnderlineWidth"
    )

    Box(
        modifier = modifier.graphicsLayer {
            alpha = revealProgress
            translationY = (1f - revealProgress) * risePx
        }
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            flavours.forEachIndexed { index, flavour ->
                val isSelected = index == activeTabIndex
                Box(
                    modifier = Modifier
                        .onGloballyPositioned { coords ->
                            tabBounds[index] = TabBounds(
                                leftPx = coords.positionInParent().x,
                                widthPx = coords.size.width.toFloat()
                            )
                        }
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(
                            role = Role.Tab,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = PureWhite.copy(alpha = 0.25f)),
                            onClick = { onTabClick(index) }
                        )
                        .padding(vertical = verticalPadDp.dp)
                        .semantics { selected = isSelected }
                        .testTag("flavour_tab_${flavour.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = flavour.name,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = fontSizeSp,
                            color = PureWhite,
                            shadow = shadow
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Visible
                    )
                }
            }
        }

        // Gliding 2px/2dp white underline positioned 2n below the tab row
        if (activeBounds != null && animatedWidthPx > 0f) {
            val widthDp = with(density) { animatedWidthPx.toDp() }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset {
                        IntOffset(
                            x = animatedLeftPx.roundToInt(),
                            y = with(density) { underlineGapDp.dp.roundToPx() }
                        )
                    }
                    .width(widthDp)
                    .height(2.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(PureWhite)
            )
        }
    }
}

@Composable
private fun AccountLinks(
    fontSizeDp: Float,
    gapDp: Float,
    cartCount: Int,
    registeredMemberName: String?,
    shadow: Shadow,
    revealProgress: Float,
    risePx: Float,
    onCartClick: () -> Unit,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val fontSizeSp = with(density) { fontSizeDp.dp.toSp() }
    val textStyle = TextStyle(
        fontFamily = PoppinsFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = fontSizeSp,
        color = PureWhite,
        shadow = shadow
    )

    val cartLabel = if (cartCount > 0) {
        "${stringResource(R.string.nav_cart)} ($cartCount)"
    } else {
        stringResource(R.string.nav_cart)
    }
    val registerLabel = registeredMemberName?.split(" ")?.firstOrNull()
        ?: stringResource(R.string.nav_register)

    Row(
        modifier = modifier.graphicsLayer {
            alpha = revealProgress
            translationY = (1f - revealProgress) * risePx
        },
        horizontalArrangement = Arrangement.spacedBy(gapDp.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = PureWhite.copy(alpha = 0.25f)),
                    onClick = onCartClick
                )
                .testTag("nav_cart_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(text = cartLabel, style = textStyle, maxLines = 1, softWrap = false)
        }

        Text(
            text = stringResource(R.string.nav_separator),
            style = textStyle.copy(color = PureWhite.copy(alpha = 0.9f)),
            maxLines = 1,
            softWrap = false
        )

        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(
                    role = Role.Button,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = ripple(color = PureWhite.copy(alpha = 0.25f)),
                    onClick = onRegisterClick
                )
                .testTag("nav_register_button"),
            contentAlignment = Alignment.Center
        ) {
            Text(text = registerLabel, style = textStyle, maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun SlideArrowButton(
    isNext: Boolean,
    buttonSize: Dp,
    iconSize: Dp,
    contentDesc: String,
    revealProgress: Float,
    risePx: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .graphicsLayer {
                alpha = revealProgress
                translationY = (1f - revealProgress) * risePx
            }
            .size(buttonSize)
            .clip(RoundedCornerShape(percent = 50))
            .clickable(
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = PureWhite.copy(alpha = 0.35f)),
                onClick = onClick
            )
            .semantics { contentDescription = contentDesc },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(iconSize)) {
            val sx = size.width / 28f
            val sy = size.height / 28f
            val stroke = Stroke(
                width = 2f * sx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val path = Path().apply {
                if (isNext) {
                    // M4 14h20 M16 6l8 8-8 8
                    moveTo(4f * sx, 14f * sy)
                    lineTo(24f * sx, 14f * sy)
                    moveTo(16f * sx, 6f * sy)
                    lineTo(24f * sx, 14f * sy)
                    lineTo(16f * sx, 22f * sy)
                } else {
                    // M24 14H4 M12 6l-8 8 8 8
                    moveTo(24f * sx, 14f * sy)
                    lineTo(4f * sx, 14f * sy)
                    moveTo(12f * sx, 6f * sy)
                    lineTo(4f * sx, 14f * sy)
                    lineTo(12f * sx, 22f * sy)
                }
            }
            // Subtle shadow stroke matching UI text shadow
            drawPath(
                path = path,
                color = UiTextShadowColor,
                style = Stroke(
                    width = 3.2f * sx,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )
            drawPath(
                path = path,
                color = PureWhite,
                style = stroke
            )
        }
    }
}
