package de.logoapp.core.ui

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * Whether words are written under the pictures (start screen, picture board). Children who
 * cannot make sense of writing yet may be better off with pictures alone. Set in the parent area.
 */
val LocalShowLabels = staticCompositionLocalOf { true }
