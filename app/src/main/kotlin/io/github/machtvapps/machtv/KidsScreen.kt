package io.github.machtvapps.machtv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import io.github.machtvapps.machtv.core.Action
import io.github.machtvapps.machtv.core.BoardState
import io.github.machtvapps.machtv.core.Core
import io.github.machtvapps.machtv.core.ExtraValue
import io.github.machtvapps.machtv.core.Field
import io.github.machtvapps.machtv.core.ResourceRequest
import io.github.machtvapps.machtv.core.readyMetas
import kotlin.random.Random

private const val KIDS_GENRE = "Family"
private const val ANIMATION_GENRE = "Animation"
private const val KIDS_RANGE_END = 10

enum class KidsRow(val title: String, val catalog: String, val type: String, val animated: Boolean?) {
    FeaturedMovies("Featured · Movies", "imdbRating", "movie", null),
    FeaturedSeries("Featured · Series", "imdbRating", "series", null),
    AnimatedMovies("Animated · Movies", "top", "movie", true),
    AnimatedSeries("Animated · Series", "top", "series", true),
    FamilyMovies("Family · Movies", "top", "movie", false),
    FamilySeries("Family · Series", "top", "series", false),
}

fun animatedMatches(genres: List<String>, animated: Boolean?): Boolean = animated == null || (ANIMATION_GENRE in genres) == animated

fun kidsRows(board: BoardState?, cinemeta: String?): List<BoardRow> {
    val pages = board?.catalogs.orEmpty().mapNotNull { it.firstOrNull() }.filter { it.request.base == cinemeta }
    return KidsRow.entries.mapNotNull { row ->
        val page = pages.firstOrNull { it.request.path.id == row.catalog && it.request.path.type == row.type } ?: return@mapNotNull null
        val content = page.content
        if (content?.type == "Err") return@mapNotNull null
        val items = content?.readyMetas().orEmpty().filter { animatedMatches(metaGenres(it.links), row.animated) }.map(::metaCard)
        if (content?.type == "Ready" && items.isEmpty()) return@mapNotNull null
        BoardRow(row.name, row.title, items, page.request)
    }
}

@Composable
fun KidsScreen(
    core: Core,
    onDetails: (type: String, id: String) -> Unit,
    onSection: (Section) -> Unit,
    onExit: () -> Unit,
    onSeeAll: (ResourceRequest, String, Boolean?) -> Unit,
) {
    val app = LocalContext.current.applicationContext as MachTvApp
    val restarts by core.restarts.collectAsState()
    val rows by app.rows.kids.collectAsState()
    val billboardSeed = remember { Random.nextLong() }
    val featured = rows.filter { it.key == KidsRow.FeaturedMovies.name || it.key == KidsRow.FeaturedSeries.name }
    val billboard = remember(rows) { billboardTitles(featured.map { it.items }, Random(billboardSeed)) }
    val shown = if (featured.any { it.items.isEmpty() }) emptyList() else rows
    LaunchedEffect(restarts) {
        core.dispatch(Action.LoadCatalogsWithExtra(type = null, extra = listOf(ExtraValue("genre", KIDS_GENRE))), Field.KIDS)
        core.dispatch(Action.LoadCatalogRange(start = 0, end = KIDS_RANGE_END), Field.KIDS)
    }
    RowsBoard(
        core = core,
        section = Section.Kids,
        rows = shown,
        billboard = billboard,
        field = Field.KIDS,
        boardSize = 0,
        leadingRows = 0,
        onDetails = onDetails,
        onSection = onSection,
        onExit = onExit,
        onSeeAll = { row -> row.request?.let { onSeeAll(it, row.title, KidsRow.valueOf(row.key).animated) } },
    )
}
