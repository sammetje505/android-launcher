package com.minimalist.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.minimalist.launcher.R
import com.minimalist.launcher.data.MediaAction
import com.minimalist.launcher.data.MediaState

@Composable
fun MediaPlayerWidget(
    mediaState: MediaState?,
    onAction: (MediaAction) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    mediaState?.let { state ->
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(96.dp)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .background(
                    Color(0xFF1A1A2E),
                    RoundedCornerShape(16.dp)
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.padding(32.dp).background(Color.Gray)) {}

                Column(
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = state.title.takeIf { it.isNotBlank() } ?: "Unknown Track",
                        fontSize = 14.sp,
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        text = state.artist.takeIf { it.isNotBlank() } ?: "Unknown Artist",
                        fontSize = 12.sp,
                        color = Color.LightGray,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(onClick = { if (MediaAction.PREVIOUS in state.actions) onAction(MediaAction.PREVIOUS) }, enabled = MediaAction.PREVIOUS in state.actions) {
                        Icon(painterResource(id = R.drawable.ic_skip_previous), contentDescription = "Previous", tint = Color.White)
                    }

                    IconButton(onClick = { onAction(MediaAction.PLAY_PAUSE) }) {
                        Icon(
                            painterResource(id = if (state.isPlaying) R.drawable.ic_pause else R.drawable.ic_play),
                            contentDescription = if (state.isPlaying) "Pause" else "Play",
                            tint = Color(0xFFEAEAEA)
                        )
                    }

                    IconButton(onClick = { if (MediaAction.NEXT in state.actions) onAction(MediaAction.NEXT) }, enabled = MediaAction.NEXT in state.actions) {
                        Icon(painterResource(id = R.drawable.ic_skip_next), contentDescription = "Next", tint = Color.White)
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(painterResource(id = R.drawable.ic_close), contentDescription = "Dismiss", tint = Color.Gray)
                    }
                }
            }
        }
    }
}