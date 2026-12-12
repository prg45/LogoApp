package de.logoapp.game.silbentrommel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.logoapp.core.game.Capability
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameScaffold
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.SessionResult
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.Item
import de.logoapp.core.model.WordSet
import de.logoapp.core.ui.CardState
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.ui.PictureCard
import kotlinx.coroutines.launch
import de.logoapp.core.ui.R as UiR

/** Game C: the app says a word, the child drums once per syllable. */
object SilbenTrommelGame : GameModule {
    override val id = "silben-trommel"
    override val title = "Silben-Trommel"
    override val description =
        "Die App sagt ein Wort, das Kind trommelt für jede Silbe einmal (Ba-na-ne = 3). " +
            "Übt das Hören und Gliedern von Silben."
    override val icon = UiR.drawable.emoji_drum
    override val requires = setOf(Capability.SPEECH_OUTPUT)

    override fun wordSets(pack: ContentPack): List<WordSet> = pack.wordSets.filter { it.items.isNotEmpty() && it.isFor(id) }

    /** Words with 1 to 5 syllables (one drum beat each). */
    override fun canUse(item: Item): Boolean = item.syllableCount in 1..5

    @Composable
    override fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit) {
        val vm = viewModel { SilbenTrommelViewModel(session) }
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
            val item = state.item ?: return@GameScaffold
            Row(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(48.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    val image = remember(item) { session.content.image(item).asImageBitmap() }
                    PictureCard(
                        image = image,
                        contentDescription = item.word,
                        state = if (state.feedback == Feedback.CORRECT) CardState.CORRECT else CardState.NORMAL,
                        enabled = false,
                        modifier = Modifier.weight(1f, fill = false).aspectRatio(1f),
                    )
                    Dots(
                        count = if (state.showSyllables) item.syllableCount else state.beats,
                        highlighted = state.highlighted,
                        correct = state.feedback == Feedback.CORRECT,
                        modifier = Modifier.padding(top = 24.dp).height(56.dp),
                    )
                }
                Drum(onBeat = vm::beat, modifier = Modifier.weight(1f).fillMaxHeight())
            }
        }
    }

    @Composable
    private fun Dots(count: Int, highlighted: Int, correct: Boolean, modifier: Modifier) {
        Row(modifier, horizontalArrangement = Arrangement.spacedBy(20.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(count) { i ->
                val color = when {
                    i == highlighted -> LogoColors.Secondary
                    correct -> LogoColors.Correct
                    else -> LogoColors.Primary
                }
                Box(
                    Modifier
                        .size(if (i == highlighted) 56.dp else 44.dp)
                        .background(color, CircleShape),
                )
            }
        }
    }

    @Composable
    private fun Drum(onBeat: () -> Unit, modifier: Modifier) {
        val bounce = remember { Animatable(1f) }
        val scope = rememberCoroutineScope()
        val haptics = LocalHapticFeedback.current
        Box(modifier, contentAlignment = Alignment.Center) {
            Surface(
                onClick = {
                    onBeat()
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    scope.launch {
                        bounce.snapTo(0.88f)
                        bounce.animateTo(1f, tween(180))
                    }
                },
                shape = CircleShape,
                color = Color(0xFFFFE0B2),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(1f)
                    .scale(bounce.value)
                    .semantics { contentDescription = "Trommel" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(UiR.drawable.emoji_drum),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(0.7f),
                    )
                }
            }
        }
    }
}
