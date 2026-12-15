package com.youssef.kora.ui.player

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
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
import com.youssef.kora.ui.theme.KoraBackground
import com.youssef.kora.ui.theme.KoraSurface
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim

@OptIn(UnstableApi::class)
@Composable
fun PlayerScreen(play: PlayRequest, onBack: () -> Unit) {
    val context = LocalContext.current
    val streams = play.streams
    var index by remember(play) { mutableIntStateOf(0) }
    var failed by remember(play) { mutableStateOf(streams.isEmpty()) }
    var buffering by remember(play) { mutableStateOf(true) }
    val current: StreamLink? = streams.getOrNull(index)

    val player = remember(play) {
        val dataSource = DefaultHttpDataSource.Factory()
            .setUserAgent(Http.USER_AGENT)
            .setDefaultRequestProperties(Http.streamHeaders)
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
            .apply { playWhenReady = true }
    }

    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    DisposableEffect(player, streams.size) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                buffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) failed = false
            }

            override fun onPlayerError(error: PlaybackException) {
                // One dead server must not end the session: walk to the next one, and only give up
                // when every feed has been tried.
                if (index + 1 < streams.size) {
                    index += 1
                } else {
                    failed = true
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(current?.url) {
        val link = current ?: return@LaunchedEffect
        failed = false
        buffering = true
        if (link.kind == StreamKind.HLS) {
            player.setMediaItem(MediaItem.fromUri(link.url))
            player.prepare()
            player.play()
        } else {
            player.stop()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KoraBackground)
            .systemBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black),
        ) {
            if (current != null && current.kind == StreamKind.EMBED && !failed) {
                WebPlayer(url = current.url, onError = { failed = true })
            } else if (!failed) {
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

            if (buffering && !failed && current?.kind == StreamKind.HLS) {
                CircularProgressIndicator(
                    color = KoraAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(26.dp),
                )
            }

            if (failed) {
                PlaybackFailure(
                    modifier = Modifier.fillMaxSize(),
                    onRetry = {
                        index = 0
                        failed = streams.isEmpty()
                        buffering = true
                        if (current?.kind == StreamKind.HLS) {
                            player.setMediaItem(MediaItem.fromUri(current.url))
                            player.prepare()
                            player.play()
                        }
                    },
                    onOpenExternal = current?.let { link ->
                        { openExternally(context, link.url) }
                    },
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopStart),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White,
                    )
                }
            }
        }

        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (play.homeBadge != null || play.awayBadge != null) {
                    TeamBadge(url = play.homeBadge, name = play.title, size = 30.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = play.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KoraText,
                    )
                    if (play.subtitle.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = play.subtitle, fontSize = 12.sp, color = KoraTextDim)
                    }
                }
                if (play.homeBadge != null || play.awayBadge != null) {
                    Spacer(modifier = Modifier.width(10.dp))
                    TeamBadge(url = play.awayBadge, name = play.title, size = 30.dp)
                }
            }

            if (streams.size > 1) {
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.player_servers),
                    fontSize = 12.sp,
                    color = KoraTextDim,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    streams.forEachIndexed { position, link ->
                        ServerChip(
                            label = link.label.ifBlank { "سيرفر ${position + 1}" },
                            selected = position == index,
                            onClick = {
                                index = position
                                failed = false
                            },
                        )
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
            .clip(RoundedCornerShape(50))
            .background(if (selected) KoraAccent else KoraSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) KoraBackground else KoraTextDim,
        )
    }
}

@Composable
private fun PlaybackFailure(
    modifier: Modifier = Modifier,
    onRetry: () -> Unit,
    onOpenExternal: (() -> Unit)?,
) {
    Box(modifier = modifier.background(Color.Black), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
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
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KoraAccent)
                        .clickable(onClick = onRetry)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                ) {
                    Text(
                        text = stringResource(R.string.retry),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KoraBackground,
                    )
                }
                if (onOpenExternal != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(KoraSurface)
                            .clickable(onClick = onOpenExternal)
                            .padding(horizontal = 18.dp, vertical = 9.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.player_open_external),
                            fontSize = 12.sp,
                            color = KoraText,
                        )
                    }
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPlayer(url: String, onError: () -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            WebView(ctx).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                settings.mediaPlaybackRequiresUserGesture = false
                webViewClient = object : WebViewClient() {
                    override fun onReceivedError(
                        view: WebView?,
                        errorCode: Int,
                        description: String?,
                        failingUrl: String?,
                    ) {
                        onError()
                    }
                }
                loadUrl(url)
            }
        },
        update = { webView ->
            if (webView.url != url) webView.loadUrl(url)
        },
    )
}

private fun openExternally(context: android.content.Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
