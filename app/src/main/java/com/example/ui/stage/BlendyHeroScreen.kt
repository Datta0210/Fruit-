package com.example.ui.stage

import android.os.SystemClock
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.data.FlavourId
import com.example.ui.BlendyViewModel
import com.example.ui.modals.BlendyModalHost
import com.example.ui.motion.BlendyMotion
import com.example.ui.motion.LayerOffsetsPx
import com.example.ui.motion.WipeClipShape
import com.example.ui.theme.BerryBackdrop
import com.example.ui.theme.BlendyInk
import com.example.ui.theme.PureWhite
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun BlendyHeroScreen(
    viewModel: BlendyViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val reduceMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        scale == 0f
    }

    val poppinsBold = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.poppins_bold) }.getOrNull()
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(state.snackbarMessage) {
        val msg = state.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    // Track visibility / resumed state for autoplay & bobbing loop
    var isResumed by remember { mutableStateOf(true) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            isResumed = true
            try {
                kotlinx.coroutines.awaitCancellation()
            } finally {
                isResumed = false
            }
        }
    }

    // Shared idle-bobbing & fruit-slicing clock driven by withFrameNanos (zero recompositions)
    var bobClockMs by remember { mutableLongStateOf(0L) }
    var pieceSliceTriggers by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    var bottleBurstTimestampMs by remember { mutableLongStateOf(-1L) }
    var autoplayUserPaused by remember { mutableStateOf(false) }

    val triggerSingleFruitSlice: (String) -> Unit = { pieceId ->
        pieceSliceTriggers = pieceSliceTriggers + (pieceId to bobClockMs)
        bottleBurstTimestampMs = bobClockMs
        viewModel.markInteraction()
    }

    val triggerCreamyCascade: () -> Unit = {
        val activeFlavour = state.flavours[state.highlightedTabIndex]
        val sharpPieces = activeFlavour.fruits.filter { !it.isCorner }
        val cascadeMap = sharpPieces.mapIndexed { idx, piece ->
            piece.id to (bobClockMs + idx * 140L)
        }.toMap()
        pieceSliceTriggers = pieceSliceTriggers + cascadeMap
        bottleBurstTimestampMs = bobClockMs
        viewModel.markInteraction()
    }

    // Trigger a fresh creamy splash wave whenever a new flavour arrives
    LaunchedEffect(state.currentIndex) {
        bottleBurstTimestampMs = bobClockMs
    }

    LaunchedEffect(reduceMotion, isResumed) {
        if (reduceMotion || !isResumed) return@LaunchedEffect
        var lastFrameNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dtMs = ((now - lastFrameNanos) / 1_000_000L).coerceIn(0L, 64L)
            lastFrameNanos = now
            bobClockMs += dtMs
        }
    }

    // Opening sequence (Section 8): triggers as soon as Berry sheet is ready, with a 3s failsafe
    val openingSlideProgress = remember { Animatable(if (reduceMotion) 1f else 0f) }
    var openingTriggered by remember { mutableStateOf(reduceMotion) }
    var openingFinished by remember { mutableStateOf(reduceMotion) }
    val berryReady = FlavourId.BERRY in state.sheets

    LaunchedEffect(berryReady, reduceMotion) {
        if (reduceMotion) {
            openingTriggered = true
            openingFinished = true
            openingSlideProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (berryReady && !openingTriggered) {
            openingTriggered = true
        }
    }

    // Failsafe so the hero always reveals within 3s even on slow/offline networks
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) return@LaunchedEffect
        delay(900L)
        if (!openingTriggered) {
            openingTriggered = true
        }
        delay(BlendyMotion.OPENING_FAILSAFE_MS - 900L)
        openingTriggered = true
        openingSlideProgress.snapTo(1f)
        openingFinished = true
    }

    LaunchedEffect(openingTriggered, reduceMotion) {
        if (!openingTriggered || reduceMotion) return@LaunchedEffect
        openingSlideProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = BlendyMotion.OPENING_SLIDE_DURATION_MS,
                easing = BlendyMotion.OpeningEasing
            )
        )
        openingFinished = true
    }

    // Active 970 ms panel-wipe transition clock
    val transition = state.activeTransition
    var transitionT by remember(transition?.id) { mutableFloatStateOf(0f) }

    LaunchedEffect(transition?.id) {
        val active = transition ?: return@LaunchedEffect
        transitionT = 0f
        val startNanos = withFrameNanos { it }
        while (true) {
            val nowNanos = withFrameNanos { it }
            val elapsedMs = (nowNanos - startNanos) / 1_000_000f
            val t = elapsedMs / BlendyMotion.TRANSITION_DURATION_MS.toFloat()
            transitionT = t
            if (t >= 1f && BlendyMotion.incomingProgress(t) >= 1f) {
                viewModel.onTransitionFinished(active.id)
                break
            }
        }
    }

    // Autoplay: every 2600 ms when visible, not user-paused, no modal open, no transition running, and 6 s idle
    LaunchedEffect(isResumed, openingFinished, state.activeModal, reduceMotion, autoplayUserPaused) {
        if (!isResumed || !openingFinished || state.activeModal != null || autoplayUserPaused) {
            return@LaunchedEffect
        }
        while (true) {
            delay(BlendyMotion.AUTOPLAY_INTERVAL_MS)
            val snapshot = viewModel.uiState.value
            val now = SystemClock.elapsedRealtime()
            val interactionPaused = snapshot.lastInteractionElapsedMs > 0L &&
                (now - snapshot.lastInteractionElapsedMs) < BlendyMotion.INTERACTION_PAUSE_MS
            if (!interactionPaused && snapshot.activeTransition == null && snapshot.activeModal == null) {
                viewModel.goNext(isUserAction = false, reduceMotion = reduceMotion)
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val swipeThresholdPx = with(density) { 45.dp.toPx() }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BerryBackdrop)
            .focusRequester(focusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && state.activeModal == null) {
                    when (event.key) {
                        Key.DirectionLeft -> {
                            viewModel.goPrevious(isUserAction = true, reduceMotion = reduceMotion)
                            true
                        }
                        Key.DirectionRight -> {
                            viewModel.goNext(isUserAction = true, reduceMotion = reduceMotion)
                            true
                        }
                        else -> false
                    }
                } else {
                    false
                }
            }
            .pointerInput(reduceMotion) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    val startY = down.position.y
                    var lastX = startX
                    var lastY = startY
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        lastX = change.position.x
                        lastY = change.position.y
                        if (!change.pressed) break
                    }
                    val dx = lastX - startX
                    val dy = lastY - startY
                    if (abs(dx) > swipeThresholdPx && abs(dx) > abs(dy)) {
                        if (dx < 0f) {
                            viewModel.goNext(isUserAction = true, reduceMotion = reduceMotion)
                        } else {
                            viewModel.goPrevious(isUserAction = true, reduceMotion = reduceMotion)
                        }
                    }
                }
            }
            .testTag("blendy_stage")
    ) {
        val viewportWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewportHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val metrics = remember(viewportWidthPx, viewportHeightPx, density.density) {
            StageMetrics.calculate(viewportWidthPx, viewportHeightPx, density.density)
        }

        // Stacked slides:
        // At rest: only current slide is visible at zIndex 2.
        // During transition A -> B: B sits underneath at zIndex 1 with parallax arrival; A sits on top at zIndex 2 with clip-path wipe & drift.
        if (transition != null) {
            val incomingFlavour = state.flavours[transition.toIndex]
            val outgoingFlavour = state.flavours[transition.fromIndex]

            FlavourSlide(
                flavour = incomingFlavour,
                sheet = state.sheets[incomingFlavour.id],
                metrics = metrics,
                poppinsBold = poppinsBold,
                layerOffsetsProvider = {
                    val k = BlendyMotion.incomingProgress(transitionT)
                    LayerOffsetsPx.parallax(
                        progress = k,
                        direction = transition.direction,
                        frameWidthPx = metrics.frameWidthPx
                    )
                },
                bobClockMsProvider = { bobClockMs },
                reduceMotion = reduceMotion,
                clipShapeProvider = null,
                pieceTriggersProvider = { pieceSliceTriggers },
                burstTimestampMsProvider = { bottleBurstTimestampMs },
                onFruitTapped = triggerSingleFruitSlice,
                modifier = Modifier.zIndex(1f)
            )

            FlavourSlide(
                flavour = outgoingFlavour,
                sheet = state.sheets[outgoingFlavour.id],
                metrics = metrics,
                poppinsBold = poppinsBold,
                layerOffsetsProvider = {
                    val c = BlendyMotion.cover(transitionT)
                    val driftX = -transition.direction * c * BlendyMotion.OUTGOING_DRIFT_FACTOR * metrics.frameWidthPx
                    LayerOffsetsPx.uniform(driftX)
                },
                bobClockMsProvider = { bobClockMs },
                reduceMotion = reduceMotion,
                clipShapeProvider = {
                    WipeClipShape(
                        coverage = BlendyMotion.cover(transitionT),
                        forward = transition.direction > 0
                    )
                },
                pieceTriggersProvider = { pieceSliceTriggers },
                burstTimestampMsProvider = { bottleBurstTimestampMs },
                modifier = Modifier.zIndex(2f)
            )
        } else {
            val activeFlavour = state.currentFlavour
            FlavourSlide(
                flavour = activeFlavour,
                sheet = state.sheets[activeFlavour.id],
                metrics = metrics,
                poppinsBold = poppinsBold,
                layerOffsetsProvider = {
                    if (!openingFinished && state.currentIndex == 0 && !reduceMotion) {
                        LayerOffsetsPx.parallax(
                            progress = openingSlideProgress.value,
                            direction = +1,
                            frameWidthPx = metrics.frameWidthPx
                        )
                    } else {
                        LayerOffsetsPx.Zero
                    }
                },
                bobClockMsProvider = { bobClockMs },
                reduceMotion = reduceMotion,
                clipShapeProvider = null,
                pieceTriggersProvider = { pieceSliceTriggers },
                burstTimestampMsProvider = { bottleBurstTimestampMs },
                onFruitTapped = triggerSingleFruitSlice,
                onBottleTapped = { viewModel.openShop() },
                modifier = Modifier.zIndex(2f)
            )
        }

        // Fixed navigation & bottom controls layer (zIndex 10)
        BlendyOverlayUi(
            flavours = state.flavours,
            activeTabIndex = state.highlightedTabIndex,
            cartCount = state.totalCartItems,
            registeredMemberName = state.registeredMemberName,
            metrics = metrics,
            revealStarted = openingTriggered,
            reduceMotion = reduceMotion,
            onLogoClick = { viewModel.selectTab(0, reduceMotion) },
            onTabClick = { index -> viewModel.selectTab(index, reduceMotion) },
            onCartClick = { viewModel.openCart() },
            onRegisterClick = { viewModel.openRegister() },
            onShopNowClick = { viewModel.openShop() },
            onCreamyCutClick = triggerCreamyCascade,
            isAutoplayPaused = autoplayUserPaused,
            onToggleAutoplay = {
                autoplayUserPaused = !autoplayUserPaused
                viewModel.markInteraction()
            },
            onPreviousClick = { viewModel.goPrevious(isUserAction = true, reduceMotion = reduceMotion) },
            onNextClick = { viewModel.goNext(isUserAction = true, reduceMotion = reduceMotion) },
            modifier = Modifier.zIndex(10f)
        )

        // Subtle frosted loading pill while the active flavour sprite sheet downloads
        val activeLoading = state.currentFlavour.id in state.loadingFlavourIds &&
            state.currentFlavour.id !in state.sheets
        if (activeLoading) {
            Surface(
                color = PureWhite.copy(alpha = 0.24f),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(11f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(
                        color = PureWhite,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.loading_smoothie, state.currentFlavour.name),
                        color = PureWhite
                    )
                }
            }
        }

        // Subtle network retry pill if active flavour sheet failed to load
        val activeFailed = state.currentFlavour.id in state.failedFlavourIds
        if (activeFailed) {
            FilledTonalButton(
                onClick = { viewModel.retryFailedSheets() },
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = PureWhite.copy(alpha = 0.92f),
                    contentColor = BlendyInk
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .zIndex(12f)
                    .testTag("retry_sheets_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_retry_load),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.action_retry))
                }
            }
        }

        // Subtle floating confirmation toast above bottom controls
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 84.dp, start = 24.dp, end = 24.dp)
                .zIndex(15f)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = BlendyInk.copy(alpha = 0.92f),
                contentColor = PureWhite,
                shape = RoundedCornerShape(16.dp)
            )
        }
    }

    // Interactive bottom sheets for SHOP NOW, Cart, and Register
    BlendyModalHost(
        state = state,
        onDismiss = { viewModel.dismissModal() },
        onAddToCart = { flavour, qty, feedback -> viewModel.addToCart(flavour, qty, feedback) },
        onUpdateCartQty = { id, delta -> viewModel.updateCartQuantity(id, delta) },
        onCheckout = { msg -> viewModel.checkout(msg) },
        onRegister = { name, msg -> viewModel.registerMember(name, msg) }
    )
}
