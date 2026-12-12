package de.logoapp.game.bilderkino

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import de.logoapp.core.ui.EmojiButton
import de.logoapp.core.ui.HoldToOpenButton
import kotlinx.coroutines.delay
import de.logoapp.core.ui.R as UiR
import androidx.compose.ui.graphics.Color as ComposeColor

private enum class PlayerState { LOADING, PLAYING, PAUSED, FAILED }

/**
 * Plays [video] on the whole screen and calls [onClose] when it has ended. The child cannot
 * skip or leave it by accident: there are no player controls, and the close button (top right)
 * must be held for a second. A paused YouTube video shows a big play button.
 */
@Composable
fun VideoPlayer(video: Video, onClose: () -> Unit) {
    var state by remember(video) { mutableStateOf(PlayerState.LOADING) }
    var message by remember(video) { mutableStateOf<String?>(null) }
    var youTube by remember(video) { mutableStateOf<WebView?>(null) }

    BackHandler(onBack = onClose)

    fun fail(text: String) {
        message = text
        state = PlayerState.FAILED
    }
    LaunchedEffect(state) {
        when (state) {
            PlayerState.LOADING -> {
                delay(LOAD_TIMEOUT_MS)
                fail("Das Video lädt nicht. Ist das Tablet mit dem Internet verbunden?")
            }
            PlayerState.FAILED -> {
                delay(6_000)
                onClose()
            }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(ComposeColor.Black)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.weight(1f))
            Text(
                "Zum Schließen ✕ gedrückt halten",
                color = ComposeColor.White.copy(alpha = 0.6f),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(end = 12.dp),
            )
            Box(Modifier.background(ComposeColor.White.copy(alpha = 0.85f), MaterialTheme.shapes.extraLarge)) {
                HoldToOpenButton(
                    icon = UiR.drawable.emoji_close,
                    contentDescription = "Video schließen (gedrückt halten)",
                    onOpen = onClose,
                    holdMillis = 1_000,
                    size = 72.dp,
                )
            }
        }
        Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
            when (video) {
                is Video.YouTube -> YouTubeView(
                    videoId = video.id,
                    onCreated = { youTube = it },
                    onState = { code ->
                        when (code) {
                            YT_ENDED -> onClose()
                            YT_PLAYING -> state = PlayerState.PLAYING
                            YT_PAUSED -> state = PlayerState.PAUSED
                        }
                    },
                    onError = { code -> fail(youTubeError(code)) },
                    onAutoplayBlocked = { if (state == PlayerState.LOADING) state = PlayerState.PAUSED },
                )
                is Video.File -> FileVideoView(
                    uri = video.uri,
                    onStarted = { state = PlayerState.PLAYING },
                    onEnded = onClose,
                    onError = { fail("Das Video kann nicht abgespielt werden. Vielleicht wurde es gelöscht oder verschoben.") },
                )
            }
            when (state) {
                PlayerState.LOADING -> CircularProgressIndicator(color = ComposeColor.White, modifier = Modifier.size(96.dp))
                PlayerState.PAUSED -> EmojiButton(
                    UiR.drawable.emoji_play,
                    "Weiter abspielen",
                    onClick = { youTube?.evaluateJavascript("player && player.playVideo();", null) },
                    size = 160.dp,
                )
                PlayerState.FAILED -> Text(
                    message.orEmpty(),
                    color = ComposeColor.White,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.background(ComposeColor.Black).padding(32.dp),
                )
                PlayerState.PLAYING -> Unit
            }
        }
    }
}

private const val LOAD_TIMEOUT_MS = 20_000L
private const val YT_ENDED = 0
private const val YT_PLAYING = 1
private const val YT_PAUSED = 2

private fun youTubeError(code: Int): String = when (code) {
    101, 150, 152, 153 -> "Dieses Video darf nicht in anderen Apps gezeigt werden. Bitte im Elternbereich ein anderes Video wählen."
    100 -> "Dieses Video gibt es nicht mehr (oder es ist privat)."
    2 -> "Der YouTube-Link stimmt nicht."
    -1 -> "Das Video lädt nicht. Ist das Tablet mit dem Internet verbunden?"
    else -> "Das Video kann gerade nicht abgespielt werden (Fehler $code)."
}

/**
 * YouTube's IFrame player in a WebView. YouTube requires embedding apps to identify themselves
 * through the Referer header: the page is loaded with the app id as base URL, which WebView
 * sends as Referer. The page cannot navigate anywhere else.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YouTubeView(
    videoId: String,
    onCreated: (WebView) -> Unit,
    onState: (Int) -> Unit,
    onError: (Int) -> Unit,
    onAutoplayBlocked: () -> Unit,
) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            val main = Handler(Looper.getMainLooper())
            WebView(context).apply {
                layoutParams = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                setBackgroundColor(Color.BLACK)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.allowFileAccess = false
                settings.allowContentAccess = false
                settings.setSupportMultipleWindows(false)
                webChromeClient = WebChromeClient()
                webViewClient = object : WebViewClient() {
                    // Links in the player (logo, title, …) would leave the app's page: ignore them.
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.isForMainFrame
                }
                addJavascriptInterface(PlayerBridge(main, onState, onError, onAutoplayBlocked), "LogoApp")
                loadDataWithBaseURL("$ORIGIN/", playerPage(videoId), "text/html", "utf-8", null)
                onCreated(this)
            }
        },
        onRelease = { it.destroy() },
    )
}

/** Receives the player's events (on a background thread) and hands them to the main thread. */
private class PlayerBridge(
    private val main: Handler,
    private val onState: (Int) -> Unit,
    private val onError: (Int) -> Unit,
    private val onAutoplayBlocked: () -> Unit,
) {
    @JavascriptInterface
    fun state(code: Int) {
        main.post { onState(code) }
    }

    @JavascriptInterface
    fun error(code: Int) {
        main.post { onError(code) }
    }

    @JavascriptInterface
    fun autoplayBlocked() {
        main.post { onAutoplayBlocked() }
    }
}

/** The app's identity towards YouTube (its application id, as YouTube asks of WebView apps). */
private const val ORIGIN = "https://de.logoapp"

private fun playerPage(videoId: String) = """
<!DOCTYPE html>
<html><head>
<meta name="viewport" content="width=device-width, initial-scale=1">
<style>html,body{margin:0;height:100%;background:#000;overflow:hidden}#player{width:100%;height:100%}</style>
</head><body>
<div id="player"></div>
<script>
  var player;
  function onYouTubeIframeAPIReady() {
    player = new YT.Player('player', {
      host: 'https://www.youtube-nocookie.com',
      videoId: '$videoId',
      width: '100%', height: '100%',
      playerVars: { autoplay: 1, controls: 0, disablekb: 1, fs: 0, rel: 0, playsinline: 1, iv_load_policy: 3, origin: '$ORIGIN' },
      events: {
        onReady: function (e) {
          e.target.playVideo();
          setTimeout(function () { if (player.getPlayerState() !== 1) LogoApp.autoplayBlocked(); }, 4000);
        },
        onStateChange: function (e) { LogoApp.state(e.data); },
        onError: function (e) { LogoApp.error(e.data); }
      }
    });
  }
</script>
<script src="https://www.youtube.com/iframe_api" onerror="LogoApp.error(-1)"></script>
</body></html>
""".trimIndent()

/** A video file on the tablet, played without any controls. */
@Composable
private fun FileVideoView(uri: String, onStarted: () -> Unit, onEnded: () -> Unit, onError: () -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { context ->
            FrameLayout(context).apply {
                setBackgroundColor(Color.BLACK)
                val view = VideoView(context).apply {
                    setOnPreparedListener { start(); onStarted() }
                    setOnCompletionListener { onEnded() }
                    setOnErrorListener { _, _, _ -> onError(); true }
                    setVideoURI(Uri.parse(uri))
                }
                addView(view, FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, android.view.Gravity.CENTER))
            }
        },
        onRelease = { (it.getChildAt(0) as? VideoView)?.stopPlayback() },
    )
}
