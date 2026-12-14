package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BlendyCatalog
import com.example.data.FlavourId
import com.example.data.FlavourSpec
import com.example.data.LoadedSheet
import com.example.data.SpriteSheetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ActiveTransition(
    val id: Long,
    val fromIndex: Int,
    val toIndex: Int,
    val direction: Int // +1 forward (right-to-left wipe), -1 backward (left-to-right wipe)
)

sealed interface BlendyModal {
    data class Shop(val flavour: FlavourSpec) : BlendyModal
    data object Cart : BlendyModal
    data object Register : BlendyModal
}

data class BlendyUiState(
    val flavours: List<FlavourSpec> = BlendyCatalog.flavours,
    val currentIndex: Int = 0,
    val activeTransition: ActiveTransition? = null,
    val sheets: Map<FlavourId, LoadedSheet> = emptyMap(),
    val loadingFlavourIds: Set<FlavourId> = BlendyCatalog.flavours.map { it.id }.toSet(),
    val failedFlavourIds: Set<FlavourId> = emptySet(),
    val lastInteractionElapsedMs: Long = 0L,
    val activeModal: BlendyModal? = null,
    val cartQuantities: Map<FlavourId, Int> = emptyMap(),
    val registeredMemberName: String? = null,
    val snackbarMessage: String? = null
) {
    /** Index that drives the active tab highlight & gliding underline immediately on transition start. */
    val highlightedTabIndex: Int
        get() = activeTransition?.toIndex ?: currentIndex

    val currentFlavour: FlavourSpec
        get() = flavours[currentIndex]

    val totalCartItems: Int
        get() = cartQuantities.values.sum()

    val cartTotalPrice: Int
        get() = cartQuantities.entries.sumOf { (id, qty) ->
            val spec = flavours.first { it.id == id }
            qty * spec.priceSingle
        }
}

class BlendyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SpriteSheetRepository(application)
    private var nextTransitionId = 1L

    private val _uiState = MutableStateFlow(BlendyUiState())
    val uiState: StateFlow<BlendyUiState> = _uiState.asStateFlow()

    init {
        loadAllSheets()
    }

    fun loadAllSheets() {
        BlendyCatalog.flavours.forEach { flavour ->
            loadSingleSheet(flavour)
        }
    }

    fun retryFailedSheets() {
        val failed = _uiState.value.failedFlavourIds
        BlendyCatalog.flavours
            .filter { it.id in failed }
            .forEach { loadSingleSheet(it) }
    }

    private fun loadSingleSheet(flavour: FlavourSpec) {
        viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    loadingFlavourIds = state.loadingFlavourIds + flavour.id,
                    failedFlavourIds = state.failedFlavourIds - flavour.id
                )
            }
            val result = repository.loadSheet(flavour)
            result.fold(
                onSuccess = { loaded ->
                    _uiState.update { state ->
                        state.copy(
                            sheets = state.sheets + (flavour.id to loaded),
                            loadingFlavourIds = state.loadingFlavourIds - flavour.id,
                            failedFlavourIds = state.failedFlavourIds - flavour.id
                        )
                    }
                },
                onFailure = {
                    _uiState.update { state ->
                        state.copy(
                            loadingFlavourIds = state.loadingFlavourIds - flavour.id,
                            failedFlavourIds = state.failedFlavourIds + flavour.id
                        )
                    }
                }
            )
        }
    }

    fun goNext(isUserAction: Boolean, reduceMotion: Boolean) {
        val state = _uiState.value
        if (state.activeTransition != null) return
        val nextIndex = (state.currentIndex + 1) % state.flavours.size
        startTransition(nextIndex, direction = +1, isUserAction = isUserAction, reduceMotion = reduceMotion)
    }

    fun goPrevious(isUserAction: Boolean, reduceMotion: Boolean) {
        val state = _uiState.value
        if (state.activeTransition != null) return
        val prevIndex = (state.currentIndex - 1 + state.flavours.size) % state.flavours.size
        startTransition(prevIndex, direction = -1, isUserAction = isUserAction, reduceMotion = reduceMotion)
    }

    fun selectTab(targetIndex: Int, reduceMotion: Boolean) {
        val state = _uiState.value
        if (state.activeTransition != null) return
        if (targetIndex == state.currentIndex || targetIndex !in state.flavours.indices) {
            markInteraction()
            return
        }
        val dir = if (targetIndex > state.currentIndex) +1 else -1
        startTransition(targetIndex, direction = dir, isUserAction = true, reduceMotion = reduceMotion)
    }

    private fun startTransition(
        targetIndex: Int,
        direction: Int,
        isUserAction: Boolean,
        reduceMotion: Boolean
    ) {
        val now = SystemClock.elapsedRealtime()
        _uiState.update { state ->
            if (state.activeTransition != null) return@update state
            val updatedInteraction = if (isUserAction) now else state.lastInteractionElapsedMs
            if (reduceMotion) {
                state.copy(
                    currentIndex = targetIndex,
                    activeTransition = null,
                    lastInteractionElapsedMs = updatedInteraction
                )
            } else {
                state.copy(
                    activeTransition = ActiveTransition(
                        id = nextTransitionId++,
                        fromIndex = state.currentIndex,
                        toIndex = targetIndex,
                        direction = direction
                    ),
                    lastInteractionElapsedMs = updatedInteraction
                )
            }
        }
    }

    fun onTransitionFinished(transitionId: Long) {
        _uiState.update { state ->
            val active = state.activeTransition
            if (active != null && active.id == transitionId) {
                state.copy(
                    currentIndex = active.toIndex,
                    activeTransition = null
                )
            } else {
                state
            }
        }
    }

    fun markInteraction() {
        val now = SystemClock.elapsedRealtime()
        _uiState.update { it.copy(lastInteractionElapsedMs = now) }
    }

    fun openShop() {
        markInteraction()
        val state = _uiState.value
        val activeFlavour = state.flavours[state.highlightedTabIndex]
        _uiState.update { it.copy(activeModal = BlendyModal.Shop(activeFlavour)) }
    }

    fun openCart() {
        markInteraction()
        _uiState.update { it.copy(activeModal = BlendyModal.Cart) }
    }

    fun openRegister() {
        markInteraction()
        _uiState.update { it.copy(activeModal = BlendyModal.Register) }
    }

    fun dismissModal() {
        markInteraction()
        _uiState.update { it.copy(activeModal = null) }
    }

    fun addToCart(flavour: FlavourSpec, quantity: Int, feedbackText: String) {
        markInteraction()
        _uiState.update { state ->
            val currentQty = state.cartQuantities[flavour.id] ?: 0
            state.copy(
                cartQuantities = state.cartQuantities + (flavour.id to (currentQty + quantity)),
                activeModal = null,
                snackbarMessage = feedbackText
            )
        }
    }

    fun updateCartQuantity(flavourId: FlavourId, delta: Int) {
        markInteraction()
        _uiState.update { state ->
            val nextQty = (state.cartQuantities[flavourId] ?: 0) + delta
            val nextMap = if (nextQty <= 0) {
                state.cartQuantities - flavourId
            } else {
                state.cartQuantities + (flavourId to nextQty)
            }
            state.copy(cartQuantities = nextMap)
        }
    }

    fun checkout(successMessage: String) {
        markInteraction()
        _uiState.update { state ->
            state.copy(
                cartQuantities = emptyMap(),
                activeModal = null,
                snackbarMessage = successMessage
            )
        }
    }

    fun registerMember(name: String, welcomeMessage: String) {
        markInteraction()
        _uiState.update { state ->
            state.copy(
                registeredMemberName = name.trim(),
                activeModal = null,
                snackbarMessage = welcomeMessage
            )
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
