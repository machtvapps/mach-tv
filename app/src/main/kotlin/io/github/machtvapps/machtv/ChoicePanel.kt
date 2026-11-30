package io.github.machtvapps.machtv

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp

@Composable
fun ChoicePanel(title: String, options: List<String>, selected: Int, onPick: (Int) -> Unit, onClose: () -> Unit) {
    val focusIndex = selected.coerceIn(0, options.lastIndex)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = focusIndex)
    val current = remember { FocusRequester() }
    BoxDialog(onBack = onClose) { fade ->
        LaunchedEffect(Unit) {
            withFrameNanos { }
            current.requestFocus()
        }
        DialogCard(Modifier.width(340.dp)) {
            BasicText(title, style = MachText.panelTitle.onSlate())
            LazyColumn(state = listState, modifier = Modifier.padding(top = 16.dp).heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(options) { index, option ->
                    MenuRow(
                        option,
                        { fade.close { onPick(index) } },
                        if (index == focusIndex) Modifier.focusRequester(current) else Modifier,
                        trailing = if (index == selected) RowTrailing.Check else RowTrailing.None,
                    )
                }
            }
        }
    }
}
