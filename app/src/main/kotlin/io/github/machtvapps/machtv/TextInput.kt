package io.github.machtvapps.machtv

import android.view.KeyEvent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

fun placeholderInk(colors: MenuColors, t: Float): Color = lerp(colors.secondary, if (colors.day) NIGHT_MENU.secondary else DAY_MENU.secondary, t)

@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    onDone: () -> Unit,
    placeholder: String,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    password: Boolean = false,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val colors = LocalMenuColors.current
    val t by animateFloatAsState(if (focused) 1f else 0f, tween(90, easing = OutCubic), label = "field")
    val ink = lerp(colors.ink, colors.focusInk, t)
    var editing by remember { mutableStateOf(false) }
    if (!focused && editing) editing = false
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        readOnly = !editing,
        textStyle = MachText.field.copy(color = ink),
        cursorBrush = SolidColor(ink),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = {
            keyboard?.hide()
            editing = false
            onDone()
        }),
        interactionSource = interaction,
        modifier = modifier.onPreviewKeyEvent { event ->
            val key = event.nativeKeyEvent
            val direction = when (key.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP -> FocusDirection.Up
                KeyEvent.KEYCODE_DPAD_DOWN -> FocusDirection.Down
                KeyEvent.KEYCODE_DPAD_LEFT -> FocusDirection.Left
                KeyEvent.KEYCODE_DPAD_RIGHT -> FocusDirection.Right
                else -> null
            }
            if (direction != null && !editing) {
                if (key.action == KeyEvent.ACTION_DOWN) focusManager.moveFocus(direction)
                return@onPreviewKeyEvent true
            }
            if (key.keyCode != KeyEvent.KEYCODE_DPAD_CENTER && key.keyCode != KeyEvent.KEYCODE_ENTER && key.keyCode != KeyEvent.KEYCODE_NUMPAD_ENTER) {
                return@onPreviewKeyEvent false
            }
            if (key.action == KeyEvent.ACTION_UP) {
                editing = true
                keyboard?.show()
            }
            true
        },
        decorationBox = { inner ->
            Box(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val s = 1f + 0.018f * t
                        scaleX = s
                        scaleY = s
                    }
                    .drawBehind {
                        val radius = ROW_RADIUS.toPx()
                        drawRowCard(colors, radius, 1f - t)
                        if (t > 0f) drawRoundRect(colors.focusFill, cornerRadius = CornerRadius(radius), alpha = t)
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                if (value.isEmpty()) {
                    BasicText(
                        placeholder,
                        style = MachText.field.copy(color = placeholderInk(colors, t)),
                    )
                }
                inner()
            }
        },
    )
}
