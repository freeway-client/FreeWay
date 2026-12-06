package com.v2ray.ang.ui.mobile.main.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.v2ray.ang.R
import com.v2ray.ang.extension.toSpeedString
import com.v2ray.ang.extension.toTrafficString
import com.v2ray.ang.freeway.TrafficSessionAccumulator
import com.v2ray.ang.ui.mobile.compose.colorPing
import com.v2ray.ang.ui.mobile.compose.colorPingRed
import com.v2ray.ang.ui.mobile.main.TrafficUiState
import kotlinx.coroutines.delay

/**
 * Home hero card: connection status, the big round connect button as the
 * centerpiece, and the currently selected node underneath. Tapping the
 * status text tests the current server (the old bottom bar's behavior).
 */
@Composable
internal fun FreeWayConnectCard(
    displayText: String,
    isRunning: Boolean,
    selectedRow: ServerRowUiModel?,
    onToggle: () -> Unit,
    onTestCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = displayText,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .semantics { contentDescription = displayText }
                    .clickable { onTestCurrent() }
            )
            Spacer(Modifier.height(14.dp))
            ConnectButton(isRunning = isRunning, onToggle = onToggle)
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.freeway_current_node),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (selectedRow == null) {
                Text(
                    text = stringResource(R.string.freeway_no_node),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 2.dp)
                )
            } else {
                Text(
                    text = selectedRow.remarks,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedRow.typeDescription,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (selectedRow.testDelayMillis != 0L) {
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                R.string.server_test_delay_value,
                                selectedRow.testDelayMillis
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selectedRow.testDelayMillis < 0L) colorPingRed else colorPing
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConnectButton(isRunning: Boolean, onToggle: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val gradient = if (isRunning) {
        Brush.linearGradient(listOf(colors.tertiary, colors.secondary))
    } else {
        Brush.linearGradient(listOf(colors.primary, colors.tertiary))
    }
    Box(contentAlignment = Alignment.Center) {
        if (isRunning) {
            val transition = rememberInfiniteTransition(label = "connectPulse")
            val scale by transition.animateFloat(
                initialValue = 1f,
                targetValue = 1.28f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1600),
                    repeatMode = RepeatMode.Restart
                ),
                label = "connectPulseScale"
            )
            val alpha by transition.animateFloat(
                initialValue = 0.35f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1600),
                    repeatMode = RepeatMode.Restart
                ),
                label = "connectPulseAlpha"
            )
            Box(
                modifier = Modifier
                    .size(120.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        this.alpha = alpha
                    }
                    .clip(CircleShape)
                    .background(colors.tertiary)
            )
        }
        Box(
            modifier = Modifier
                .size(120.dp)
                .shadow(elevation = 6.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(gradient)
                .clickable { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(
                    if (isRunning) R.drawable.ic_stop_24dp else R.drawable.ic_play_24dp
                ),
                contentDescription = stringResource(
                    if (isRunning) R.string.acc_stop else R.string.acc_start
                ),
                tint = Color.White,
                modifier = Modifier.size(46.dp)
            )
        }
        // FreeWay ✧ badge riding on the button's rim.
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-6).dp, y = 6.dp)
                .size(30.dp)
                .shadow(elevation = 3.dp, shape = CircleShape)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_freeway_sparkle),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

/**
 * Live traffic card: current up/down rates, this session's up/down totals and
 * the connection duration. Fed by daemon broadcasts via [TrafficUiState];
 * after a disconnect it keeps the last session's totals with zero rates.
 */
@Composable
fun FreeWayTrafficCard(
    traffic: TrafficUiState,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(traffic.isRunning, traffic.sessionStartMillis) {
        while (traffic.isRunning && traffic.sessionStartMillis > 0L) {
            nowMillis = System.currentTimeMillis()
            delay(1000)
        }
    }
    val durationText = if (traffic.sessionStartMillis > 0L) {
        TrafficSessionAccumulator.formatDuration(
            (nowMillis - traffic.sessionStartMillis) / 1000
        )
    } else {
        TrafficSessionAccumulator.formatDuration(0)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TrafficStat(
                    label = "↑ " + stringResource(R.string.freeway_upload),
                    value = traffic.upRateBps.toSpeedString(),
                    modifier = Modifier.weight(1f)
                )
                TrafficStat(
                    label = "↓ " + stringResource(R.string.freeway_download),
                    value = traffic.downRateBps.toSpeedString(),
                    modifier = Modifier.weight(1f)
                )
                TrafficStat(
                    label = stringResource(R.string.freeway_duration),
                    value = durationText,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TrafficStat(
                    label = "↑ " + stringResource(R.string.freeway_upload),
                    value = traffic.totalUpBytes.toTrafficString(),
                    modifier = Modifier.weight(1f)
                )
                TrafficStat(
                    label = "↓ " + stringResource(R.string.freeway_download),
                    value = traffic.totalDownBytes.toTrafficString(),
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun TrafficStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** Subscription card for the selected group, with its own update action. */
@Composable
fun FreeWaySubscriptionCard(
    groupName: String,
    onUpdate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_freeway_sparkle),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = groupName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 10.dp)
            )
            TextButton(onClick = onUpdate) {
                Icon(
                    painter = painterResource(R.drawable.ic_refresh_24dp),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = stringResource(R.string.freeway_update_sub),
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
        }
    }
}
