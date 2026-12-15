package com.youssef.kora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.youssef.kora.R
import com.youssef.kora.data.Channel
import com.youssef.kora.data.Match
import com.youssef.kora.ui.theme.KoraAccent
import com.youssef.kora.ui.theme.KoraBackground
import com.youssef.kora.ui.theme.KoraLive
import com.youssef.kora.ui.theme.KoraSurface
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim
import com.youssef.kora.util.TimeText

@Composable
fun HomeScreen(
    state: HomeViewModel.UiState,
    tab: Int,
    onTabChange: (Int) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onRetryChannels: () -> Unit,
    onOpenMatch: (Match) -> Unit,
    onOpenChannel: (Channel) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(KoraBackground)
            .statusBarsPadding(),
    ) {
        Header(state = state, onRefresh = onRefresh)
        Tabs(tab = tab, onTabChange = onTabChange)
        Box(modifier = Modifier.fillMaxSize()) {
            when (tab) {
                0 -> MatchesTab(state = state, onRetry = onRetry, onOpenMatch = onOpenMatch)
                else -> ChannelsTab(state = state, onRetry = onRetryChannels, onOpenChannel = onOpenChannel)
            }
        }
    }
}

@Composable
private fun Header(state: HomeViewModel.UiState, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 18.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = KoraText,
            )
            val updated = state.lastUpdatedMillis
            val subtitle = when {
                state.refreshing -> stringResource(R.string.refreshing)
                updated != null -> stringResource(R.string.updated_at, TimeText.clock(updated / 1000L))
                else -> ""
            }
            if (subtitle.isNotEmpty()) {
                Text(text = subtitle, fontSize = 12.sp, color = KoraTextDim)
            }
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.retry),
                tint = KoraTextDim,
            )
        }
    }
}

@Composable
private fun Tabs(tab: Int, onTabChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TabPill(text = stringResource(R.string.tab_matches), selected = tab == 0) { onTabChange(0) }
        TabPill(text = stringResource(R.string.tab_channels), selected = tab == 1) { onTabChange(1) }
    }
}

@Composable
private fun TabPill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) KoraSurface else KoraBackground)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
    ) {
        Text(
            text = text,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) KoraText else KoraTextDim,
        )
    }
}

@Composable
private fun MatchesTab(
    state: HomeViewModel.UiState,
    onRetry: () -> Unit,
    onOpenMatch: (Match) -> Unit,
) {
    val items = remember(state.matches) { MatchSections.build(state.matches) }
    val nowSeconds = remember(state.matches) { System.currentTimeMillis() / 1000L }

    when {
        state.loading && state.matches.isEmpty() -> Loading()
        state.matches.isEmpty() && state.matchesFailed -> Failure(
            title = stringResource(R.string.error_title),
            body = stringResource(R.string.error_body),
            onRetry = onRetry,
        )
        state.matches.isEmpty() -> Empty(
            title = stringResource(R.string.empty_title),
            body = stringResource(R.string.empty_body),
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
        ) {
            if (MatchSections.liveCount(state.matches) == 0) {
                item(key = "no-live") {
                    val next = MatchSections.nextMatch(state.matches, nowSeconds)
                    NoLiveNotice(
                        nextText = next?.let { match ->
                            if (match.away.isBlank()) match.home else "${match.home} × ${match.away}"
                        },
                    )
                }
            }
            items(
                items = items,
                key = { item ->
                    when (item) {
                        is MatchItem.Section -> "section-${item.league}"
                        is MatchItem.Row -> "match-${item.match.id}"
                    }
                },
            ) { item ->
                when (item) {
                    is MatchItem.Section -> SectionHeader(item)
                    is MatchItem.Row -> MatchCard(match = item.match, onClick = { onOpenMatch(item.match) })
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(section: MatchItem.Section) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (section.live) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(KoraLive),
            )
            Spacer(modifier = Modifier.width(7.dp))
        }
        Text(
            text = section.league,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (section.live) KoraText else KoraTextDim,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = section.count.toString(), fontSize = 11.sp, color = KoraTextDim)
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(KoraSurface),
        )
    }
}

@Composable
private fun NoLiveNotice(nextText: String?) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(KoraSurface)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = stringResource(R.string.no_live_title),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = KoraText,
        )
        if (nextText != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.no_live_body, nextText),
                fontSize = 12.sp,
                color = KoraTextDim,
            )
        }
    }
}

@Composable
fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = KoraAccent, strokeWidth = 2.dp, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = stringResource(R.string.player_loading), fontSize = 12.sp, color = KoraTextDim)
        }
    }
}

@Composable
fun Empty(title: String, body: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = body, fontSize = 13.sp, color = KoraTextDim, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun Failure(title: String, body: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraText,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = body, fontSize = 13.sp, color = KoraTextDim, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(KoraAccent)
                    .clickable(onClick = onRetry)
                    .padding(horizontal = 22.dp, vertical = 11.dp),
            ) {
                Text(
                    text = stringResource(R.string.retry),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KoraBackground,
                )
            }
        }
    }
}
