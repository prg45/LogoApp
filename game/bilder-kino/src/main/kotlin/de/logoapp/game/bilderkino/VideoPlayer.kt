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
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.launch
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
import kotlinx.coroutines.delay
import de.logoapp.core.ui.R as UiR
import androidx.compose.ui.graphics.Color as ComposeColor

private enum class PlayerState { LOADING, PLAYING, PAUSED, FAILED }

/**
 * Plays [video] on the whole screen and calls [onClose] when it has ended.
 * Touches never reach the video player (no pausing, no related videos, no links): a layer
 * on top takes them all. Pressing anywhere for [CLOSE_HOLD_MS] closes the video early; a
 * ring around the finger shows how long is left. A plain tap only resumes a video that
 * stopped by itself.
 */
@Composable
fun VideoPlayer(video: Video, onClose: () -> Unit) {
    var state by remember(video) { mutableStateOf(PlayerState.LOADING) }
    var message by remember(video) { mutableStateOf<String?>(null) }
    var youTube by remember(video) { mutableStateOf<WebView?>(null) }
    val hold = remember { Animatable(0f) }
    var holdAt by remember { mutableStateOf(Offset.Zero) }
    val scope = rememberCoroutineScope()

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

    Box(Modifier.fillMaxSize().background(ComposeColor.Black), contentAlignment = Alignment.Center) {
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
            PlayerState.PAUSED -> Image(
                painterResource(UiR.drawable.emoji_play),
                contentDescription = "Antippen zum Weiterspielen",
                modifier = Modifier.size(160.dp),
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

        // The layer that takes every touch, so that nothing reaches the player underneath.
        Box(
            Modifier
                .fillMaxSize()
                .semantics { contentDescription = "Video. Zum Schließen lange drücken." }
                .pointerInput(video) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        holdAt = down.position
                        val closing = scope.launch {
                            hold.snapTo(0f)
                            hold.animateTo(1f, tween(CLOSE_HOLD_MS, easing = LinearEasing))
                            onClose()
                        }
                        var released = false
                        while (true) {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                            if (event.changes.all { !it.pressed }) {
                                released = true
                                break
                            }
                        }
                        val wasTap = released && hold.value < 0.2f
                        closing.cancel()
                        scope.launch { hold.animateTo(0f, tween(150)) }
                        if (wasTap && state == PlayerState.PAUSED) {
                            youTube?.evaluateJavascript("player && player.playVideo();", null)
                        }
                    }
                },
        ) {
            if (hold.value > 0.02f) {
                val ringSize = 140.dp
                CircularProgressIndicator(
                    progress = { hold.value },
                    color = ComposeColor.White,
                    trackColor = ComposeColor.White.copy(alpha = 0.25f),
                    strokeWidth = 10.dp,
                    modifier = Modifier
                        .offset { IntOffset((holdAt.x - ringSize.toPx() / 2).toInt(), (holdAt.y - ringSize.toPx() / 2).toInt()) }
                        .size(ringSize),
                )
            }
        }
    }
}

/** How long a finger must stay on the screen to close a video (not the same as the 3 s parent gate). */
const val CLOSE_HOLD_MS = 1_500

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
                // The player must not react to touches (see VideoPlayer); this is a second barrier.
                setOnTouchListener { _, _ -> true }
                isFocusable = false
                isFocusableInTouchMode = false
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
  // Subtitles: off, whatever the video or the tablet's caption setting asks for. YouTube loads
  // them once the video plays, so this runs again on every start of playback.
  function hideCaptions() {
    try { player.unloadModule('captions'); } catch (ignored) {}
    try { player.unloadModule('cc'); } catch (ignored) {}
    try { player.setOption('captions', 'track', {}); } catch (ignored) {}
  }
  function onYouTubeIframeAPIReady() {
    player = new YT.Player('player', {
      host: 'https://www.youtube-nocookie.com',
      videoId: '$videoId',
      width: '100%', height: '100%',
      playerVars: { autoplay: 1, controls: 0, disablekb: 1, fs: 0, rel: 0, playsinline: 1, iv_load_policy: 3, cc_load_policy: 0, origin: '$ORIGIN' },
      events: {
        onReady: function (e) {
          hideCaptions();
          e.target.playVideo();
          setTimeout(function () { if (player.getPlayerState() !== 1) LogoApp.autoplayBlocked(); }, 4000);
        },
        onStateChange: function (e) {
          if (e.data === 1) { hideCaptions(); setTimeout(hideCaptions, 1000); }
          LogoApp.state(e.data);
        },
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
                    setOnTouchListener { _, _ -> true }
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
