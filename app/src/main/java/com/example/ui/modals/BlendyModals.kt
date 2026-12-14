package com.example.ui.modals

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlavourId
import com.example.data.FlavourSpec
import com.example.data.LoadedSheet
import com.example.ui.BlendyModal
import com.example.ui.BlendyUiState
import com.example.ui.theme.BlendyInk
import com.example.ui.theme.BlendyInkMuted
import com.example.ui.theme.BlendySheetSurface
import com.example.ui.theme.PureWhite
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BlendyModalHost(
    state: BlendyUiState,
    onDismiss: () -> Unit,
    onAddToCart: (FlavourSpec, Int, String) -> Unit,
    onUpdateCartQty: (FlavourId, Int) -> Unit,
    onCheckout: (String) -> Unit,
    onRegister: (String, String) -> Unit
) {
    val modal = state.activeModal ?: return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BlendySheetSurface,
        contentColor = BlendyInk,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        when (modal) {
            is BlendyModal.Shop -> ShopFlavourSheet(
                flavour = modal.flavour,
                sheet = state.sheets[modal.flavour.id],
                onAddToCart = onAddToCart,
                onDismiss = onDismiss
            )
            BlendyModal.Cart -> CartSheet(
                state = state,
                onUpdateQty = onUpdateCartQty,
                onQuickAddCurrent = { flavour, qty, feedback ->
                    onAddToCart(flavour, qty, feedback)
                },
                onCheckout = onCheckout,
                onDismiss = onDismiss
            )
            BlendyModal.Register -> RegisterSheet(
                accentColor = state.currentFlavour.accentColor,
                onRegister = onRegister,
                onDismiss = onDismiss
            )
        }
    }
}

@Composable
private fun ShopFlavourSheet(
    flavour: FlavourSpec,
    sheet: LoadedSheet?,
    onAddToCart: (FlavourSpec, Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    val addedFeedback = stringResource(R.string.cart_added_feedback, flavour.name)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BottleThumbnail(
                    flavour = flavour,
                    sheet = sheet,
                    modifier = Modifier.size(72.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = "${flavour.name} Smoothie",
                        style = MaterialTheme.typography.headlineMedium,
                        color = BlendyInk
                    )
                    Text(
                        text = "${flavour.calories} kcal • 330 ml",
                        style = MaterialTheme.typography.bodyMedium,
                        color = BlendyInkMuted
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("shop_modal_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = BlendyInkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Nutrition highlight pills
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NutritionPill(
                text = stringResource(R.string.nutrition_calories, flavour.calories),
                tint = flavour.backdropColor
            )
            NutritionPill(
                text = stringResource(R.string.nutrition_vitamin_c, flavour.vitaminCPercent),
                tint = flavour.backdropColor
            )
            NutritionPill(
                text = stringResource(R.string.nutrition_zero_sugar),
                tint = flavour.backdropColor
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = flavour.tastingNote,
            style = MaterialTheme.typography.titleMedium,
            color = BlendyInk
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = flavour.ingredients,
            style = MaterialTheme.typography.bodyLarge,
            color = BlendyInkMuted
        )

        Spacer(modifier = Modifier.height(22.dp))

        Button(
            onClick = { onAddToCart(flavour, 6, addedFeedback) },
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("shop_add_pack_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = flavour.accentColor,
                contentColor = PureWhite
            )
        ) {
            Text(
                text = stringResource(R.string.shop_size_pack),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.width(10.dp))
            Surface(
                color = PureWhite.copy(alpha = 0.22f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.pack_savings_badge),
                    style = MaterialTheme.typography.labelLarge,
                    color = PureWhite,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = { onAddToCart(flavour, 1, addedFeedback) },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("shop_add_single_button"),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(
                text = stringResource(R.string.shop_size_single),
                style = MaterialTheme.typography.labelLarge,
                color = BlendyInk
            )
        }
    }
}

@Composable
private fun NutritionPill(
    text: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = tint.copy(alpha = 0.34f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = BlendyInk,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun CartSheet(
    state: BlendyUiState,
    onUpdateQty: (FlavourId, Int) -> Unit,
    onQuickAddCurrent: (FlavourSpec, Int, String) -> Unit,
    onCheckout: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val checkoutSuccess = stringResource(R.string.cart_checkout_success)
    val currentFlavour = state.currentFlavour
    val addedFeedback = stringResource(R.string.cart_added_feedback, currentFlavour.name)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.cart_title),
                style = MaterialTheme.typography.headlineMedium,
                color = BlendyInk
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cart_modal_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = BlendyInkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (state.cartQuantities.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = currentFlavour.backdropColor.copy(alpha = 0.25f)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ShoppingBag,
                        contentDescription = null,
                        tint = currentFlavour.accentColor,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.cart_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = BlendyInk
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onQuickAddCurrent(currentFlavour, 6, addedFeedback) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = currentFlavour.accentColor,
                            contentColor = PureWhite
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("cart_quick_add_button")
                    ) {
                        Text(
                            text = stringResource(R.string.cart_add_pack, currentFlavour.name),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        } else {
            state.cartQuantities.entries.forEach { (flavourId, qty) ->
                val flavour = state.flavours.first { it.id == flavourId }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottleThumbnail(
                        flavour = flavour,
                        sheet = state.sheets[flavourId],
                        modifier = Modifier.size(52.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${flavour.name} Smoothie",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = BlendyInk
                        )
                        Text(
                            text = "$${flavour.priceSingle * qty}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = BlendyInkMuted
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { onUpdateQty(flavourId, -1) },
                            modifier = Modifier.testTag("cart_dec_${flavour.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = stringResource(R.string.cart_qty_decrease),
                                tint = BlendyInk
                            )
                        }
                        Text(
                            text = qty.toString(),
                            style = MaterialTheme.typography.titleMedium,
                            color = BlendyInk,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = { onUpdateQty(flavourId, +1) },
                            modifier = Modifier.testTag("cart_inc_${flavour.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.cart_qty_increase),
                                tint = BlendyInk
                            )
                        }
                    }
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.cart_total_format, state.cartTotalPrice),
                    style = MaterialTheme.typography.titleLarge,
                    color = BlendyInk
                )
                Button(
                    onClick = { onCheckout(checkoutSuccess) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = currentFlavour.accentColor,
                        contentColor = PureWhite
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cart_checkout_button")
                ) {
                    Text(
                        text = stringResource(R.string.cart_checkout),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun RegisterSheet(
    accentColor: androidx.compose.ui.graphics.Color,
    onRegister: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    val validationError = stringResource(R.string.register_validation_error)
    val trimmedName = name.trim()
    val welcomeMessage = stringResource(R.string.register_success, trimmedName.ifEmpty { "Friend" })

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp)
            .padding(bottom = 28.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.register_title),
                style = MaterialTheme.typography.headlineMedium,
                color = BlendyInk
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("register_modal_close")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = BlendyInkMuted
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.register_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = BlendyInkMuted
        )

        Spacer(modifier = Modifier.height(18.dp))

        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                showError = false
            },
            label = { Text(stringResource(R.string.register_name_label)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_name_input")
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                showError = false
            },
            label = { Text(stringResource(R.string.register_email_label)) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("register_email_input")
        )

        if (showError) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = validationError,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = {
                val isValid = trimmedName.isNotEmpty() &&
                    email.trim().contains("@") &&
                    email.trim().contains(".")
                if (isValid) {
                    onRegister(trimmedName, welcomeMessage)
                } else {
                    showError = true
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("register_submit_button"),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = accentColor,
                contentColor = PureWhite
            )
        ) {
            Text(
                text = stringResource(R.string.register_submit),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun BottleThumbnail(
    flavour: FlavourSpec,
    sheet: LoadedSheet?,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(flavour.backdropColor),
        contentAlignment = Alignment.Center
    ) {
        val bottleBox = flavour.items[0]
        Canvas(
            modifier = Modifier
                .size(44.dp)
                .padding(2.dp)
        ) {
            val loaded = sheet ?: return@Canvas
            val srcX = (bottleBox.x * loaded.scaleX).roundToInt().coerceIn(0, loaded.pixelWidth - 1)
            val srcY = (bottleBox.y * loaded.scaleY).roundToInt().coerceIn(0, loaded.pixelHeight - 1)
            val srcW = (bottleBox.width * loaded.scaleX).roundToInt().coerceIn(1, loaded.pixelWidth - srcX)
            val srcH = (bottleBox.height * loaded.scaleY).roundToInt().coerceIn(1, loaded.pixelHeight - srcY)
            val aspect = bottleBox.width.toFloat() / bottleBox.height.toFloat()
            val dstH = size.height.roundToInt().coerceAtLeast(1)
            val dstW = (dstH * aspect).roundToInt().coerceAtLeast(1)
            val offsetX = ((size.width - dstW) / 2f).roundToInt()

            drawImage(
                image = loaded.imageBitmap,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcW, srcH),
                dstOffset = IntOffset(offsetX, 0),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.High
            )
        }
    }
}
