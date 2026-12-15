package com.youssef.kora.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.youssef.kora.data.Match
import com.youssef.kora.ui.theme.KoraLive
import com.youssef.kora.ui.theme.KoraSurfaceHigh
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim
import com.youssef.kora.util.TimeText

private val BadgeSize = 18.dp

/** One match, built for scanning: the clock on the leading edge, the two teams stacked. */
@Composable
fun MatchRow(match: Match, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Clock(match)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TeamBadge(url = match.homeBadge, name = match.home)
                Spacer(modifier = Modifier.width(9.dp))
                Text(
                    text = match.home,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KoraText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (match.away.isNotBlank()) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TeamBadge(url = match.awayBadge, name = match.away)
                    Spacer(modifier = Modifier.width(9.dp))
                    Text(
                        text = match.away,
                        fontSize = 14.sp,
                        color = KoraTextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun Clock(match: Match) {
    Column(horizontalAlignment = Alignment.Start) {
        if (match.isLive) {
            Text(
                text = liveMinute(match),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraLive,
            )
        } else {
            Text(
                text = TimeText.clock(match.startsAtSeconds),
                fontSize = 12.sp,
                color = KoraTextDim,
            )
        }
    }
}

/** The feed has no match clock, so the minute is read from kick-off. */
private fun liveMinute(match: Match): String {
    val elapsed = (System.currentTimeMillis() / 1000L - match.startsAtSeconds).coerceAtLeast(0L)
    val minutes = (elapsed / 60L).coerceAtMost(120L)
    return "$minutes'"
}

/**
 * A club badge from the URL the feed carries. A neutral disc holds the space while it loads, so a
 * row never changes height; when the badge is missing or fails, the disc keeps the team's initials.
 */
@Composable
fun TeamBadge(url: String?, name: String, size: Dp = BadgeSize) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(KoraSurfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null && !failed) {
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size),
                onError = { failed = true },
            )
        } else {
            Text(
                text = initials(name),
                fontSize = (size.value * 0.36f).sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraTextDim,
                maxLines = 1,
            )
        }
    }
}

/** "مانشستر سيتي" → "م س", "Hull City" → "HC". */
fun initials(name: String): String {
    val words = name.trim().split(' ', '‏', '\u00A0').filter { it.isNotBlank() }
    if (words.isEmpty()) return "?"
    val letters = words.take(2).map { it.first() }
    return letters.joinToString("")
}
