package de.logoapp.game.hoergenau

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.logoapp.core.game.Capability
import de.logoapp.core.game.ChoiceKind
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameScaffold
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.SessionResult
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.model.WordSet
import de.logoapp.core.ui.CardState
import de.logoapp.core.ui.PictureCard
import de.logoapp.core.ui.R as UiR

/** Game A: the app says a word, the child taps the matching one of two pictures. */
object HoerGenauGame : GameModule {
    override val id = "hoer-genau"
    override val title = "Hör genau!"
    override val description =
        "Die App sagt ein Wort, das Kind tippt auf das passende von zwei ähnlich klingenden Bildern " +
            "(z. B. Kanne / Tanne). Übt das Unterscheiden von Lauten."
    override val icon = UiR.drawable.emoji_ear
    override val requires = setOf(Capability.SPEECH_OUTPUT)

    override fun wordSets(pack: ContentPack): List<WordSet> = pack.wordSets.filter { it.pairs.isNotEmpty() && it.isFor(id) }

    override val chooses = ChoiceKind.PAIRS

    @Composable
    override fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit) {
        val vm = viewModel { HoerGenauViewModel(session) }
        val state by vm.state.collectAsStateWithLifecycle()

        LaunchedEffect(state.finished) {
            if (state.finished) onFinish(SessionResult(id, vm.results.toList()))
        }

        GameScaffold(
            starsEarned = state.stars,
            starsTotal = state.totalRounds,
            busy = state.busy,
            onQuit = onQuit,
            onRepeat = vm::repeat,
        ) {
            val round = state.round ?: return@GameScaffold
            Row(
                Modifier.fillMaxWidth().fillMaxHeight().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Picture(session, round.left, state.leftState, Modifier.weight(1f, fill = false), vm::tap)
                Picture(session, round.right, state.rightState, Modifier.weight(1f, fill = false), vm::tap)
            }
        }
    }

    @Composable
    private fun Picture(
        session: GameSession,
        item: Item,
        cardState: CardState,
        modifier: Modifier,
        onTap: (Item) -> Unit,
    ) {
        val image = remember(item) { session.content.image(item).asImageBitmap() }
        PictureCard(
            image = image,
            contentDescription = item.word,
            state = cardState,
            modifier = modifier.aspectRatio(1f),
            onClick = { onTap(item) },
        )
    }
}
