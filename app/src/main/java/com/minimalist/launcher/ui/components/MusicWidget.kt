package com.minimalist.launcher.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.launcher.R
import com.minimalist.launcher.data.MediaState

@Composable
fun MusicWidget(
    state: MediaState?,
    artwork: ImageBitmap?,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasState = state != null
    val title = state?.title?.takeIf { it.isNotBlank() } ?: "Not playing"
    val artist = state?.artist?.takeIf { it.isNotBlank() } ?: if (hasState) "Unknown artist" else "Open a music app"
    val isPlaying = state?.isPlaying == true
    val buttonTint by animateColorAsState(
        targetValue = if (hasState) Color(0xFFF0F0F0) else Color(0xFF6E6E6E),
        animationSpec = tween(220),
        label = "musicButtonTint"
    )

    Column(
        modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Top: small album art on the left, title and artist on the right.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = artwork,
                    animationSpec = tween(260),
                    label = "musicArtwork"
                ) { art ->
                    if (art != null) {
                        Image(
                            bitmap = art,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_music_placeholder),
                            contentDescription = null,
                            tint = Color(0xFFBDBDBD),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                AutoScrollText(
                    text = title,
                    color = Color(0xFFF4F4F4),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                AutoScrollText(
                    text = artist,
                    color = Color(0xFFB0B0B0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal
                )
            }
        }

        // Bottom: skip back, pause/play, skip forward.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onPrevious,
                enabled = hasState,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_skip_previous),
                    contentDescription = "Skip back",
                    tint = buttonTint,
                    modifier = Modifier.size(21.dp)
                )
            }
            IconButton(
                onClick = onPlayPause,
                enabled = hasState,
                modifier = Modifier.size(36.dp)
            ) {
                Crossfade(
                    targetState = isPlaying,
                    animationSpec = tween(140),
                    label = "playPauseIcon"
                ) { playing ->
                    Icon(
                        painter = painterResource(
                            if (playing) R.drawable.ic_pause else R.drawable.ic_play
                        ),
                        contentDescription = if (playing) "Pause" else "Play",
                        tint = buttonTint,
                        modifier = Modifier.size(25.dp)
                    )
                }
            }
            IconButton(
                onClick = onNext,
                enabled = hasState,
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_skip_next),
                    contentDescription = "Skip forward",
                    tint = buttonTint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AutoScrollText(
    text: String,
    color: Color,
    fontSize: androidx.compose.ui.unit.TextUnit,
    fontWeight: FontWeight
) {
    Text(
        text = text,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        style = HomeTextStyle,
        modifier = Modifier
            .fillMaxWidth()
            .basicMarquee(
                iterations = Int.MAX_VALUE,
                initialDelayMillis = 1100,
                velocity = 24.dp
            )
    )
}
