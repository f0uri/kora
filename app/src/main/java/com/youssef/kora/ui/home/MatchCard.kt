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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.youssef.kora.R
import com.youssef.kora.data.Match
import com.youssef.kora.ui.theme.KoraLive
import com.youssef.kora.ui.theme.KoraSurface
import com.youssef.kora.ui.theme.KoraSurfaceHigh
import com.youssef.kora.ui.theme.KoraText
import com.youssef.kora.ui.theme.KoraTextDim
import com.youssef.kora.util.TimeText

@Composable
fun MatchCard(match: Match, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(KoraSurface)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = TimeText.kickoff(match.startsAtSeconds),
                fontSize = 12.sp,
                color = KoraTextDim,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (match.isLive) LivePill()
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(match.homeBadge, match.home)
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = match.home,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = KoraText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            if (match.away.isNotBlank()) {
                Text(
                    text = "×",
                    fontSize = 12.sp,
                    color = KoraTextDim,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
                Text(
                    text = match.away,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KoraText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(9.dp))
                Badge(match.awayBadge, match.away)
            }
        }
    }
}

@Composable
private fun Badge(url: String?, name: String) {
    if (url != null) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(24.dp),
        )
    } else {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(KoraSurfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.take(1),
                fontSize = 11.sp,
                color = KoraTextDim,
            )
        }
    }
}

@Composable
private fun LivePill() {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(KoraLive.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(KoraLive),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.badge_live),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = KoraLive,
        )
    }
}
