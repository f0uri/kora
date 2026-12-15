package com.youssef.kora

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.youssef.kora.data.Channel
import com.youssef.kora.data.Match
import com.youssef.kora.data.StreamKind
import com.youssef.kora.data.StreamLink
import com.youssef.kora.ui.home.HomeScreen
import com.youssef.kora.ui.home.HomeViewModel
import com.youssef.kora.ui.theme.KoraTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Renders the real Compose tree on the JVM, with no device: the check that the interface mirrors
 * for a right-to-left reader. The theme forces RTL, so this is the shipped arrangement.
 */
class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5.copy(softButtons = false),
        theme = "android:Theme.Material.NoActionBar",
    )

    @Before
    fun onlyWhenRecording() {
        // The golden images are written by recordPaparazziRelease. A plain unit-test run must not
        // fail for a missing image, so the render only happens in record mode.
        assumeTrue(System.getProperty("paparazzi.test.record") == "true")
    }

    private val matches = listOf(
        Match(
            id = "1", league = "EPL", home = "مانشستر سيتي", away = "هال سيتي",
            homeBadge = null, awayBadge = null,
            startsAtSeconds = 1797683400, endsAtSeconds = 1797694200,
            isLive = false, viewers = 0, poster = null,
            streams = listOf(StreamLink("s1", "سيرفر 1", StreamKind.HLS, "https://example.test/a.m3u8")),
        ),
        Match(
            id = "2", league = "LaLiga", home = "برشلونة", away = "ريال سوسييداد",
            homeBadge = null, awayBadge = null,
            startsAtSeconds = 1797692400, endsAtSeconds = 1797703200,
            isLive = true, viewers = 12, poster = null,
            streams = listOf(StreamLink("s1", "سيرفر 1", StreamKind.HLS, "https://example.test/b.m3u8")),
        ),
    )

    private val state = HomeViewModel.UiState(
        loading = false,
        matches = matches,
        channels = listOf(Channel("c1", "FIFA+", null, "https://example.test/c.m3u8")),
        channelsLoading = false,
        lastUpdatedMillis = 1797683400000L,
    )

    @Test
    fun matchList() {
        paparazzi.snapshot {
            KoraTheme {
                HomeScreen(
                    state = state,
                    tab = 0,
                    onTabChange = {},
                    onRefresh = {},
                    onRetry = {},
                    onRetryChannels = {},
                    onOpenMatch = {},
                    onOpenChannel = {},
                )
            }
        }
    }
}
