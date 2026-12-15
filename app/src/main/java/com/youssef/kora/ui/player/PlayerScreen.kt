package com.youssef.kora.ui.player

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.util.Log
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.draw.scale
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
import kotlinx.coroutines.delay
import java.io.ByteArrayInputStream

/** What the page itself reported about its player. */
data class PageProbe(
    val videos: Int,
    val readyState: Int,
    val paused: Boolean,
    val showsError: Boolean,
)

private enum class PageState {
    /** The page is on screen. There may or may not be a video element in it yet; that is the page's business. */
    LOADING,
    PLAYING,
    /** Only a real failure: the page itself could not be loaded. */
    FAILED,
}

/**
 * Playback stays inside the app. The primary path is the source's own player page in a WebView,
 * loaded as a browser loads it; the native player is only a second attempt when the page fails and
 * the feed gave a direct playlist. The page is asked what it rendered, so a blank screen becomes a
 * message instead of a black void.
 */
@Composable
fun PlayerScreen(play: PlayRequest, onBack: () -> Unit) {
    BackHandler(onBack = onBack)

    val streams = play.streams
    var index by remember(play) { mutableIntStateOf(0) }
    var pageState by remember(play) { mutableStateOf(if (streams.isEmpty()) PageState.FAILED else PageState.LOADING) }
    var useNative by remember(play) { mutableStateOf(false) }
    var probes by remember(play) { mutableIntStateOf(0) }
    var showHint by remember(play) { mutableStateOf(false) }
    var hintDismissed by remember(play) { mutableStateOf(false) }
    val context = LocalContext.current
    val settings = remember { PlayerSettings(context) }
    var blockAds by remember { mutableStateOf(settings.blockAds) }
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
            pageState = PageState.LOADING
        } else {
            pageState = PageState.FAILED
        }
    }

    // Passive: it only watches. The page is never covered, never taken away, and "no video yet"
    // is never treated as a failure - their player may mount on a tap we cannot see.
    fun onProbe(probe: PageProbe) {
        probes += 1
        if (probe.videos > 0) {
            showHint = false
            if (probe.readyState >= 2 || !probe.paused) pageState = PageState.PLAYING
        } else if (probes >= 7 && !hintDismissed) {
            // About ten seconds with no video: a small hint he can dismiss, and nothing more.
            showHint = true
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        when {
            link == null -> Unit
            pageState == PageState.FAILED -> PlaybackFailure(
                title = stringResource(R.string.player_error_title),
                body = stringResource(R.string.player_error_body),
                onRetry = {
                    pageState = PageState.LOADING
                    useNative = false
                },
            )
            link.kind == StreamKind.HLS || useNative -> NativePlayer(
                url = if (useNative) link.directUrl ?: link.url else link.url,
                onReady = { pageState = PageState.PLAYING },
                onError = { pageState = PageState.FAILED },
            )
            else -> PagePlayer(
                url = link.url,
                blockAds = blockAds,
                onProbe = ::onProbe,
                onError = { tryNative() },
            )
        }

        // Nothing sits over the page: a two-pixel bar at the very top, and only while it loads.
        if (pageState == PageState.LOADING && probes < 4) {
            LinearProgressIndicator(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.dp),
                color = KoraAccent,
                trackColor = Color.Transparent,
            )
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

            // A hint he can dismiss, never a wall: the page underneath stays tappable.
            if (showHint && pageState != PageState.PLAYING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC14181E))
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.player_hint),
                        fontSize = 11.sp,
                        color = KoraTextDim,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            showHint = false
                            hintDismissed = true
                        },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.close),
                            tint = KoraTextDim,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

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

                Spacer(modifier = Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(R.string.player_block_ads),
                        fontSize = 11.sp,
                        color = KoraTextDim,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = blockAds,
                        onCheckedChange = { on ->
                            blockAds = on
                            settings.blockAds = on
                            // Takes effect at once: the page is rebuilt, with or without filtering.
                            probes = 0
                            useNative = false
                            pageState = PageState.LOADING
                        },
                        modifier = Modifier.scale(0.72f),
                    )
                }
                Text(
                    text = stringResource(R.string.player_block_ads_note),
                    fontSize = 10.sp,
                    color = KoraTextDim,
                )

                if (streams.size > 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                    val chipState = rememberLazyListState()
                    // The selected chip is always the one you can see, however many there are.
                    LaunchedEffect(index) { chipState.animateScrollToItem(index) }
                    LazyRow(
                        state = chipState,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(streams) { position, item ->
                            ServerChip(
                                label = item.label.ifBlank { "سيرفر ${position + 1}" },
                                selected = position == index,
                                onClick = {
                                    index = position
                                    useNative = false
                                    probes = 0
                                    showHint = false
                                    pageState = PageState.LOADING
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
private fun PlaybackFailure(title: String, body: String, onRetry: () -> Unit) {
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
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = body,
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
private fun PagePlayer(
    url: String,
    blockAds: Boolean,
    onProbe: (PageProbe) -> Unit,
    onError: () -> Unit,
) {
    // Keyed by url and the ad switch: a new server builds a fresh page, and flipping the switch
    // rebuilds the WebView with or without filtering.
    androidx.compose.runtime.key(url, blockAds) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(android.graphics.Color.BLACK)
                    ChromeParity.configure(this) { popupUrl ->
                        // A popup the page opened: only a player host is followed, and it opens in
                        // this same WebView so nothing ever leaves the app.
                        val host = runCatching { java.net.URI(popupUrl).host?.lowercase() }.getOrNull()
                        if (host != null && PlayerPolicy.isPlayerHost(host)) ChromeParity.load(this, popupUrl)
                        else Log.d("KoraPlayer", "popup refused")
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            if (newProgress >= 80) view?.let { probe(it, onProbe) }
                        }
                    }
                    webViewClient = PlayerPageClient(
                        onProbe = onProbe,
                        onError = onError,
                        blockAds = blockAds,
                    )
                    // A video can appear at any moment, including after a tap inside the page, so
                    // the watch keeps running for as long as this page is open.
                    val web = this
                    val watch = object : Runnable {
                        override fun run() {
                            // Stops by itself once the page is gone.
                            if (!web.isAttachedToWindow) return
                            probe(web, onProbe)
                            web.postDelayed(this, 1_500)
                        }
                    }
                    postDelayed(watch, 1_000)
                    ChromeParity.load(this, url)
                }
            },
        )
    }
}

/**
 * Starts their own player, without touching anything of ours: if a video element exists it calls
 * play() on it, and if there is none it clicks their own visible play control once. It never
 * touches the network, never reads tokens, and never skips or hides an ad: if their player runs an
 * ad first, the ad runs. It gives up after about eight seconds.
 */
private const val AUTOSTART_JS = """
(function(){
  if (window.__koraAuto) return;
  window.__koraAuto = true;
  var clicks = 0, ticks = 0;
  function visible(el){
    if(!el) return false;
    var r = el.getBoundingClientRect();
    var s = window.getComputedStyle(el);
    return r.width > 24 && r.height > 24 && s.display !== 'none' && s.visibility !== 'hidden' && s.opacity !== '0';
  }
  function control(){
    var list = document.querySelectorAll('button, [role="button"], #playBtn, .play, .play-btn, .big-play, .vjs-big-play-button, .plyr__control');
    for (var i = 0; i < list.length; i++) { if (visible(list[i])) return list[i]; }
    return null;
  }
  var timer = setInterval(function(){
    ticks++;
    var v = document.querySelector('video');
    if (v) {
      if (!v.paused) { clearInterval(timer); return; }
      try { v.play().catch(function(){}); } catch (e) {}
    } else if (clicks === 0) {
      var c = control();
      if (c) { clicks++; try { c.click(); } catch (e) {} }
    }
    if (ticks > 12) clearInterval(timer);
  }, 700);
})();
"""

/** Asks the page what it actually put on screen, so the app can say something instead of showing black. */
private const val PROBE_JS = """
(function(){
  try{
    var v=document.querySelector('video');
    var e=document.getElementById('error');
    return JSON.stringify({
      videos: document.querySelectorAll('video').length,
      ready: v ? (v.readyState||0) : -1,
      paused: v ? !!v.paused : true,
      error: e ? (getComputedStyle(e).display!=='none') : false
    });
  }catch(x){ return '{"videos":0,"ready":-1,"paused":true,"error":false}'; }
})();
"""

private fun probe(webView: WebView, onProbe: (PageProbe) -> Unit) {
    webView.evaluateJavascript(PROBE_JS) { raw ->
        val text = raw ?: return@evaluateJavascript
        val videos = Regex("\"videos\":(\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
        val ready = Regex("\"ready\":(-?\\d+)").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: -1
        val paused = text.contains("\"paused\":true")
        val error = text.contains("\"error\":true")
        onProbe(PageProbe(videos = videos, readyState = ready, paused = paused, showsError = error))
    }
}

/**
 * Keeps every navigation inside the player: the page's own hosts are allowed, anything else is
 * refused rather than opened in a browser. Ad and tracker hosts are cut at the network layer, while
 * the page's own scripts and its media requests are never touched.
 */
private class PlayerPageClient(
    private val onProbe: (PageProbe) -> Unit,
    private val onError: () -> Unit,
    private val blockAds: Boolean,
) : WebViewClient() {

    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
        val url = request.url.toString()
        if (PlayerPolicy.isInternalScheme(url)) return false
        val host = request.url.host?.lowercase() ?: return true
        val allowed = PlayerPolicy.isPlayerHost(host)
        if (!allowed) Log.d("KoraPlayer", "navigation refused")
        return !allowed
    }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val host = request.url.host?.lowercase() ?: return null
        if (request.isForMainFrame) return null
        if (PlayerPolicy.isMedia(request.url.toString())) return null
        if (blockAds && PlayerPolicy.isAdHost(host)) {
            Log.d("KoraPlayer", "ad request blocked")
            return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
        }
        return null
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) = Unit

    override fun onPageFinished(view: WebView, url: String) {
        if (blockAds) view.evaluateJavascript(PlayerPolicy.cleanupScript(), null)
        view.evaluateJavascript(AUTOSTART_JS, null)
        probe(view, onProbe)
        // The page builds its player after load, so ask again once it has had a moment.
        view.postDelayed({ probe(view, onProbe) }, 1_500)
        view.postDelayed({ probe(view, onProbe) }, 4_000)
    }

    override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
        if (request.isForMainFrame) {
            Log.d("KoraPlayer", "page error ${error.errorCode}")
            onError()
        }
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse,
    ) {
        if (request.isForMainFrame) {
            Log.d("KoraPlayer", "http ${errorResponse.statusCode}")
            onError()
        }
    }
}
