package com.revivelink.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.Usb
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revivelink.R
import com.revivelink.scrcpy.SessionState
import com.revivelink.update.ReleaseInfo
import com.revivelink.update.UpdateState

// Stark Monochrome Design Tokens
val MonoBg = Color(0xFF09090B)
val MonoSurface = Color(0xFF121215)
val MonoSurfaceAlt = Color(0xFF1A1A1F)
val MonoBorder = Color(0xFF27272A)
val MonoTextPrimary = Color(0xFFFFFFFF)
val MonoTextSecondary = Color(0xFFA1A1AA)
val MonoTextMuted = Color(0xFF71717A)
val MonoSuccess = Color(0xFF22C55E)
val MonoError = Color(0xFFEF4444)

@Composable
fun CompactTopBar(
    selectedMode: ConnectionMode,
    isConnecting: Boolean,
    hasUpdateBadge: Boolean,
    onSelectMode: (ConnectionMode) -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF16161B),
                border = BorderStroke(1.dp, Color(0xFF2D2D35)),
                modifier = Modifier.size(42.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.app_logo),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .padding(3.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = MonoTextPrimary,
                letterSpacing = (-0.4).sp
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact Wi-Fi / USB segmented pill
            Row(
                modifier = Modifier
                    .background(MonoSurface, RoundedCornerShape(999.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val isWifi = selectedMode == ConnectionMode.WIFI
                Surface(
                    onClick = { if (!isConnecting) onSelectMode(ConnectionMode.WIFI) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (isWifi) MonoTextPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = if (isWifi) MonoBg else MonoTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.mode_wifi),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isWifi) MonoBg else MonoTextSecondary
                        )
                    }
                }

                Surface(
                    onClick = { if (!isConnecting) onSelectMode(ConnectionMode.USB) },
                    shape = RoundedCornerShape(999.dp),
                    color = if (!isWifi) MonoTextPrimary else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Usb,
                            contentDescription = null,
                            tint = if (!isWifi) MonoBg else MonoTextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.mode_usb),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (!isWifi) MonoBg else MonoTextSecondary
                        )
                    }
                }
            }

            // Clean Info / Updates button
            Box {
                Surface(
                    onClick = onOpenAbout,
                    shape = CircleShape,
                    color = MonoSurface,
                    border = BorderStroke(1.dp, MonoBorder),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.cd_about_updates),
                            tint = MonoTextSecondary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                if (hasUpdateBadge) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.TopEnd)
                            .background(MonoSuccess, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
fun QuickActionTile(
    icon: ImageVector,
    title: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(14.dp),
        color = MonoSurface,
        border = BorderStroke(1.dp, MonoBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MonoTextPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoTextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun QualityAndFpsSelector(
    resolutions: List<ResolutionOption>,
    selectedResolution: ResolutionOption,
    fpsOptions: List<Int>,
    selectedFps: Int,
    computedBitrateLabel: String,
    enabled: Boolean,
    onSelectResolution: (Int, ResolutionOption) -> Unit,
    onSelectFps: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Row 1: Quality / Resolution
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.label_quality),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MonoTextSecondary
            )
            Text(
                text = stringResource(R.string.label_quality_summary, selectedResolution.label, selectedFps, computedBitrateLabel),
                fontSize = 11.5.sp,
                color = MonoTextMuted
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MonoSurfaceAlt, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            resolutions.forEachIndexed { index, option ->
                val isSelected = option == selectedResolution
                Surface(
                    onClick = { if (enabled) onSelectResolution(index, option) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) MonoTextPrimary else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MonoBg else MonoTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Row 2: FPS
        Text(
            text = stringResource(R.string.label_fps),
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = MonoTextSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MonoSurfaceAlt, RoundedCornerShape(12.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            fpsOptions.forEach { fps ->
                val isSelected = fps == selectedFps
                Surface(
                    onClick = { if (enabled) onSelectFps(fps) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isSelected) MonoTextPrimary else Color.Transparent,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.label_fps_value, fps),
                            fontSize = 11.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) MonoBg else MonoTextSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenOffRow(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (checked) Icons.Default.VisibilityOff else Icons.Default.Visibility,
            contentDescription = null,
            tint = if (checked) MonoTextPrimary else MonoTextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.toggle_screen_off),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MonoTextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = { if (enabled) onCheckedChange(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = MonoBg,
                checkedTrackColor = MonoTextPrimary,
                uncheckedThumbColor = MonoTextSecondary,
                uncheckedTrackColor = MonoSurfaceAlt,
                uncheckedBorderColor = MonoBorder
            )
        )
    }
}

@Composable
fun AutoRotateRow(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = androidx.compose.material.icons.Icons.Default.ScreenRotation,
            contentDescription = null,
            tint = if (checked) MonoTextPrimary else MonoTextMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(R.string.toggle_auto_rotate),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MonoTextPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = { if (enabled) onCheckedChange(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = MonoBg,
                checkedTrackColor = MonoTextPrimary,
                uncheckedThumbColor = MonoTextSecondary,
                uncheckedTrackColor = MonoSurfaceAlt,
                uncheckedBorderColor = MonoBorder
            )
        )
    }
}

@Composable
fun ConnectActionButton(
    isConnecting: Boolean,
    isUsbMode: Boolean,
    canConnect: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = !isConnecting && canConnect,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MonoTextPrimary,
            contentColor = MonoBg,
            disabledContainerColor = MonoSurfaceAlt,
            disabledContentColor = MonoTextMuted
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        if (isConnecting) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = MonoBg,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.action_connecting),
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isUsbMode) Icons.Default.Usb else Icons.Default.PhoneAndroid,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isUsbMode) stringResource(R.string.action_connect_usb) else stringResource(R.string.action_connect),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun StatusDot(active: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(8.dp)
            .background(if (active) MonoSuccess else MonoTextMuted, CircleShape)
    )
}

@Composable
fun ConnectionStatusBanner(
    sessionState: SessionState,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = sessionState is SessionState.Connecting || sessionState is SessionState.Error,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        when (val state = sessionState) {
            is SessionState.Connecting -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MonoSurface,
                    border = BorderStroke(1.dp, MonoBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = MonoTextPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.step,
                            color = MonoTextSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
            is SessionState.Error -> {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0x1AEF4444),
                    border = BorderStroke(1.dp, Color(0x4DEF4444))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = stringResource(R.string.label_error),
                            tint = MonoError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = state.message,
                            color = Color(0xFFFCA5A5),
                            fontSize = 12.sp
                        )
                    }
                }
            }
            else -> {}
        }
    }
}

@Composable
fun UpdateBanner(
    state: UpdateState,
    onDownload: (ReleaseInfo) -> Unit,
    onInstall: (java.io.File) -> Unit,
    onDismiss: (String) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        is UpdateState.Available -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.update_available_title, state.info.versionName),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MonoTextPrimary
                        )
                        Text(
                            text = stringResource(R.string.update_available_subtitle),
                            fontSize = 11.sp,
                            color = MonoTextMuted
                        )
                    }
                    TextButton(onClick = { onDismiss(state.info.versionName) }) {
                        Text(stringResource(R.string.action_later), color = MonoTextMuted, fontSize = 12.sp)
                    }
                    Surface(
                        onClick = { onDownload(state.info) },
                        shape = RoundedCornerShape(8.dp),
                        color = MonoTextPrimary
                    ) {
                        Text(
                            text = stringResource(R.string.action_update),
                            color = MonoBg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        is UpdateState.Downloading -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = stringResource(R.string.update_downloading, state.progressPercent),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MonoTextPrimary
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.progressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MonoTextPrimary,
                        trackColor = MonoSurfaceAlt
                    )
                }
            }
        }
        is UpdateState.ReadyToInstall -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, Color(0x4D22C55E))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.update_ready),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MonoTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { onInstall(state.apkFile) },
                        shape = RoundedCornerShape(8.dp),
                        color = MonoTextPrimary
                    ) {
                        Text(
                            text = stringResource(R.string.action_install),
                            color = MonoBg,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        is UpdateState.UpToDate -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.update_up_to_date),
                        fontSize = 12.sp,
                        color = MonoTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onReset) {
                        Text(stringResource(R.string.action_ok), color = MonoTextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
        is UpdateState.Error -> {
            Surface(
                modifier = modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.message,
                        fontSize = 12.sp,
                        color = MonoTextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onReset) {
                        Text(stringResource(R.string.action_ok), color = MonoTextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }
        else -> {}
    }
}
