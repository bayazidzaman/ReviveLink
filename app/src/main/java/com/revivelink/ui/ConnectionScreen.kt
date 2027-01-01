package com.revivelink.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.revivelink.BuildConfig
import com.revivelink.R
import com.revivelink.adb.AdbManager
import com.revivelink.adb.AdbPairingManager
import com.revivelink.discovery.HostDiscoveryManager
import com.revivelink.scrcpy.ManagedDevice
import com.revivelink.scrcpy.SessionState
import com.revivelink.update.AppUpdateManager
import com.revivelink.update.UpdateState
import com.revivelink.usb.UsbAdbManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConnectionScreen(
    sessionState: SessionState,
    usbAdbManager: UsbAdbManager,
    onConnect: (ip: String, port: Int, preset: StreamQualityPreset, turnScreenOff: Boolean, isUsb: Boolean, autoRotate: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    connectedDevices: List<ManagedDevice> = emptyList(),
    onResumeDevice: (String) -> Unit = {},
    onDisconnectDevice: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val pairingManager = remember { AdbPairingManager(context) }
    val discoveryManager = remember { HostDiscoveryManager(context) }
    val updateManager = remember { AppUpdateManager(context) }
    val sharedPrefs = remember { context.getSharedPreferences("ReviveLinkPrefs", Context.MODE_PRIVATE) }

    val updateState by updateManager.state.collectAsState()

    var savedIps by remember {
        mutableStateOf(sharedPrefs.getStringSet("saved_ips", emptySet())?.toList() ?: emptyList())
    }
    var deviceNamesByIp by remember {
        val raw = sharedPrefs.getString("device_names_by_ip", "{}") ?: "{}"
        val map = mutableMapOf<String, String>()
        try {
            val obj = org.json.JSONObject(raw)
            obj.keys().forEach { key ->
                val v = obj.optString(key, "")
                if (v.isNotBlank()) map[key] = v
            }
        } catch (_: Throwable) {}
        mutableStateOf(map.toMap())
    }

    var selectedMode by remember { mutableStateOf(ConnectionMode.WIFI) }
    var ipAddress by remember {
        mutableStateOf(sharedPrefs.getString("last_used_ip", "")?.takeIf { it.isNotBlank() } ?: AdbManager.DEFAULT_IP)
    }
    var portText by remember {
        mutableStateOf(sharedPrefs.getString("last_used_port", AdbManager.DEFAULT_PORT.toString()) ?: AdbManager.DEFAULT_PORT.toString())
    }
    var showEditIp by remember { mutableStateOf(false) }
    var isKeepingAuthorized by remember { mutableStateOf(false) }
    var keepAuthStatus by remember { mutableStateOf<String?>(null) }
    var keepAuthIsError by remember { mutableStateOf(false) }

    var turnScreenOffOnConnect by remember {
        mutableStateOf(sharedPrefs.getBoolean("last_screen_off", true))
    }
    var autoRotateOnConnect by remember {
        mutableStateOf(sharedPrefs.getBoolean("last_auto_rotate", false))
    }
    val discoveredUsbDevice by usbAdbManager.discoveredDevice.collectAsState()

    var isSwitchingToWireless by remember { mutableStateOf(false) }
    var switchStatusMessage by remember { mutableStateOf<String?>(null) }
    var switchStatusIsError by remember { mutableStateOf(false) }

    var showPairingDialog by remember { mutableStateOf(false) }
    var showDiscoveryScreen by remember { mutableStateOf(false) }
    var showSupportScreen by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showQuickGuideDialog by remember { mutableStateOf(false) }

    var isCurrentDevicePaired by remember { mutableStateOf(false) }
    LaunchedEffect(ipAddress, showPairingDialog) {
        isCurrentDevicePaired = pairingManager.isDevicePaired(ipAddress)
    }

    // Silent 24h auto update check on app launch
    LaunchedEffect(Unit) {
        updateManager.checkForUpdates(force = false)
    }

    val resolutions = remember { DefaultResolutionOptions }
    val fpsOptions = remember { DefaultFpsOptions }
    var selectedResolution by remember {
        val savedIndex = sharedPrefs.getInt("last_resolution_index", 2) // default: 720p
        mutableStateOf(resolutions.getOrElse(savedIndex) { resolutions[2] })
    }
    var selectedFps by remember {
        val savedFps = sharedPrefs.getInt("last_fps", 60)
        mutableStateOf(if (savedFps in fpsOptions) savedFps else 60)
    }
    val selectedPreset = remember(selectedResolution, selectedFps) {
        buildQualityPreset(selectedResolution, selectedFps)
    }
    val currentPreset by rememberUpdatedState(selectedPreset)
    val currentScreenOff by rememberUpdatedState(turnScreenOffOnConnect)
    val currentAutoRotate by rememberUpdatedState(autoRotateOnConnect)
    val currentOnConnect by rememberUpdatedState(onConnect)
    val currentOnDisconnectDevice by rememberUpdatedState(onDisconnectDevice)

    // Register reactive USB attach/detach/permission receiver for plug-and-play flow
    DisposableEffect(usbAdbManager) {
        usbAdbManager.registerReceiver(
            onAttached = {
                selectedMode = ConnectionMode.USB
                switchStatusMessage = null
            },
            onDetached = {
                switchStatusMessage = null
                currentOnDisconnectDevice("usb")
            },
            onPermissionResult = { granted, device, autoConnect ->
                if (granted && device != null) {
                    switchStatusMessage = null
                    if (autoConnect) {
                        currentOnConnect("", 0, currentPreset, currentScreenOff, true, currentAutoRotate)
                    }
                } else if (!granted) {
                    switchStatusIsError = true
                    switchStatusMessage = context.getString(R.string.usb_permission_denied)
                }
            }
        )
        // If an ADB USB device is already plugged in on launch, switch straight to USB tab
        if (usbAdbManager.discoveredDevice.value != null) {
            selectedMode = ConnectionMode.USB
        }
        onDispose {
            usbAdbManager.unregisterReceiver()
        }
    }

    LaunchedEffect(selectedMode) {
        if (selectedMode == ConnectionMode.USB) {
            usbAdbManager.refreshDevice()
        }
    }
    val isConnecting = sessionState is SessionState.Connecting
    val isUsbMode = selectedMode == ConnectionMode.USB
    val hasUpdateBadge = updateState is UpdateState.Available || updateState is UpdateState.ReadyToInstall

    if (showSupportScreen) {
        SupportScreen(onBack = { showSupportScreen = false })
        return
    }

    if (showDiscoveryScreen) {
        BackHandler { showDiscoveryScreen = false }
        DeviceDiscoveryScreen(
            discoveryManager = discoveryManager,
            onDeviceSelected = { selectedIp, selectedPort, selectedName ->
                ipAddress = selectedIp
                portText = selectedPort.toString()
                val newSet = savedIps.toMutableSet().apply { add(selectedIp) }
                val newNames = deviceNamesByIp.toMutableMap()
                if (selectedName.isNotBlank()) {
                    newNames[selectedIp] = selectedName.trim()
                }
                val json = org.json.JSONObject()
                newNames.forEach { (k, v) -> json.put(k, v) }
                sharedPrefs.edit()
                    .putString("last_used_ip", selectedIp)
                    .putString("last_used_port", selectedPort.toString())
                    .putStringSet("saved_ips", newSet)
                    .putString("device_names_by_ip", json.toString())
                    .apply()
                savedIps = newSet.toList()
                deviceNamesByIp = newNames.toMap()
                showDiscoveryScreen = false
                onConnect(selectedIp, selectedPort, selectedPreset, turnScreenOffOnConnect, false, autoRotateOnConnect)
            },
            onBack = { showDiscoveryScreen = false }
        )
        return
    }

    // Back from USB tab returns to the main Wi-Fi home screen instead of exiting the app
    BackHandler(enabled = selectedMode == ConnectionMode.USB && !showPairingDialog && !showAboutDialog) {
        selectedMode = ConnectionMode.WIFI
    }

    val canConnect = if (isUsbMode) {
        discoveredUsbDevice != null
    } else {
        ipAddress.isNotBlank()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MonoBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // 1. Top Bar (Visible Logo + Wordmark | Wi-Fi/USB Pill | Info/Updates)
            CompactTopBar(
                selectedMode = selectedMode,
                isConnecting = isConnecting,
                hasUpdateBadge = hasUpdateBadge,
                onSelectMode = { mode ->
                    selectedMode = mode
                    if (mode == ConnectionMode.USB) {
                        usbAdbManager.refreshDevice()
                    }
                },
                onOpenAbout = { showAboutDialog = true }
            )

            // 2. Non-intrusive Update Banner (only when available / downloading / ready)
            if (updateState is UpdateState.Available ||
                updateState is UpdateState.Downloading ||
                updateState is UpdateState.ReadyToInstall
            ) {
                Spacer(modifier = Modifier.height(14.dp))
                UpdateBanner(
                    state = updateState,
                    onDownload = { info -> coroutineScope.launch { updateManager.downloadUpdate(info) } },
                    onInstall = { file -> updateManager.launchInstaller(file) },
                    onDismiss = { version -> updateManager.dismissVersion(version) },
                    onReset = { updateManager.resetState() }
                )
            }

            if (connectedDevices.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                ActiveSessionsStrip(
                    devices = connectedDevices,
                    onResume = onResumeDevice,
                    onDisconnect = onDisconnectDevice
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 3. Target Device Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    if (!isUsbMode) {
                        val activeWifiByIp = remember(connectedDevices) {
                            connectedDevices
                                .filter { !it.params.isUsb && it.params.ip.isNotBlank() }
                                .associateBy { it.params.ip.trim() }
                        }
                        val swipeableIps = remember(activeWifiByIp, savedIps, ipAddress) {
                            val ordered = linkedSetOf<String>()
                            activeWifiByIp.keys.forEach { ordered.add(it) }
                            savedIps.map { it.trim() }.filter { it.isNotBlank() }.forEach { ordered.add(it) }
                            val current = ipAddress.trim()
                            if (current.isNotBlank()) ordered.add(current)
                            if (ordered.isEmpty()) listOf("") else ordered.toList()
                        }
                        val initialPage = remember(swipeableIps) {
                            swipeableIps.indexOf(ipAddress.trim()).coerceAtLeast(0)
                        }
                        val pagerState = rememberPagerState(
                            initialPage = initialPage,
                            pageCount = { swipeableIps.size }
                        )

                        // Keep pager synced when user swipes
                        LaunchedEffect(pagerState.currentPage, swipeableIps) {
                            val swipedIp = swipeableIps.getOrNull(pagerState.currentPage) ?: return@LaunchedEffect
                            if (swipedIp.isNotBlank() && swipedIp != ipAddress.trim()) {
                                ipAddress = swipedIp
                                activeWifiByIp[swipedIp]?.params?.port?.let { activePort ->
                                    portText = activePort.toString()
                                }
                                keepAuthStatus = null
                            }
                        }

                        // Sync pager when user picks an IP via Discovery/Edit
                        LaunchedEffect(ipAddress, swipeableIps) {
                            val targetIdx = swipeableIps.indexOf(ipAddress.trim())
                            if (targetIdx >= 0 && targetIdx != pagerState.currentPage) {
                                pagerState.animateScrollToPage(targetIdx)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HorizontalPager(
                                state = pagerState,
                                modifier = Modifier.weight(1f)
                            ) { page ->
                                val cardIp = swipeableIps.getOrNull(page).orEmpty()
                                val activeDev = activeWifiByIp[cardIp]
                                val knownName = activeDev?.lastKnownName?.takeIf { it.isNotBlank() }
                                    ?: deviceNamesByIp[cardIp]
                                val displayPort = activeDev?.params?.port?.toString()
                                    ?: if (cardIp == ipAddress.trim()) portText.ifBlank { "5555" } else "5555"
                                val isCardPaired = remember(cardIp, showPairingDialog) {
                                    pairingManager.isDevicePaired(cardIp)
                                }
                                val isCardActive = activeDev?.session?.isSessionAlive() == true

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(MonoSurfaceAlt, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Smartphone,
                                            contentDescription = null,
                                            tint = MonoTextPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(12.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = knownName ?: cardIp.ifBlank { stringResource(R.string.no_target_set) },
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MonoTextPrimary,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            StatusDot(active = isCardActive || isCardPaired)
                                            Spacer(modifier = Modifier.width(6.dp))
                                            val statusLabel = when {
                                                isCardActive -> "Active"
                                                isCardPaired -> stringResource(R.string.status_paired)
                                                else -> stringResource(R.string.status_not_paired)
                                            }
                                            Text(
                                                text = if (knownName != null && cardIp.isNotBlank()) {
                                                    "$statusLabel · $cardIp:$displayPort"
                                                } else {
                                                    stringResource(R.string.label_port_status, statusLabel, displayPort)
                                                },
                                                fontSize = 11.5.sp,
                                                color = MonoTextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                onClick = { showEditIp = !showEditIp },
                                shape = RoundedCornerShape(10.dp),
                                color = MonoSurfaceAlt
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit IP",
                                        tint = MonoTextSecondary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(if (showEditIp) R.string.action_done else R.string.action_edit),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MonoTextPrimary
                                    )
                                }
                            }
                        }

                        if (swipeableIps.size > 1) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                repeat(swipeableIps.size) { index ->
                                    val selected = pagerState.currentPage == index
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(width = if (selected) 14.dp else 5.dp, height = 5.dp)
                                            .background(
                                                if (selected) MonoTextPrimary else MonoTextMuted,
                                                CircleShape
                                            )
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showEditIp) {
                            Column {
                                if (savedIps.size > 1 || (savedIps.isNotEmpty() && deviceNamesByIp.isNotEmpty())) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        savedIps.forEach { savedIp ->
                                            val label = deviceNamesByIp[savedIp] ?: savedIp
                                            val selected = savedIp == ipAddress.trim()
                                            Surface(
                                                onClick = { ipAddress = savedIp },
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (selected) MonoTextPrimary else MonoSurfaceAlt,
                                                border = BorderStroke(1.dp, if (selected) MonoTextPrimary else MonoBorder)
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (selected) MonoBg else MonoTextSecondary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    var expanded by remember { mutableStateOf(false) }
                                    ExposedDropdownMenuBox(
                                        expanded = expanded && savedIps.isNotEmpty(),
                                        onExpandedChange = { expanded = it },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        OutlinedTextField(
                                            value = ipAddress,
                                            onValueChange = { ipAddress = it },
                                            label = { Text(stringResource(R.string.label_ip_address)) },
                                            singleLine = true,
                                            enabled = !isConnecting,
                                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedTextColor = MonoTextPrimary,
                                                unfocusedTextColor = MonoTextPrimary,
                                                focusedBorderColor = MonoTextPrimary,
                                                unfocusedBorderColor = MonoBorder,
                                                focusedLabelColor = MonoTextPrimary,
                                                unfocusedLabelColor = MonoTextMuted,
                                                focusedContainerColor = MonoSurfaceAlt,
                                                unfocusedContainerColor = MonoSurfaceAlt
                                            )
                                        )
                                        ExposedDropdownMenu(
                                            expanded = expanded && savedIps.isNotEmpty(),
                                            onDismissRequest = { expanded = false }
                                        ) {
                                            savedIps.forEach { ip ->
                                                DropdownMenuItem(
                                                    text = { Text(ip) },
                                                    onClick = {
                                                        ipAddress = ip
                                                        expanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    OutlinedTextField(
                                        value = portText,
                                        onValueChange = { portText = it },
                                        label = { Text(stringResource(R.string.label_port)) },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        enabled = !isConnecting,
                                        modifier = Modifier.width(96.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedTextColor = MonoTextPrimary,
                                            unfocusedTextColor = MonoTextPrimary,
                                            focusedBorderColor = MonoTextPrimary,
                                            unfocusedBorderColor = MonoBorder,
                                            focusedLabelColor = MonoTextPrimary,
                                            unfocusedLabelColor = MonoTextMuted,
                                            focusedContainerColor = MonoSurfaceAlt,
                                            unfocusedContainerColor = MonoSurfaceAlt
                                        )
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MonoBorder)
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Keep ADB Authorized",
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MonoTextPrimary
                                        )
                                        Text(
                                            text = "Disables 7-day expiry & grants ReLink Helper (no PC)",
                                            fontSize = 10.5.sp,
                                            color = MonoTextSecondary
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            val targetIp = ipAddress.trim()
                                            val targetPort = portText.toIntOrNull() ?: AdbManager.DEFAULT_PORT
                                            if (targetIp.isBlank()) {
                                                keepAuthIsError = true
                                                keepAuthStatus = "Enter a valid IP address first."
                                                return@OutlinedButton
                                            }
                                            isKeepingAuthorized = true
                                            keepAuthStatus = null
                                            coroutineScope.launch {
                                                val result = AdbManager(context).keepAdbAuthorized(targetIp, targetPort)
                                                isKeepingAuthorized = false
                                                result.onSuccess { msg ->
                                                    keepAuthIsError = false
                                                    keepAuthStatus = msg
                                                }.onFailure { err ->
                                                    keepAuthIsError = true
                                                    keepAuthStatus = err.message ?: "Failed to apply settings."
                                                }
                                            }
                                        },
                                        enabled = !isKeepingAuthorized && ipAddress.isNotBlank(),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, MonoBorder),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = MonoTextPrimary
                                        )
                                    ) {
                                        if (isKeepingAuthorized) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                color = MonoTextPrimary
                                            )
                                        } else {
                                            Text(
                                                text = "Apply",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }

                                keepAuthStatus?.let { status ->
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = status,
                                        fontSize = 11.sp,
                                        color = if (keepAuthIsError) Color(0xFFF87171) else MonoSuccess,
                                        lineHeight = 15.sp
                                    )
                                }
                            }
                        }
                    } else {
                        UsbConnectionCard(
                            discoveredUsbDevice = discoveredUsbDevice,
                            isConnecting = isConnecting,
                            isSwitchingToWireless = isSwitchingToWireless,
                            switchStatusMessage = switchStatusMessage,
                            switchStatusIsError = switchStatusIsError,
                            onRefresh = { usbAdbManager.refreshDevice() },
                            onRequestPermission = { dev ->
                                usbAdbManager.requestPermission(dev, autoConnectOnGrant = true)
                            },
                            onSwitchToWireless = {
                                isSwitchingToWireless = true
                                switchStatusMessage = null
                                coroutineScope.launch {
                                    val result = usbAdbManager.enableWirelessMode(5555)
                                    isSwitchingToWireless = false
                                    result.onSuccess { detectedIp ->
                                        if (detectedIp.isNotBlank()) {
                                            ipAddress = detectedIp
                                        }
                                        portText = "5555"
                                        switchStatusIsError = false
                                        switchStatusMessage = context.getString(R.string.usb_wireless_activated)
                                        selectedMode = ConnectionMode.WIFI
                                    }.onFailure { err ->
                                        switchStatusIsError = true
                                        switchStatusMessage = context.getString(
                                            R.string.usb_wireless_error,
                                            err.message ?: context.getString(R.string.usb_wireless_failed)
                                        )
                                    }
                                }
                            }
                        )
                    }
                }
            }

            // 4. Error / Connecting Status Banner
            ConnectionStatusBanner(sessionState = sessionState)

            // 5. Side-by-Side Quick Actions (Wi-Fi Mode)
            if (!isUsbMode) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionTile(
                        icon = Icons.Default.Radar,
                        title = stringResource(R.string.action_find_device),
                        enabled = !isConnecting,
                        onClick = { showDiscoveryScreen = true },
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = Icons.Default.QrCode2,
                        title = stringResource(R.string.action_pair_device),
                        enabled = !isConnecting,
                        onClick = {
                            pairingManager.resetState()
                            showPairingDialog = true
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 6. Stream Settings Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MonoSurface,
                border = BorderStroke(1.dp, MonoBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    QualityAndFpsSelector(
                        resolutions = resolutions,
                        selectedResolution = selectedResolution,
                        fpsOptions = fpsOptions,
                        selectedFps = selectedFps,
                        computedBitrateLabel = selectedPreset.subtitle,
                        enabled = !isConnecting,
                        onSelectResolution = { index, option ->
                            selectedResolution = option
                            sharedPrefs.edit().putInt("last_resolution_index", index).apply()
                        },
                        onSelectFps = { fps ->
                            selectedFps = fps
                            sharedPrefs.edit().putInt("last_fps", fps).apply()
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MonoBorder, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    ScreenOffRow(
                        checked = turnScreenOffOnConnect,
                        enabled = !isConnecting,
                        onCheckedChange = {
                            turnScreenOffOnConnect = it
                            sharedPrefs.edit().putBoolean("last_screen_off", it).apply()
                        }
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    AutoRotateRow(
                        checked = autoRotateOnConnect,
                        enabled = !isConnecting,
                        onCheckedChange = {
                            autoRotateOnConnect = it
                            sharedPrefs.edit().putBoolean("last_auto_rotate", it).apply()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 7. Primary Connect Action (at bottom of content flow, not stuck to edge)
            ConnectActionButton(
                isConnecting = isConnecting,
                isUsbMode = isUsbMode,
                canConnect = canConnect,
                onClick = {
                    if (isUsbMode) {
                        val usbDev = usbAdbManager.refreshDevice()
                        if (usbDev != null && !usbDev.hasPermission) {
                            usbAdbManager.requestPermission(usbDev.device, autoConnectOnGrant = true)
                            return@ConnectActionButton
                        }
                        if (usbDev == null) return@ConnectActionButton
                        onConnect("", 0, selectedPreset, turnScreenOffOnConnect, true, autoRotateOnConnect)
                        return@ConnectActionButton
                    }

                    val port = portText.toIntOrNull() ?: AdbManager.DEFAULT_PORT
                    val trimmedIp = ipAddress.trim()

                    if (trimmedIp.isNotBlank()) {
                        val newSet = savedIps.toMutableSet().apply { add(trimmedIp) }
                        sharedPrefs.edit()
                            .putString("last_used_ip", trimmedIp)
                            .putString("last_used_port", port.toString())
                            .putStringSet("saved_ips", newSet)
                            .apply()
                        savedIps = newSet.toList()
                    }

                    onConnect(trimmedIp, port, selectedPreset, turnScreenOffOnConnect, false, autoRotateOnConnect)
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 8. Subtle link to dedicated Support screen
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TextButton(onClick = { showSupportScreen = true }) {
                    Text(
                        text = stringResource(R.string.link_support_revivelink),
                        color = MonoTextPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showPairingDialog) {
        WirelessPairingDialog(
            pairingManager = pairingManager,
            initialIp = ipAddress,
            onDismiss = { showPairingDialog = false },
            onPairSuccess = { pairedIp ->
                ipAddress = pairedIp
                portText = "5555"
                isCurrentDevicePaired = true
                showPairingDialog = false
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = MonoSurface,
            titleContentColor = MonoTextPrimary,
            textContentColor = MonoTextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.app_name),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoTextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.about_version, BuildConfig.VERSION_NAME),
                        fontSize = 13.sp,
                        color = MonoTextSecondary
                    )
                    UpdateBanner(
                        state = updateState,
                        onDownload = { info -> coroutineScope.launch { updateManager.downloadUpdate(info) } },
                        onInstall = { file -> updateManager.launchInstaller(file) },
                        onDismiss = { version -> updateManager.dismissVersion(version) },
                        onReset = { updateManager.resetState() }
                    )
                    val isChecking = updateState is UpdateState.Checking
                    Button(
                        onClick = { coroutineScope.launch { updateManager.checkForUpdates(force = true) } },
                        enabled = !isChecking,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MonoTextPrimary,
                            contentColor = MonoBg,
                            disabledContainerColor = MonoSurfaceAlt,
                            disabledContentColor = MonoTextMuted
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isChecking) {
                            CircularProgressIndicator(
                                color = MonoTextSecondary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_checking_updates), fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(stringResource(R.string.action_check_updates), fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            showAboutDialog = false
                            showQuickGuideDialog = true
                        },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MonoBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(R.string.action_quick_guide),
                            color = MonoTextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) {
                    Text(stringResource(R.string.action_close), color = MonoTextSecondary)
                }
            }
        )
    }

    if (showQuickGuideDialog) {
        AlertDialog(
            onDismissRequest = { showQuickGuideDialog = false },
            containerColor = MonoSurface,
            titleContentColor = MonoTextPrimary,
            textContentColor = MonoTextSecondary,
            title = {
                Text(
                    text = stringResource(R.string.action_quick_guide),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MonoTextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GuideStepCard(
                        title = stringResource(R.string.guide_wifi_title),
                        body = stringResource(R.string.guide_wifi_body)
                    )
                    GuideStepCard(
                        title = stringResource(R.string.guide_host_title),
                        body = stringResource(R.string.guide_host_body)
                    )
                    GuideStepCard(
                        title = stringResource(R.string.guide_usb_title),
                        body = stringResource(R.string.guide_usb_body)
                    )
                    GuideStepCard(
                        title = stringResource(R.string.guide_controls_title),
                        body = stringResource(R.string.guide_controls_body)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showQuickGuideDialog = false }) {
                    Text(stringResource(R.string.action_got_it), color = MonoTextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        )
    }
}

@Composable
private fun ActiveSessionsStrip(
    devices: List<ManagedDevice>,
    onResume: (String) -> Unit,
    onDisconnect: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MonoSurface,
        border = BorderStroke(1.dp, MonoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(R.string.active_sessions_header, devices.size),
                color = MonoTextSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            )
            devices.forEach { dev ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MonoSurfaceAlt, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StatusDot(active = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dev.lastKnownName,
                            color = MonoTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = if (dev.params.isUsb) stringResource(R.string.label_usb_short) else "${dev.params.ip}:${dev.params.port}",
                            color = MonoTextSecondary,
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                    TextButton(onClick = { onResume(dev.id) }) {
                        Text(stringResource(R.string.action_open), color = MonoTextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { onDisconnect(dev.id) }) {
                        Text(stringResource(R.string.action_close), color = Color(0xFFF87171), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideStepCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MonoSurfaceAlt,
        border = BorderStroke(1.dp, MonoBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = title,
                color = MonoTextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = body,
                color = MonoTextSecondary,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }
    }
}
