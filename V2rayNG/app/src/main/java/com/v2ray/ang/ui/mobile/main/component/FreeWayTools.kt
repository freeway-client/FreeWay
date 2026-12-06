package com.v2ray.ang.ui.mobile.main.component

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import com.v2ray.ang.AppConfig
import com.v2ray.ang.util.LogUtil
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.v2ray.ang.R
import com.v2ray.ang.handler.SpeedtestManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

//region Network self-check

private enum class CheckStatus { RUNNING, OK, FAIL, SKIPPED }

private data class SelfCheckRow(
    @StringRes val labelRes: Int,
    val status: CheckStatus = CheckStatus.RUNNING,
    val detail: String? = null
)

/**
 * One-tap diagnosis: local network, DNS, direct internet, then (when the
 * service is running) the proxy path and its exit info. Each row resolves
 * independently so the user can see exactly which layer is broken.
 */
@Composable
fun NetworkSelfCheckDialog(
    isRunning: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var rows by remember {
        mutableStateOf(
            listOf(
                SelfCheckRow(R.string.freeway_check_network),
                SelfCheckRow(R.string.freeway_check_dns),
                SelfCheckRow(R.string.freeway_check_direct),
                SelfCheckRow(R.string.freeway_check_proxy),
                SelfCheckRow(R.string.freeway_check_exit)
            )
        )
    }

    fun update(index: Int, status: CheckStatus, detail: String? = null) {
        rows = rows.toMutableList().also { it[index] = it[index].copy(status = status, detail = detail) }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) {
            val connected = isNetworkConnected(context)
            update(0, if (connected) CheckStatus.OK else CheckStatus.FAIL)

            val dnsMs = SpeedtestManager.checkDns()
            update(1, if (dnsMs >= 0) CheckStatus.OK else CheckStatus.FAIL, dnsMs.takeIf { it >= 0 }?.let { "$it ms" })

            val directMs = SpeedtestManager.checkHttp204(throughProxy = false)
            update(2, if (directMs >= 0) CheckStatus.OK else CheckStatus.FAIL, directMs.takeIf { it >= 0 }?.let { "$it ms" })

            if (!isRunning) {
                update(3, CheckStatus.SKIPPED)
                update(4, CheckStatus.SKIPPED)
            } else {
                val proxyMs = SpeedtestManager.checkHttp204(throughProxy = true)
                update(3, if (proxyMs >= 0) CheckStatus.OK else CheckStatus.FAIL, proxyMs.takeIf { it >= 0 }?.let { "$it ms" })

                val exit = SpeedtestManager.getRemoteIPInfo()
                if (exit == null) {
                    update(4, CheckStatus.FAIL)
                } else {
                    val detail = listOfNotNull(exit.ipAddress, exit.country)
                        .joinToString(" · ")
                        .ifBlank { null }
                    update(4, CheckStatus.OK, detail)
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.freeway_tool_self_check)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                rows.forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(row.labelRes),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        when (row.status) {
                            CheckStatus.RUNNING -> CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            CheckStatus.OK -> Text(
                                text = row.detail ?: stringResource(R.string.freeway_check_ok),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            CheckStatus.FAIL -> Text(
                                text = stringResource(R.string.freeway_check_fail),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            CheckStatus.SKIPPED -> Text(
                                text = stringResource(R.string.freeway_check_not_running),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

private fun isNetworkConnected(context: Context): Boolean {
    val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        ?: return false
    val network = manager.activeNetwork ?: return false
    val capabilities = manager.getNetworkCapabilities(network) ?: return false
    return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

//endregion

//region Battery keep-alive guide

fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        ?: return false
    return powerManager.isIgnoringBatteryOptimizations(context.packageName)
}

/** Opens the system screen where the user can exempt FreeWay from battery optimization. */
fun openBatteryOptimizationSettings(context: Context) {
    try {
        context.startActivity(
            Intent(
                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                Uri.parse("package:${context.packageName}")
            )
        )
    } catch (e: Exception) {
        LogUtil.e(AppConfig.TAG, "Battery optimization request failed: ${e.message}")
        try {
            context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        } catch (e2: Exception) {
            LogUtil.e(AppConfig.TAG, "Battery optimization settings failed: ${e2.message}")
        }
    }
}

@Composable
fun BatteryGuideDialog(
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.freeway_tool_battery)) },
        text = {
            Text(
                text = stringResource(R.string.freeway_battery_message),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = onOpenSettings) {
                Text(stringResource(R.string.freeway_battery_open))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

//endregion

//region Download speed test

@Composable
fun DownloadSpeedTestDialog(
    isRunning: Boolean,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var testing by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<SpeedtestManager.DownloadSpeedResult?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.freeway_tool_speed_test)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.freeway_speed_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val current = result
                when {
                    testing -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.freeway_speed_running),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 10.dp)
                        )
                    }
                    current != null && current.error == null && current.bytesRead > 0 -> {
                        Text(
                            text = "%.1f Mbps".format(current.mbps),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = stringResource(
                                if (current.throughProxy) R.string.freeway_speed_via_proxy
                                else R.string.freeway_speed_direct
                            ) + " · " + "%.1f MB".format(current.bytesRead / 1_000_000.0),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    current != null -> Text(
                        text = stringResource(R.string.freeway_speed_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !testing,
                onClick = {
                    testing = true
                    result = null
                    scope.launch {
                        val measured = withContext(Dispatchers.IO) {
                            SpeedtestManager.measureDownloadSpeed(throughProxy = isRunning)
                        }
                        result = measured
                        testing = false
                    }
                }
            ) { Text(stringResource(R.string.freeway_speed_start)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_close)) }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

//endregion

//region FAQ

private val faqEntries = listOf(
    R.string.freeway_faq_q1 to R.string.freeway_faq_a1,
    R.string.freeway_faq_q2 to R.string.freeway_faq_a2,
    R.string.freeway_faq_q3 to R.string.freeway_faq_a3,
    R.string.freeway_faq_q4 to R.string.freeway_faq_a4,
    R.string.freeway_faq_q5 to R.string.freeway_faq_a5,
    R.string.freeway_faq_q6 to R.string.freeway_faq_a6
)

@Composable
fun FreeWayFaqDialog(onDismiss: () -> Unit) {
    var expandedIndex by remember { mutableStateOf(0) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(stringResource(R.string.action_close))
                    }
                    Text(
                        text = stringResource(R.string.freeway_tool_faq),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(faqEntries) { index, (questionRes, answerRes) ->
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .clickable { expandedIndex = if (expandedIndex == index) -1 else index }
                                    .padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = stringResource(questionRes),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        painter = painterResource(R.drawable.ic_expand_more_24dp),
                                        contentDescription = null
                                    )
                                }
                                if (expandedIndex == index) {
                                    Text(
                                        text = stringResource(answerRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

//endregion
