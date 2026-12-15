package com.youssef.kora.ui.player

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.youssef.kora.R
import com.youssef.kora.data.StreamKind
import com.youssef.kora.data.StreamLink
import com.youssef.kora.data.net.Http
import com.youssef.kora.ui.PlayRequest
import com.youssef.kora.ui.home.TeamBadge
import com.youssef.kora.ui.theme.KoraAccent
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim
import java.io.ByteArrayInputStream

/**
 * Playback stays inside the app. The primary path is the source's own player page in a WebView,
 * loaded exactly as a browser loads it; the native player is a second attempt, used only when the
 * page itself fails and the feed gave us a direct playlist. Nothing here leaves the app.
 */
@Composable
fun PlayerScreen(play: PlayRequest, onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val streams = play.streams
    var index by remember(play) { mutableIntStateOf(0) }
    var failed by remember(play) { mutableStateOf(streams.isEmpty()) }
    var useNative by remember(play) { mutableStateOf(false) }
    var loading by remember(play) { mutableStateOf(true) }
    val link: StreamLink? = streams.getOrNull(index)

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    fun tryNative() {
        val direct = link?.directUrl
        if (direct != null) {
            useNative = true
            failed = false
            loading = true
        } else {
            failed = true
            loading = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            link == null -> Unit
            failed -> PlaybackFailure(onRetry = {
                failed = false
                useNative = false
                loading = true
            })

            link.kind == StreamKind.HLS || useNative -> NativePlayer(
                url = if (useNative) link.directUrl ?: link.url else link.url,
                onReady = { loading = false },
                onError = { failed = true; loading = false },
            )

            else -> PagePlayer(
                url = link.url,
                onFinished = { loading = false },
                onError = { tryNative() },
            )
        }

        if (loading && !failed) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(28.dp),
            ) {
                CircularProgressIndicator(color = KoraAccent, strokeWidth = 2.dp, modifier = Modifier.fillMaxSize())
            }
        }

        // Chrome: one close control, the match, and the server chips. Nothing names the source.
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color(0xCC000000), Color.Transparent)))
                    .systemBarsPadding()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.close),
                        tint = Color.White,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE6000000))))
                    .padding(horizontal = 18.dp, vertical = 14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (play.homeBadge != null || play.awayBadge != null) {
                        TeamBadge(url = play.homeBadge, name = play.title, size = 26.dp)
                        Spacer(modifier = Modifier.width(9.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = play.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KoraText,
                        )
                        if (play.subtitle.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(text = play.subtitle, fontSize = 11.sp, color = KoraTextDim)
                        }
                    }
                    if (play.homeBadge != null || play.awayBadge != null) {
                        Spacer(modifier = Modifier.width(9.dp))
                        TeamBadge(url = play.awayBadge, name = play.title, size = 26.dp)
                    }
                }

                if (streams.size > 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        streams.forEachIndexed { position, item ->
                            ServerChip(
                                label = item.label.ifBlank { "سيرفر ${position + 1}" },
                                selected = position == index,
                                onClick = {
                                    index = position
                                    useNative = false
                                    failed = false
                                    loading = true
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServerChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) KoraAccent else Color(0x33FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.Black else Color.White,
        )
    }
}

@Composable
private fun PlaybackFailure(onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.player_error_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.player_error_body),
                fontSize = 12.sp,
                color = KoraTextDim,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(KoraAccent)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.Black,
                )
            }
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NativePlayer(url: String, onReady: () -> Unit, onError: () -> Unit) {
    val context = LocalContext.current
    val player = remember(url) {
        val dataSource = DefaultHttpDataSource.Factory().setUserAgent(Http.USER_AGENT)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
            .apply { playWhenReady = true }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_READY) onReady()
            }

            override fun onPlayerError(error: PlaybackException) {
                onError()
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    LaunchedEffect(url) {
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.play()
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                this.player = player
            }
        },
        update = { it.player = player },
    )
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PagePlayer(url: String, onFinished: () -> Unit, onError: () -> Unit) {
    // Keyed by url: switching servers builds a fresh page, and an in-page navigation is never
    // reloaded underneath the video.
    androidx.compose.runtime.key(url) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                settings.useWideViewPort = true
                settings.loadWithOverviewMode = true
                settings.setSupportMultipleWindows(false)
                settings.userAgentString = Http.USER_AGENT
                webChromeClient = object : WebChromeClient() {
                    // No popups, ever: a window the page tries to open is simply refused.
                    override fun onCreateWindow(
                        view: WebView?,
                        isDialog: Boolean,
                        isUserGesture: Boolean,
                        resultMsg: android.os.Message?,
                    ): Boolean = false

                    override fun onProgressChanged(view: WebView?, newProgress: Int) {
                        if (newProgress >= 80) onFinished()
                    }
                }
                webViewClient = PlayerPageClient(onFinished = onFinished, onError = onError)
                loadUrl(url)
            }
            },
        )
    }
}

/**
 * Keeps every navigation inside the player: the page's own hosts are allowed, anything else is
 * refused rather than opened in a browser. Ad and tracker hosts are cut at the network layer, while
 * the page's own scripts and its media requests are never touched.
 */
private class PlayerPageClient(
    private val onFinished: () -> Unit,
    private val onError: () -> Unit,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val host = request.url.host?.lowercase() ?: return true
        return !PlayerPolicy.isPlayerHost(host)
    }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val host = request.url.host?.lowercase() ?: return null
        if (request.isForMainFrame) return null
        if (PlayerPolicy.isMedia(request.url.toString())) return null
        if (PlayerPolicy.isAdHost(host)) {
            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
        }
        return null
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        // nothing: the black WebView background avoids a white flash
    }

    override fun onPageFinished(view: WebView, url: String) {
        view.evaluateJavascript(PlayerPolicy.cleanupScript(), null)
        onFinished()
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) onError()
    }
}
