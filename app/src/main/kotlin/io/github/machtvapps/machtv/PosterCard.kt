package io.github.machtvapps.machtv

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import coil3.request.ImageRequest
import coil3.request.transformations
import coil3.transform.Transformation
import coil3.compose.AsyncImage

val ROW_POSTER_WIDTH = 160.dp
val ROW_POSTER_HEIGHT = 240.dp
val ROW_WIDE_WIDTH = 284.dp
val ROW_WIDE_HEIGHT = 160.dp
private val POSTER_RADIUS = 8.dp
private val ImdbYellow = Color(0xFFF5C518)
private const val WIDE_SHADE_TOP = 66f / 160f
private const val WIDE_TEXT_TOP = 98f / 160f
private const val WIDE_TEXT_BOTTOM = 138f / 160f
private const val WIDE_TEXT_LEFT = 12f / 284f
private const val WIDE_TEXT_RIGHT = 272f / 284f

private object WideCardScrim : Transformation() {
    override val cacheKey = "wide-card-scrim-shown"

    override suspend fun transform(input: Bitmap, size: coil3.size.Size): Bitmap {
        val output = input.copy(Bitmap.Config.ARGB_8888, true)
        val width = output.width.toFloat()
        val height = output.height.toFloat()
        val canvas = Canvas(output)
        val shown = CropWindow.of(output.width, output.height, ROW_WIDE_WIDTH.value, ROW_WIDE_HEIGHT.value)
        canvas.verticalScrim(width, height, BadgeShade.toArgb() ushr 24, height * shown.y(WIDE_SHADE_TOP), height * shown.bottom)
        val alpha = scrimFor(output.regionPixels(shown.x(WIDE_TEXT_LEFT), shown.y(WIDE_TEXT_TOP), shown.x(WIDE_TEXT_RIGHT), shown.y(WIDE_TEXT_BOTTOM)), small = true)
        canvas.verticalScrim(width, height, alpha, height * shown.y(WIDE_SHADE_TOP), height * shown.y(WIDE_TEXT_TOP))
        return output
    }
}
private val BadgeShade = Color(0xB3000000)

const val CARD_ZOOM = 1.12f
val CARD_LIFT = 4.dp
private const val CARD_PRESSED = 0.97f

fun focusedRise(height: Float, zoom: Float, lift: Float): Float = height * (zoom - 1f) / 2f + lift

@Composable
fun PosterCard(
    item: CardItem,
    onClick: () -> Unit,
    onFocused: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null,
    wide: Boolean = false,
) {
    val art = if (wide) item.backdrop ?: item.poster else item.poster
    var menu by remember { mutableStateOf(false) }
    val hold = remember { HoldState() }
    ZoomFrame(
        width = if (wide) ROW_WIDE_WIDTH else ROW_POSTER_WIDTH,
        height = if (wide) ROW_WIDE_HEIGHT else ROW_POSTER_HEIGHT,
        radius = POSTER_RADIUS,
        zoom = CARD_ZOOM,
        lift = CARD_LIFT,
        pressedScale = CARD_PRESSED,
        onClick = hold.unlessHeld(onClick),
        modifier = modifier.holdPress(hold) { menu = true },
        onFocused = onFocused,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(TileSurface)
                .drawWithContent {
                    drawContent()
                    if (item.progress > 0f) {
                        val inset = 10.dp.toPx()
                        val bar = 4.dp.toPx()
                        val rim = 2.dp.toPx()
                        val track = Size(size.width - 2 * inset, bar)
                        val topLeft = Offset(inset, size.height - inset - bar)
                        drawRoundRect(
                            BadgeShade,
                            topLeft = Offset(topLeft.x - rim, topLeft.y - rim),
                            size = Size(track.width + 2 * rim, bar + 2 * rim),
                            cornerRadius = CornerRadius(bar / 2 + rim),
                        )
                        drawRoundRect(ProgressTrack, topLeft = topLeft, size = track, cornerRadius = CornerRadius(bar / 2))
                        drawRoundRect(Color.White, topLeft = topLeft, size = Size(track.width * item.progress, bar), cornerRadius = CornerRadius(bar / 2))
                    }
                },
        ) {
            if (art == null) {
                BasicText(
                    item.title,
                    style = MachText.cardTitle.copy(textAlign = TextAlign.Center),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.Center).padding(12.dp),
                )
            } else {
                val context = LocalContext.current
                val model = remember(art, wide) { if (wide) ImageRequest.Builder(context).data(art).transformations(WideCardScrim).build() else art }
                AsyncImage(model = model, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                if (wide) {
                    Column(
                        Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 32.dp, bottom = 22.dp),
                    ) {
                        BasicText(item.title, style = MachText.rowTitle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (item.subtitle.isNotEmpty()) {
                            BasicText(item.subtitle, style = MachText.small.copy(color = Color.White), maxLines = 1, modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
            item.rating?.let { RatingBadge(it, Modifier.align(Alignment.TopStart).padding(8.dp)) }
            if (!wide && item.id in LocalWatched.current) WatchedBadge(Modifier.align(Alignment.TopEnd).padding(8.dp))
            if (menu) PosterMenu(item.id, item.type, item.title, item.poster, onRemove) { menu = false }
        }
    }
}

@Composable
fun SeeAllCard(onClick: () -> Unit, onFocused: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalMenuColors.current
    ZoomFrame(
        width = ROW_POSTER_WIDTH,
        height = ROW_POSTER_HEIGHT,
        radius = POSTER_RADIUS,
        zoom = CARD_ZOOM,
        lift = CARD_LIFT,
        pressedScale = CARD_PRESSED,
        onClick = onClick,
        modifier = modifier,
        onFocused = onFocused,
    ) { focus ->
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    val t = focus()
                    val radius = POSTER_RADIUS.toPx()
                    drawRowCard(colors, radius, 1f - t)
                    if (t > 0f) drawRoundRect(colors.focusFill, cornerRadius = CornerRadius(radius), alpha = t)
                },
            contentAlignment = Alignment.Center,
        ) {
            val ink = lerp(colors.ink, colors.focusInk, focus())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BasicText(EYE_GLYPH, style = MachText.navGlyph.copy(fontSize = 36.sp, color = ink))
                BasicText("Show all", style = MachText.rowTitle.copy(color = ink), modifier = Modifier.padding(top = 10.dp))
            }
        }
    }
}

@Composable
fun WatchedBadge(modifier: Modifier = Modifier) {
    BasicText(
        EYE_FILL_GLYPH,
        style = MachText.navGlyph.copy(fontSize = 14.sp, color = Color.White),
        modifier = modifier.clip(RoundedCornerShape(4.dp)).background(BadgeShade).padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

@Composable
fun RatingBadge(rating: String, modifier: Modifier = Modifier) {
    Row(modifier.clip(RoundedCornerShape(4.dp)).background(BadgeShade), verticalAlignment = Alignment.CenterVertically) {
        BasicText(
            "IMDb",
            style = MachText.badge.copy(color = Color.Black),
            modifier = Modifier.background(ImdbYellow).padding(horizontal = 4.dp, vertical = 2.dp),
        )
        BasicText(rating, style = MachText.badge, modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
    }
}
