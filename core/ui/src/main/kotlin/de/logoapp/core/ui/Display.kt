package de.logoapp.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether words are written under the pictures (start screen, picture board). Children who
 * cannot make sense of writing yet may be better off with pictures alone. Set in the parent area.
 */
val LocalShowLabels = staticCompositionLocalOf { true }

/** Whether the parent area says „du“ (default) or „Sie“ to the adult. Set in the parent area. */
val LocalInformal = staticCompositionLocalOf { true }

/** Picks the text for the form of address chosen in the parent area. */
@Composable
fun du(du: String, sie: String): String = if (LocalInformal.current) du else sie
