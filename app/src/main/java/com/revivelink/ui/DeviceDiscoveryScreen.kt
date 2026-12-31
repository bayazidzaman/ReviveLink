package com.revivelink.ui

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revivelink.R
import com.revivelink.discovery.DiscoveredHostDevice
import com.revivelink.discovery.HostDiscoveryManager
import kotlinx.coroutines.launch

@Composable
fun DeviceDiscoveryScreen(
    discoveryManager: HostDiscoveryManager,
    onDeviceSelected: (ip: String, port: Int, name: String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var networkInfo by remember { mutableStateOf(discoveryManager.getNetworkStatus()) }
    var isSearching by remember { mutableStateOf(false) }
    var discoveredDevices by remember { mutableStateOf<List<DiscoveredHostDevice>>(emptyList()) }
    var searchTriggered by remember { mutableStateOf(false) }

    fun triggerSearch() {
        if (isSearching) return
        isSearching = true
        searchTriggered = true
        networkInfo = discoveryManager.getNetworkStatus()
        coroutineScope.launch {
            val results = discoveryManager.searchHosts(timeoutMs = 2500)
            discoveredDevices = results
            isSearching = false
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "RadarTransition")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "PulseScale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "PulseAlpha"
    )

    Scaffold(
        containerColor = MonoBg
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onBack,
                    shape = CircleShape,
                    color = MonoSurface,
                    border = BorderStroke(1.dp, MonoBorder),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                            tint = MonoTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.action_find_device),
                        color = MonoTextPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.discovery_subtitle),
                        color = MonoTextMuted,
                        fontSize = 11.5.sp
                    )
                }

                IconButton(
                    onClick = { triggerSearch() },
                    enabled = !isSearching
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = if (isSearching) MonoTextMuted else MonoTextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Compact Network Info Pill Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(MonoSurfaceAlt, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (networkInfo.isHotspotHost) Icons.Default.WifiTethering else Icons.Default.Wifi,
                            contentDescription = null,
                            tint = MonoTextPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = networkInfo.ssid,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoTextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = networkInfo.subnet,
                            fontSize = 11.sp,
                            color = MonoTextMuted,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = networkInfo.localIp,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MonoTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Centered Monochrome Radar Scan Trigger
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isSearching) {
                    Box(
                        modifier = Modifier
                            .size(116.dp)
                            .scale(pulseScale)
                            .background(MonoTextPrimary.copy(alpha = pulseAlpha), CircleShape)
                    )
                }

                Surface(
                    onClick = { triggerSearch() },
                    enabled = !isSearching,
                    shape = CircleShape,
                    color = if (isSearching) MonoSurfaceAlt else MonoTextPrimary,
                    border = if (isSearching) BorderStroke(1.5.dp, MonoBorder) else null,
                    modifier = Modifier.size(112.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (isSearching) {
                            CircularProgressIndicator(
                                color = MonoTextPrimary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(26.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(R.string.discovery_scanning),
                                color = MonoTextSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Radar,
                                contentDescription = stringResource(R.string.discovery_cd_scan),
                                tint = MonoBg,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(R.string.discovery_scan),
                                color = MonoBg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Section Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.discovery_header),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MonoTextMuted,
                    letterSpacing = 1.sp
                )
                if (discoveredDevices.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.discovery_found_count, discoveredDevices.size),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MonoSuccess
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Results / Empty State
            if (discoveredDevices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MonoSurface,
                    border = BorderStroke(1.dp, MonoBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (isSearching) {
                                stringResource(R.string.discovery_searching)
                            } else if (searchTriggered) {
                                stringResource(R.string.discovery_none_found)
                            } else {
                                stringResource(R.string.discovery_empty_prompt)
                            },
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoTextPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.discovery_empty_hint),
                            fontSize = 12.sp,
                            color = MonoTextMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Surface(
                            onClick = {
                                try {
                                    context.startActivity(Intent("android.settings.TETHER_SETTINGS"))
                                } catch (_: Throwable) {
                                    try {
                                        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                                    } catch (_: Throwable) {}
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = MonoSurfaceAlt,
                            border = BorderStroke(1.dp, MonoBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = MonoTextSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.discovery_hotspot_settings),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MonoTextPrimary
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(discoveredDevices, key = { it.ip }) { device ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MonoSurface,
                            border = BorderStroke(1.dp, MonoBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(MonoSurfaceAlt, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Smartphone,
                                        contentDescription = null,
                                        tint = MonoTextPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = device.name,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MonoTextPrimary,
                                        maxLines = 1
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        StatusDot(active = true)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${device.ip}:${device.port} · ${device.latencyMs}ms",
                                            fontSize = 11.5.sp,
                                            color = MonoTextSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Button(
                                    onClick = { onDeviceSelected(device.ip, device.port, device.name) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MonoTextPrimary,
                                        contentColor = MonoBg
                                    )
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_connect),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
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
