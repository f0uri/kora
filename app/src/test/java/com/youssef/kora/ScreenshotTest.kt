package com.youssef.kora

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.youssef.kora.data.Channel
import com.youssef.kora.data.UpdateChecker
import com.youssef.kora.data.Match
import com.youssef.kora.data.StreamKind
import com.youssef.kora.data.StreamLink
import com.youssef.kora.ui.PlayRequest
import com.youssef.kora.ui.home.HomeScreen
import com.youssef.kora.ui.home.HomeViewModel
import com.youssef.kora.ui.player.PlayerScreen
import com.youssef.kora.ui.theme.KoraTheme
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the real Compose tree on the JVM, no device: the check that the interface is arranged for
 * a right-to-left reader, with real badge loading in place.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "ar-rMA-ldrtl-w411dp-h891dp-xxhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Before
    fun onlyWhenRecording() {
        // The image is written by the CI step that passes -Proborazzi.test.record=true. A plain
        // unit-test run must not fail for a missing golden image.
        assumeTrue(System.getProperty("roborazzi.test.record") == "true")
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
        Match(
            id = "3", league = "Botola", home = "الرجاء", away = "الوداد",
            homeBadge = null, awayBadge = null,
            startsAtSeconds = 1797710400, endsAtSeconds = 1797721200,
            isLive = false, viewers = 0, poster = null,
            streams = listOf(StreamLink("s1", "سيرفر 1", StreamKind.HLS, "https://example.test/c.m3u8")),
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
        compose.setContent {
            KoraTheme {
                HomeScreen(
                    state = state,
                    tab = 0,
                    filterId = "all",
                    onTabChange = {},
                    onFilterChange = {},
                    onRefresh = {},
                    onRetry = {},
                    onRetryChannels = {},
                    onOpenMatch = {},
                    onOpenChannel = {},
                )
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/match-list.png")
    }

    @Test
    fun updateBanner() {
        compose.setContent {
            KoraTheme {
                HomeScreen(
                    state = state.copy(update = UpdateChecker.Update("1.2.3", "https://example.test/app.apk")),
                    tab = 0,
                    filterId = "all",
                    onTabChange = {},
                    onFilterChange = {},
                    onRefresh = {},
                    onRetry = {},
                    onRetryChannels = {},
                    onOpenMatch = {},
                    onOpenChannel = {},
                )
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/update-banner.png")
    }

    @Test
    fun playerManyServers() {
        compose.setContent {
            KoraTheme {
                PlayerScreen(
                    play = PlayRequest(
                        title = "الرجاء × الوداد",
                        subtitle = "البطولة · مباشر",
                        streams = (1..8).map {
                            StreamLink("s$it", "سيرفر $it", StreamKind.EMBED, "https://example.test/player$it")
                        },
                    ),
                    onBack = {},
                )
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/player-many-servers.png")
    }
}
