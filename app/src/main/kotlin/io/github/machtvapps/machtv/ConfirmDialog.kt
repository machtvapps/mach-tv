package io.github.machtvapps.machtv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.unit.dp

@Composable
fun ConfirmDialog(title: String, action: String, onConfirm: () -> Unit, onCancel: () -> Unit) {
    val confirm = remember { FocusRequester() }
    BoxDialog(onBack = onCancel) { fade ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            confirm.requestFocus()
        }
        DialogCard(Modifier.onPreviewKeyEvent { it.nativeKeyEvent.repeatCount > 0 }) {
            BasicText(title, style = MachText.panelTitle.onSlate())
            Row(Modifier.padding(top = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                PillButton("Cancel", { fade.close(onCancel) })
                PillButton(action, { fade.close(onConfirm) }, Modifier.focusRequester(confirm))
            }
        }
    }
}
