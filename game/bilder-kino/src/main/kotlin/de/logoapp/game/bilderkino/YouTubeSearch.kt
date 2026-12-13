package de.logoapp.game.bilderkino

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import de.logoapp.core.ui.HelpButton
import de.logoapp.core.ui.LogoColors

/**
 * YouTube's mobile site inside the parent area, to find a video for [word]: search, open a video,
 * then „Dieses Video nehmen“. Only YouTube (and Google's cookie consent page) can be opened here;
 * links to other sites are ignored. The child never sees this page.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun YouTubeSearch(word: String, onPick: (Video.YouTube) -> Unit, onCancel: () -> Unit) {
    val context = LocalContext.current
    var query by remember { mutableStateOf(word) }
    var videoId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }

    val web = remember {
        WebView(context).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.mediaPlaybackRequiresUserGesture = true
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                    !YouTubeLinks.isBrowsable(request.url.toString())

                override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
                    loading = true
                }

                override fun onPageFinished(view: WebView, url: String) {
                    loading = false
                }

                // YouTube's site changes pages without reloading; this still reports each new address.
                override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                    val id = YouTubeLinks.videoId(url)
                    if (id != videoId) title = null
                    videoId = id
                    if (id != null) title = YouTubeLinks.cleanTitle(view.title)
                }
            }
            webChromeClient = object : WebChromeClient() {
                override fun onReceivedTitle(view: WebView, received: String?) {
                    if (videoId != null) YouTubeLinks.cleanTitle(received)?.let { title = it }
                }
            }
            loadUrl(YouTubeLinks.searchUrl(query))
        }
    }
    DisposableEffect(web) {
        onDispose {
            web.stopLoading()
            web.onPause()
            web.destroy()
        }
    }
    BackHandler { if (web.canGoBack()) web.goBack() else onCancel() }

    Surface(Modifier.fillMaxSize(), color = LogoColors.Background) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onCancel) { Text("‹ Abbrechen") }
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Auf YouTube suchen") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { web.loadUrl(YouTubeLinks.searchUrl(query)) }),
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { web.loadUrl(YouTubeLinks.searchUrl(query)) }, enabled = query.isNotBlank()) { Text("Suchen") }
                HelpButton(
                    "YouTube durchsuchen",
                    "Suche nach einem passenden Video, z. B. „Katze miaut“ oder „Feuerwehrauto Sirene“. " +
                        "Tippe ein Video an, sieh es dir kurz an und tippe dann unten auf „Dieses Video nehmen“.\n\n" +
                        "Kurze Videos (unter einer Minute) mit echten Geräuschen gefallen kleinen Kindern meist am besten. " +
                        "Dein Kind sieht diese Suche nie, nur das gewählte Video.\n\n" +
                        "„‹ Abbrechen“ schließt die Suche, ohne etwas zu ändern.",
                )
            }
            if (loading) LinearProgressIndicator(Modifier.fillMaxWidth()) else Box(Modifier.padding(top = 4.dp))
            AndroidView(factory = { web }, modifier = Modifier.weight(1f).fillMaxWidth())
            Row(
                Modifier.fillMaxWidth().background(LogoColors.Surface).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                val id = videoId
                Text(
                    when {
                        id == null -> "Such ein Video und öffne es. Dann kannst du es hier für „$word“ übernehmen."
                        title != null -> "Gewählt: $title"
                        else -> "Gewählt: Video $id"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Button(enabled = id != null, onClick = { id?.let { onPick(Video.YouTube(it, title)) } }) {
                    Text("Dieses Video nehmen")
                }
            }
        }
    }
}
