package com.youssef.kora.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.disk.DiskCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.youssef.kora.data.StreamKind
import com.youssef.kora.data.StreamLink
import com.youssef.kora.data.net.Http
import com.youssef.kora.ui.home.HomeScreen
import com.youssef.kora.ui.home.HomeViewModel
import com.youssef.kora.ui.player.PlayerScreen
import kotlinx.coroutines.delay
import okio.Path.Companion.toOkioPath

private const val REFRESH_INTERVAL_MS = 60_000L

@Composable
fun KoraApp() {
    // One image loader for the whole app: badges go through OkHttp with the same hard timeouts, and
    // they are cached on disk so a scroll back through the list does not hit the network again.
    setSingletonImageLoaderFactory { context ->
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { Http.client })) }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("badges").toOkioPath())
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
    }

    val viewModel: HomeViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(0) }
    var filterId by rememberSaveable { mutableStateOf("all") }
    var playing by remember { mutableStateOf<PlayRequest?>(null) }

    LaunchedEffect(Unit) {
        viewModel.load()
        while (true) {
            delay(REFRESH_INTERVAL_MS)
            viewModel.refresh(silent = true)
        }
    }

    val current = playing
    if (current != null) {
        BackHandler { playing = null }
        PlayerScreen(play = current, onBack = { playing = null })
    } else {
        HomeScreen(
            state = state,
            tab = tab,
            filterId = filterId,
            onTabChange = { tab = it },
            onFilterChange = { filterId = it },
            onRefresh = { viewModel.refresh() },
            onRetry = { viewModel.load() },
            onRetryChannels = { viewModel.refreshChannels() },
            onOpenMatch = { match ->
                playing = PlayRequest(
                    title = if (match.away.isBlank()) match.home else "${match.home} × ${match.away}",
                    subtitle = match.league,
                    streams = match.streams,
                    homeBadge = match.homeBadge,
                    awayBadge = match.awayBadge,
                )
            },
            onOpenChannel = { channel ->
                playing = PlayRequest(
                    title = channel.name,
                    subtitle = "",
                    streams = listOf(
                        StreamLink(id = channel.id, label = "بث", kind = StreamKind.HLS, url = channel.url),
                    ),
                )
            },
        )
    }
}
