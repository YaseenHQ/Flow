package io.github.aedev.flow.ui.screens.music.player

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aedev.flow.R
import io.github.aedev.flow.player.SleepTimerManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerTopBar(
    playingFrom: String,
    onBackClick: () -> Unit,
    onSleepTimerClick: () -> Unit = {},
    onMoreOptionsClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentColor: Color = Color.White,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    showSleepTimerAction: Boolean = true,
    showPlayingFrom: Boolean = true
) {
    CenterAlignedTopAppBar(
        title = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(R.string.now_playing),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = contentColor.copy(alpha = 0.9f)
                )
                if (showPlayingFrom) {
                    Text(
                        text = playingFrom,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.7f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.Filled.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.close),
                    modifier = Modifier.size(32.dp),
                    tint = contentColor
                )
            }
        },
        actions = {
            if (showSleepTimerAction) {
                IconButton(onClick = onSleepTimerClick) {
                    Icon(
                        imageVector = Icons.Outlined.Bedtime,
                        contentDescription = stringResource(R.string.sleep_timer),
                        tint = if (SleepTimerManager.isActive) activeColor else contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            IconButton(onClick = onMoreOptionsClick) {
                Icon(
                    Icons.Outlined.MoreVert,
                    stringResource(R.string.more_options),
                    tint = contentColor
                )
            }
        },
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = Color.Transparent
        ),
        modifier = modifier,
        windowInsets = WindowInsets(0, 0, 0, 0)
    )
}

@Composable
fun WideMusicPlayerTopBar(
    isVideoMode: Boolean,
    onBackClick: () -> Unit,
    onModeSelected: (Boolean) -> Unit,
    onMoreOptionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBackClick) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = stringResource(R.string.close),
                modifier = Modifier.size(30.dp),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
        ) {
            Row(
                modifier = Modifier.padding(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WideMusicModeLabel(
                    label = stringResource(R.string.song),
                    selected = !isVideoMode,
                    onClick = { onModeSelected(false) }
                )
                WideMusicModeLabel(
                    label = stringResource(R.string.video),
                    selected = isVideoMode,
                    onClick = { onModeSelected(true) }
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(onClick = {}) {
            Icon(
                imageVector = Icons.Outlined.Cast,
                contentDescription = stringResource(R.string.cast_to_tv),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = onMoreOptionsClick) {
            Icon(
                imageVector = Icons.Outlined.MoreVert,
                contentDescription = stringResource(R.string.more_options),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun WideMusicModeLabel(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)
        } else {
            androidx.compose.ui.graphics.Color.Transparent
        },
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (selected) 1f else 0.56f),
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
    }
}
