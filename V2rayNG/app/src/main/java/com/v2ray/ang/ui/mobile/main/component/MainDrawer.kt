package com.v2ray.ang.ui.mobile.main.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.v2ray.ang.AppConfig
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.enums.RoutingType
import com.v2ray.ang.extension.toast
import com.v2ray.ang.handler.MmkvManager
import com.v2ray.ang.handler.MmkvManager.rememberMmkvBool
import com.v2ray.ang.handler.SettingsManager
import com.v2ray.ang.ui.mobile.compose.verticalScrollbar
import com.v2ray.ang.ui.mobile.main.MainAction

enum class MainDestination(@DrawableRes val iconRes: Int, @StringRes val labelRes: Int) {
    Subscriptions(R.drawable.ic_subscriptions_24dp, R.string.title_sub_setting),
    PerAppProxy(R.drawable.ic_per_apps_24dp, R.string.per_app_proxy_settings),
    Routing(R.drawable.ic_routing_24dp, R.string.routing_settings_title),
    UserAssets(R.drawable.ic_file_24dp, R.string.title_user_asset_setting),
    Settings(R.drawable.ic_settings_24dp, R.string.title_settings),
    Logcat(R.drawable.ic_logcat_24dp, R.string.title_logcat),
    CheckUpdate(R.drawable.ic_check_update_24dp, R.string.update_check_for_update),
    BackupRestore(R.drawable.ic_restore_24dp, R.string.title_configuration_backup_restore),
    About(R.drawable.ic_about_24dp, R.string.title_about)
}

/** Full destination list used by the TV drawer (the mobile drawer has its own card layout). */
internal val primaryDrawerItems = listOf(
    MainDestination.Subscriptions,
    MainDestination.PerAppProxy,
    MainDestination.Routing,
    MainDestination.UserAssets,
    MainDestination.Settings
)

internal val drawerItems = primaryDrawerItems + listOf(
    MainDestination.Logcat,
    MainDestination.CheckUpdate,
    MainDestination.BackupRestore,
    MainDestination.About
)

/** Non-navigation drawer tools, hosted as dialogs by the main screen. */
enum class DrawerTool {
    SelfCheck,
    SpeedTest,
    Faq
}

/**
 * FreeWay three-way routing mode. Rule and Global map onto the bundled
 * preset rulesets; Custom leaves the user's own rulesets untouched and
 * opens the per-app proxy page, from which the routing settings are also
 * reachable.
 */
enum class FreeWayRoutingMode(
    val prefValue: String,
    @StringRes val labelRes: Int,
    val presetType: RoutingType?
) {
    Rule("rule", R.string.freeway_mode_rule, RoutingType.WHITE),
    Global("global", R.string.freeway_mode_global, RoutingType.GLOBAL),
    Custom("custom", R.string.freeway_mode_custom, null);

    companion object {
        fun fromPref(value: String?): FreeWayRoutingMode =
            entries.firstOrNull { it.prefValue == value } ?: Rule
    }
}

@Composable
fun MainDrawerContent(
    drawerState: DrawerState,
    isRunning: Boolean,
    onNavigate: (MainDestination) -> Unit,
    onAction: (MainAction) -> Unit,
    onTool: (DrawerTool) -> Unit,
    onBatteryGuide: () -> Unit,
    onRequestServiceRestart: () -> Unit
) {
    val drawerScrollState = rememberScrollState()
    val context = LocalContext.current
    var routingMode by remember {
        mutableStateOf(
            FreeWayRoutingMode.fromPref(
                MmkvManager.decodeSettingsString(AppConfig.PREF_FREEWAY_ROUTING_MODE)
            )
        )
    }
    var lanSharing by rememberMmkvBool(AppConfig.PREF_PROXY_SHARING, false)
    val localProxyEnabled = remember {
        MmkvManager.decodeSettingsBool(AppConfig.PREF_ENABLE_LOCAL_PROXY, true)
    }

    fun applyRoutingMode(mode: FreeWayRoutingMode) {
        if (mode == FreeWayRoutingMode.Custom) {
            MmkvManager.encodeSettings(AppConfig.PREF_FREEWAY_ROUTING_MODE, mode.prefValue)
            routingMode = mode
            onNavigate(MainDestination.PerAppProxy)
            return
        }
        if (mode == routingMode) return
        val preset = mode.presetType ?: return
        SettingsManager.resetRoutingRulesetsFromPresets(context, preset)
        MmkvManager.encodeSettings(AppConfig.PREF_FREEWAY_ROUTING_MODE, mode.prefValue)
        routingMode = mode
        context.toast(R.string.freeway_mode_applied)
        if (isRunning) onRequestServiceRestart()
    }

    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = Modifier.fillMaxWidth(0.84f),
        drawerContainerColor = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(drawerScrollState)
                .verticalScrollbar(drawerScrollState)
                .padding(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Brand header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(R.drawable.ic_freeway_sparkle),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.padding(start = 12.dp)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Routing mode card
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painter = painterResource(R.drawable.ic_routing_24dp),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = stringResource(R.string.freeway_mode_title),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FreeWayRoutingMode.entries.forEach { mode ->
                            val selected = mode == routingMode
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { applyRoutingMode(mode) }
                            ) {
                                Text(
                                    text = stringResource(mode.labelRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 9.dp)
                                )
                            }
                        }
                    }
                }
            }

            Text(
                text = stringResource(R.string.freeway_drawer_tools),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(top = 2.dp)
            )

            // Quick tools grid: only things the home screen does not already offer.
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrawerToolCard(
                    iconRes = R.drawable.ic_stopwatch_24dp,
                    label = stringResource(R.string.title_real_ping_all_server),
                    modifier = Modifier.weight(1f)
                ) { onAction(MainAction.TestRealAllServers) }
                DrawerToolCard(
                    iconRes = R.drawable.ic_freeway_pulse,
                    label = stringResource(R.string.freeway_tool_self_check),
                    modifier = Modifier.weight(1f)
                ) { onTool(DrawerTool.SelfCheck) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrawerToolCard(
                    iconRes = R.drawable.ic_cloud_download_24dp,
                    label = stringResource(R.string.freeway_tool_speed_test),
                    modifier = Modifier.weight(1f)
                ) { onTool(DrawerTool.SpeedTest) }
                DrawerToolCard(
                    iconRes = R.drawable.ic_flash_on_24dp,
                    label = stringResource(R.string.freeway_tool_battery),
                    modifier = Modifier.weight(1f)
                ) { onBatteryGuide() }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrawerToolCard(
                    iconRes = R.drawable.ic_restore_24dp,
                    label = stringResource(R.string.title_configuration_backup_restore),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(MainDestination.BackupRestore) }
                DrawerToolCard(
                    iconRes = R.drawable.ic_logcat_24dp,
                    label = stringResource(R.string.freeway_tool_export_log),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(MainDestination.Logcat) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DrawerToolCard(
                    iconRes = R.drawable.ic_description_24dp,
                    label = stringResource(R.string.freeway_tool_faq),
                    modifier = Modifier.weight(1f)
                ) { onTool(DrawerTool.Faq) }
                DrawerToolCard(
                    iconRes = R.drawable.ic_settings_24dp,
                    label = stringResource(R.string.title_settings),
                    modifier = Modifier.weight(1f)
                ) { onNavigate(MainDestination.Settings) }
            }

            // LAN sharing card with a real switch (same pref as Settings).
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_share_24dp),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 10.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.title_pref_proxy_sharing_enabled),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = stringResource(R.string.summary_pref_proxy_sharing_enabled),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = lanSharing,
                        enabled = localProxyEnabled,
                        onCheckedChange = { checked ->
                            lanSharing = checked
                            if (isRunning) onRequestServiceRestart()
                        }
                    )
                }
            }

            // About, full-width row card.
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onNavigate(MainDestination.About) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_about_24dp),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = stringResource(R.string.title_about),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(start = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun DrawerToolCard(
    @DrawableRes iconRes: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
