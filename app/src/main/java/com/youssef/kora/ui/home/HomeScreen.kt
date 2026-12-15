package com.youssef.kora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.youssef.kora.data.LeagueFilter
import com.youssef.kora.data.Match
import com.youssef.kora.ui.theme.KoraAccent
import com.youssef.kora.ui.theme.KoraBackground
import com.youssef.kora.ui.theme.KoraBar
import com.youssef.kora.ui.theme.KoraLine
import com.youssef.kora.ui.theme.KoraLive
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim
import com.youssef.kora.util.TimeText

const val TAB_MATCHES = 0
const val TAB_CHANNELS = 1
const val TAB_LIVE = 2

@Composable
fun HomeScreen(
    state: HomeViewModel.UiState,
    tab: Int,
    filterId: String,
    onTabChange: (Int) -> Unit,
    onFilterChange: (String) -> Unit,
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
        TopBar(state = state, onRefresh = onRefresh)
        Box(modifier = Modifier.weight(1f)) {
            when (tab) {
                TAB_CHANNELS -> ChannelsTab(
                    state = state,
                    onRetry = onRetryChannels,
                    onOpenChannel = onOpenChannel,
                )
                else -> {
                    val filter = if (tab == TAB_LIVE) LeagueFilter.all else LeagueFilter.byId(filterId)
                    Column {
                        if (tab == TAB_MATCHES) {
                            FilterChips(selected = filter.id, onSelect = onFilterChange)
                        }
                        MatchList(
                            state = state,
                            filter = filter,
                            liveOnly = tab == TAB_LIVE,
                            onRetry = onRetry,
                            onOpenMatch = onOpenMatch,
                            onShowAll = { onFilterChange(LeagueFilter.all.id) },
                        )
                    }
                }
            }
        }
        BottomBar(tab = tab, onTabChange = onTabChange)
    }
}

@Composable
private fun TopBar(state: HomeViewModel.UiState, onRefresh: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 10.dp, top = 14.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 21.sp,
                fontWeight = FontWeight.Bold,
                color = KoraText,
            )
            val updated = state.lastUpdatedMillis
            val subtitle = when {
                state.refreshing -> stringResource(R.string.refreshing)
                updated != null -> stringResource(R.string.updated_at, TimeText.clock(updated / 1000L))
                else -> stringResource(R.string.today)
            }
            Text(text = subtitle, fontSize = 11.sp, color = KoraTextDim)
        }
        IconButton(onClick = onRefresh) {
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = stringResource(R.string.retry),
                tint = KoraTextDim,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun FilterChips(selected: String, onSelect: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        LeagueFilter.chips.forEach { chip ->
            val on = chip.id == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) KoraAccent else KoraBackground)
                    .clickable { onSelect(chip.id) }
                    .padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Text(
                    text = chip.label,
                    fontSize = 12.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) KoraBackground else KoraTextDim,
                )
            }
        }
    }
}

@Composable
private fun MatchList(
    state: HomeViewModel.UiState,
    filter: LeagueFilter,
    liveOnly: Boolean,
    onRetry: () -> Unit,
    onOpenMatch: (Match) -> Unit,
    onShowAll: () -> Unit,
) {
    val source = if (liveOnly) state.matches.filter { it.isLive } else state.matches
    val items = remember(source, filter) { MatchSections.build(source, filter) }
    val nowSeconds = remember(source) { System.currentTimeMillis() / 1000L }

    when {
        state.loading && state.matches.isEmpty() -> Loading()
        state.matches.isEmpty() && state.matchesFailed -> Failure(
            title = stringResource(R.string.error_title),
            body = stringResource(R.string.error_body),
            onRetry = onRetry,
        )
        items.isEmpty() && liveOnly -> Empty(
            title = stringResource(R.string.no_live_title),
            body = MatchSections.nextMatch(state.matches, nowSeconds)?.let { next ->
                stringResource(R.string.no_live_body, if (next.away.isBlank()) next.home else "${next.home} × ${next.away}")
            } ?: stringResource(R.string.empty_body),
        )
        items.isEmpty() -> Empty(
            title = stringResource(R.string.filter_empty_title, filter.label),
            body = stringResource(R.string.filter_empty_body),
            action = stringResource(R.string.show_all) to onShowAll,
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 2.dp, bottom = 24.dp),
        ) {
            items(
                items = items,
                key = { item ->
                    when (item) {
                        is MatchItem.Day -> "day-${item.label}"
                        is MatchItem.Group -> "group-${item.country}-${item.league}"
                        is MatchItem.Row -> "match-${item.match.id}"
                    }
                },
            ) { item ->
                when (item) {
                    is MatchItem.Day -> DayHeader(item.label)
                    is MatchItem.Group -> GroupHeader(item)
                    is MatchItem.Row -> MatchRow(item.match) { onOpenMatch(item.match) }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(label: String) {
    Text(
        text = label,
        fontSize = 11.sp,
        color = KoraTextDim,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
    )
}

@Composable
private fun GroupHeader(group: MatchItem.Group) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (group.live) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(KoraLive),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(text = group.country, fontSize = 10.5.sp, color = KoraTextDim)
        Text(text = " · ", fontSize = 10.5.sp, color = KoraTextDim)
        Text(
            text = group.league,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (group.live) KoraText else KoraText,
        )
        Spacer(modifier = Modifier.width(7.dp))
        Text(text = group.count.toString(), fontSize = 10.sp, color = KoraTextDim)
        Spacer(modifier = Modifier.width(10.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(KoraLine),
        )
    }
}

@Composable
private fun BottomBar(tab: Int, onTabChange: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KoraBar)
            .navigationBarsPadding()
            .padding(vertical = 8.dp),
    ) {
        BarItem(
            label = stringResource(R.string.tab_matches),
            selected = tab == TAB_MATCHES,
            modifier = Modifier.weight(1f),
        ) { onTabChange(TAB_MATCHES) }
        BarItem(
            label = stringResource(R.string.tab_channels),
            selected = tab == TAB_CHANNELS,
            modifier = Modifier.weight(1f),
        ) { onTabChange(TAB_CHANNELS) }
        BarItem(
            label = stringResource(R.string.tab_live),
            selected = tab == TAB_LIVE,
            modifier = Modifier.weight(1f),
        ) { onTabChange(TAB_LIVE) }
    }
}

@Composable
private fun BarItem(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(if (selected) KoraAccent else KoraBar),
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) KoraAccent else KoraTextDim,
        )
    }
}

@Composable
fun Loading() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = KoraAccent, strokeWidth = 2.dp, modifier = Modifier.size(26.dp))
    }
}

@Composable
fun Empty(
    title: String,
    body: String,
    action: Pair<String, () -> Unit>? = null,
) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 36.dp),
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
            Text(text = body, fontSize = 12.5.sp, color = KoraTextDim, textAlign = TextAlign.Center)
            if (action != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(KoraAccent)
                        .clickable(onClick = action.second)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = action.first,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KoraBackground,
                    )
                }
            }
        }
    }
}

@Composable
fun Failure(title: String, body: String, onRetry: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.padding(horizontal = 36.dp),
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
            Text(text = body, fontSize = 12.5.sp, color = KoraTextDim, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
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
        }
    }
}
