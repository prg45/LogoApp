package de.logoapp.game.wasistdas

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.logoapp.core.game.Capability
import de.logoapp.core.game.GameModule
import de.logoapp.core.game.GameScaffold
import de.logoapp.core.game.GameSession
import de.logoapp.core.game.JudgingMode
import de.logoapp.core.game.SessionResult
import de.logoapp.core.model.ContentPack
import de.logoapp.core.model.WordSet
import de.logoapp.core.ui.CardState
import de.logoapp.core.ui.EmojiButton
import de.logoapp.core.ui.LogoColors
import de.logoapp.core.ui.PictureCard
import de.logoapp.core.ui.Pulsing
import de.logoapp.core.ui.R as UiR

/** Game B: a picture appears, the child names it; the app listens (or an adult judges). */
object WasIstDasGame : GameModule {
    override val id = "was-ist-das"
    override val title = "Was ist das?"
    override val description =
        "Ein Bild erscheint, das Kind sagt, was es sieht. Je nach Einstellung hört die App zu " +
            "oder ein Erwachsener bewertet. Übt Wortschatz und Aussprache."
    override val icon = UiR.drawable.emoji_mic
    override val requires = setOf(Capability.SPEECH_OUTPUT, Capability.MICROPHONE)

    /** Word pairs tell the game which mix-ups to listen for („Das klang wie Tanne“). */
    override val usesPairs = true

    override fun wordSets(pack: ContentPack): List<WordSet> =
        pack.wordSets.filter { it.items.isNotEmpty() && it.isFor(id) }

    @Composable
    override fun Play(session: GameSession, onFinish: (SessionResult) -> Unit, onQuit: () -> Unit) {
        val vm = viewModel { WasIstDasViewModel(session) }
        val state by vm.state.collectAsStateWithLifecycle()

        LaunchedEffect(state.finished) {
            if (state.finished) onFinish(SessionResult(id, vm.results.toList(), judged = session.judging != JudgingMode.PRACTICE))
        }

        GameScaffold(
            starsEarned = state.stars,
            starsTotal = state.totalRounds,
            busy = false, // the buttons below must stay usable while the app listens
            onQuit = onQuit,
            onRepeat = vm::repeatQuestion,
        ) {
            val item = state.item ?: return@GameScaffold
            Row(
                Modifier.fillMaxSize().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(40.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left: what the adult needs (hidden from the child's focus).
                Column(Modifier.width(220.dp).fillMaxHeight(), verticalArrangement = Arrangement.Bottom) {
                    if (state.heard != null) {
                        Text(
                            "Gehört: ${state.heard}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = LogoColors.Muted,
                        )
                    }
                }
                val image = remember(item) { session.content.image(item).asImageBitmap() }
                PictureCard(
                    image = image,
                    contentDescription = item.word,
                    state = if (state.correct) CardState.CORRECT else CardState.NORMAL,
                    enabled = false,
                    modifier = Modifier.fillMaxHeight().aspectRatio(1f, matchHeightConstraintsFirst = true),
                )
                // Right: microphone indicator and the adult's buttons.
                Column(
                    Modifier.width(220.dp).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
                ) {
                    Box(Modifier.height(140.dp), contentAlignment = Alignment.Center) {
                        val listening = state.phase == Phase.LISTENING
                        Pulsing(active = listening) {
                            EmojiButton(
                                UiR.drawable.emoji_mic,
                                if (listening) "Ich höre zu" else "Mikrofon",
                                onClick = {},
                                size = 120.dp,
                                enabled = listening,
                                background = if (listening) LogoColors.TilePalette[2] else LogoColors.Surface,
                                modifier = Modifier.alpha(if (listening) 1f else 0.5f),
                            )
                        }
                    }
                    if (state.phase == Phase.WAITING_FOR_ADULT) {
                        AdultButton(UiR.drawable.emoji_check, "richtig") { vm.answer(AdultAnswer.RIGHT) }
                        if (state.allowAgain) {
                            AdultButton(UiR.drawable.emoji_repeat, "noch einmal") { vm.answer(AdultAnswer.AGAIN) }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun AdultButton(icon: Int, label: String, onClick: () -> Unit) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            EmojiButton(icon, label, onClick, size = 96.dp)
            Text(label, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
        }
    }
}
