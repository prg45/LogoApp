package de.logoapp.core.game

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import de.logoapp.core.content.ContentRepository
import de.logoapp.core.model.Item
import de.logoapp.core.ui.EmojiButton
import de.logoapp.core.ui.LocalShowLabels
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.ui.R
import kotlin.math.ceil

/**
 * Frame for free-play games: a home button, no stars, no tasks. With [onBack], a second button
 * (showing [backIcon]) leads one level up, e.g. from a picture board to the list of boards.
 */
@Composable
fun FreePlayScaffold(
    onQuit: () -> Unit,
    onBack: (() -> Unit)? = null,
    backIcon: Int = R.drawable.icon_boards,
    backLabel: String = "Zurück",
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            EmojiButton(R.drawable.emoji_home, "Zurück zum Start", onQuit, size = 64.dp)
            if (onBack != null) {
                Spacer(Modifier.size(24.dp))
                EmojiButton(backIcon, backLabel, onBack, size = 64.dp)
            }
            Spacer(Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 12.dp), contentAlignment = Alignment.Center) {
            content()
        }
    }
}

/**
 * All [items] as large pictures with their names below, as big as the screen allows.
 * Up to about 20 pictures fit without scrolling; more pictures scroll.
 * [active] is the picture the app is talking about (it is highlighted).
 */
@Composable
fun PictureBoard(
    items: List<Item>,
    content: ContentRepository,
    active: String?,
    onTap: (Item) -> Unit,
    modifier: Modifier = Modifier,
    badge: (@Composable (Item) -> Unit)? = null,
) {
    if (items.isEmpty()) return
    BoxWithConstraints(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val gap = 16.dp
        // A little room for the shadows and the bounce of the tapped picture.
        val (columns, tile) = BoardLayout.fit(items.size, maxWidth - 16.dp, maxHeight - 16.dp, gap)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            horizontalArrangement = Arrangement.spacedBy(gap, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(8.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            items(items, key = { it.id }) { item ->
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    BoardTile(
                        item = item,
                        image = remember(item.image) { content.image(item).asImageBitmap() },
                        size = tile,
                        active = item.id == active,
                        onClick = { onTap(item) },
                        badge = badge,
                    )
                }
            }
        }
    }
}

@Composable
private fun BoardTile(
    item: Item,
    image: ImageBitmap,
    size: Dp,
    active: Boolean,
    onClick: () -> Unit,
    badge: (@Composable (Item) -> Unit)?,
) {
    val bounce = remember { Animatable(1f) }
    LaunchedEffect(active) {
        if (active) {
            bounce.animateTo(1.08f, spring(dampingRatio = 0.4f))
            bounce.animateTo(1f, spring(dampingRatio = 0.5f))
        }
    }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = LogoColors.Surface,
        shadowElevation = 6.dp,
        border = BorderStroke(6.dp, if (active) LogoColors.Primary else Color.Transparent),
        modifier = Modifier
            .size(size)
            .scale(bounce.value)
            .semantics { contentDescription = item.word },
    ) {
        Box {
            Column(
                Modifier.fillMaxSize().padding(size * 0.07f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(image, contentDescription = null, modifier = Modifier.weight(1f).fillMaxWidth())
                if (LocalShowLabels.current) {
                    Text(
                        item.word,
                        style = if (size > 200.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = LogoColors.Text,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (badge != null) Box(Modifier.align(Alignment.TopEnd).padding(8.dp)) { badge(item) }
        }
    }
}

/** How many columns, and how big each picture: as large as possible, but never too small to tap. */
object BoardLayout {
    val MIN_TILE = 170.dp
    val MAX_TILE = 340.dp

    fun fit(count: Int, width: Dp, height: Dp, gap: Dp): Pair<Int, Dp> {
        var best = 1 to 0.dp
        for (columns in 1..count) {
            val rows = ceil(count / columns.toDouble()).toInt()
            val byWidth = (width - gap * (columns - 1)) / columns
            val byHeight = (height - gap * (rows - 1)) / rows
            val tile = min(byWidth, byHeight)
            if (tile > best.second) best = columns to tile
        }
        if (best.second >= MIN_TILE) return best.first to min(best.second, MAX_TILE)
        // Too many pictures for one screen: as many columns of the smallest size as fit; the grid scrolls.
        val columns = maxOf(1, ((width + gap) / (MIN_TILE + gap)).toInt())
        return columns to MIN_TILE
    }
}
