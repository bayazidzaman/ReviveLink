package com.revivelink.ui

import android.annotation.SuppressLint
import android.content.pm.ActivityInfo
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.ComponentActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CropSquare
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.revivelink.R
import com.revivelink.control.ControlMessage
import com.revivelink.scrcpy.ManagedDevice
import com.revivelink.scrcpy.ScrcpySession
import com.revivelink.scrcpy.SessionState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@SuppressLint("ClickableViewAccessibility")
@Composable
fun MirrorScreen(
    deviceId: String,
    session: ScrcpySession,
    targetIp: String,
    targetPort: Int,
    preset: StreamQualityPreset,
    initialScreenOff: Boolean = true,
    isUsb: Boolean = false,
    autoRotate: Boolean = false,
    connectedDevices: List<ManagedDevice> = emptyList(),
    onSwitchDevice: (String) -> Unit = {},
    onAddDevice: () -> Unit = {},
    onDisconnect: () -> Unit,
    onDisconnectDevice: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity

    val sessionState by session.state.collectAsState()
    val fps by session.fps.collectAsState()

    var showControls by remember { mutableStateOf(true) }
    var showDeviceSwitcher by remember { mutableStateOf(false) }
    var isPhysicalScreenOff by remember(deviceId) { mutableStateOf(initialScreenOff) }

    LaunchedEffect(deviceId, sessionState) {
        if (sessionState is SessionState.Connected) {
            delay(500)
            if (isPhysicalScreenOff) {
                session.controller?.setScreenPowerMode(false)
            }
            session.pushLocalClipboardToRemote()
        }
    }

    DisposableEffect(deviceId) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            // Keep warm ADB session alive in DeviceSessionManager; detach surface only
            session.notifySurfaceDestroyed()
        }
    }

    LaunchedEffect(autoRotate, sessionState) {
        if (!autoRotate) {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            return@LaunchedEffect
        }
        val st = sessionState
        if (st is SessionState.Connected && st.width > 0 && st.height > 0) {
            activity?.requestedOrientation = if (st.width > st.height) {
                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
        }
    }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                coroutineScope.launch {
                    delay(500)
                    session.pushLocalClipboardToRemote()
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val density = LocalDensity.current
        val fabSizePx = with(density) { 46.dp.toPx() }
        val maxFabX = (constraints.maxWidth - fabSizePx).coerceAtLeast(0f)
        val maxFabY = (constraints.maxHeight - fabSizePx).coerceAtLeast(0f)

        var fabOffsetX by remember { mutableStateOf(-1f) }
        var fabOffsetY by remember { mutableStateOf(-1f) }

        LaunchedEffect(maxFabX, maxFabY) {
            if (constraints.maxWidth <= 0 || constraints.maxHeight <= 0) return@LaunchedEffect
            if (fabOffsetX < 0f || fabOffsetY < 0f) {
                fabOffsetX = (maxFabX - with(density) { 16.dp.toPx() }).coerceIn(0f, maxFabX)
                fabOffsetY = (maxFabY / 2f).coerceIn(0f, maxFabY)
            } else {
                // Clamp position whenever orientation/screen size changes so the button never goes off-screen
                fabOffsetX = fabOffsetX.coerceIn(0f, maxFabX)
                fabOffsetY = fabOffsetY.coerceIn(0f, maxFabY)
            }
        }

        val state = sessionState
        val videoRatio = if (state is SessionState.Connected && state.height > 0) {
            state.width.toFloat() / state.height.toFloat()
        } else {
            null
        }

        // 1. Hardware Video Rendering View with Edge Gesture & Touch Detection
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            key(deviceId) {
            AndroidView(
                modifier = if (videoRatio != null) {
                    Modifier.aspectRatio(videoRatio)
                } else {
                    Modifier.fillMaxSize()
                },
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                    isClickable = true
                    isFocusable = true

                    holder.addCallback(object : SurfaceHolder.Callback {
                        override fun surfaceCreated(holder: SurfaceHolder) {
                            if (session.isSessionAlive()) {
                                session.onSurfaceRestored(holder.surface)
                            } else {
                                if (isUsb) {
                                    session.connectUsb(
                                        surface = holder.surface,
                                        maxSize = preset.maxSize,
                                        bitRate = preset.bitRate,
                                        maxFps = preset.maxFps,
                                        autoRotate = autoRotate,
                                        iFrameInterval = preset.iFrameInterval
                                    )
                                } else {
                                    session.connect(
                                        host = targetIp,
                                        port = targetPort,
                                        surface = holder.surface,
                                        maxSize = preset.maxSize,
                                        bitRate = preset.bitRate,
                                        maxFps = preset.maxFps,
                                        autoRotate = autoRotate,
                                        iFrameInterval = preset.iFrameInterval
                                    )
                                }
                            }
                        }

                        override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                            session.coordinateTransformer.updateDimensions(
                                videoW = session.scrcpyVideoWidth,
                                videoH = session.scrcpyVideoHeight,
                                containerW = width,
                                containerH = height
                            )
                        }

                        override fun surfaceDestroyed(holder: SurfaceHolder) {
                            // Keep ADB stream & scrcpy-server alive in background across lock / minimize
                            session.notifySurfaceDestroyed()
                        }
                    })

                    var lastMoveTimestamp = 0L
                    val moveThrottleMs = 8L // ~120 FPS move ceiling to avoid TCP socket congestion while maintaining instant responsiveness

                    setOnTouchListener { v, event ->
                        val ctrl = session.controller
                        val videoW = session.scrcpyVideoWidth
                        val videoH = session.scrcpyVideoHeight

                        if (ctrl != null && videoW > 0 && videoH > 0) {
                            session.coordinateTransformer.updateDimensions(
                                videoW = videoW,
                                videoH = videoH,
                                containerW = v.width,
                                containerH = v.height
                            )

                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                                    val index = event.actionIndex
                                    val pointerId = event.getPointerId(index).toLong()
                                    val targetPoint = session.coordinateTransformer.toTargetCoordinates(event.getX(index), event.getY(index))
                                    if (targetPoint != null) {
                                        ctrl.sendTouchEvent(
                                            action = ControlMessage.ACTION_DOWN,
                                            pointerId = pointerId,
                                            x = targetPoint.x,
                                            y = targetPoint.y,
                                            screenWidth = videoW,
                                            screenHeight = videoH,
                                            pressure = event.getPressure(index)
                                        )
                                    }
                                }

                                MotionEvent.ACTION_MOVE -> {
                                    val now = android.os.SystemClock.uptimeMillis()
                                    if (now - lastMoveTimestamp >= moveThrottleMs) {
                                        lastMoveTimestamp = now
                                        for (index in 0 until event.pointerCount) {
                                            val pointerId = event.getPointerId(index).toLong()
                                            val targetPoint = session.coordinateTransformer.toTargetCoordinates(event.getX(index), event.getY(index))
                                            if (targetPoint != null) {
                                                ctrl.sendTouchEvent(
                                                    action = ControlMessage.ACTION_MOVE,
                                                    pointerId = pointerId,
                                                    x = targetPoint.x,
                                                    y = targetPoint.y,
                                                    screenWidth = videoW,
                                                    screenHeight = videoH,
                                                    pressure = event.getPressure(index)
                                                )
                                            }
                                        }
                                    }
                                }

                                MotionEvent.ACTION_POINTER_UP -> {
                                    val index = event.actionIndex
                                    val pointerId = event.getPointerId(index).toLong()
                                    val targetPoint = session.coordinateTransformer.toTargetCoordinates(event.getX(index), event.getY(index))
                                    if (targetPoint != null) {
                                        ctrl.sendTouchEvent(
                                            action = ControlMessage.ACTION_UP,
                                            pointerId = pointerId,
                                            x = targetPoint.x,
                                            y = targetPoint.y,
                                            screenWidth = videoW,
                                            screenHeight = videoH,
                                            pressure = 0f
                                        )
                                    }
                                }

                                MotionEvent.ACTION_UP -> {
                                    val index = event.actionIndex
                                    val pointerId = event.getPointerId(index).toLong()
                                    val targetPoint = session.coordinateTransformer.toTargetCoordinates(event.getX(index), event.getY(index))
                                    if (targetPoint != null) {
                                        ctrl.sendTouchEvent(
                                            action = ControlMessage.ACTION_UP,
                                            pointerId = pointerId,
                                            x = targetPoint.x,
                                            y = targetPoint.y,
                                            screenWidth = videoW,
                                            screenHeight = videoH,
                                            pressure = 0f
                                        )
                                    }
                                }

                                MotionEvent.ACTION_CANCEL -> {
                                    for (index in 0 until event.pointerCount) {
                                        val pointerId = event.getPointerId(index).toLong()
                                        val targetPoint = session.coordinateTransformer.toTargetCoordinates(event.getX(index), event.getY(index))
                                        if (targetPoint != null) {
                                            ctrl.sendTouchEvent(
                                                action = ControlMessage.ACTION_UP,
                                                pointerId = pointerId,
                                                x = targetPoint.x,
                                                y = targetPoint.y,
                                                screenWidth = videoW,
                                                screenHeight = videoH,
                                                pressure = 0f
                                            )
                                        }
                                    }
                                }
                            }
                            true
                        } else {
                            false
                        }
                    }
                }
            }
        )
            }
        }

        // 2. Slim Single-Line Top Status HUD Overlay
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(
                    WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)
                )
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val state = sessionState
                val isConnected = state is SessionState.Connected
                val deviceTitle = if (state is SessionState.Connected) state.deviceName else stringResource(R.string.mirror_connecting)
                val resText = if (state is SessionState.Connected) "${state.width}×${state.height}" else ""

                // Slim Top Row: Standalone (×) + Main Capsule Pill ([ ● SM-S9080  60fps ▾ | (+) ])
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Standalone Disconnect circle (exact same 38.dp height as pill)
                    Surface(
                        onClick = { onDisconnect() },
                        shape = CircleShape,
                        color = Color(0xD909090B),
                        border = BorderStroke(1.dp, MonoBorder),
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0x22EF4444)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.action_disconnect),
                                tint = Color(0xFFF87171),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Main Capsule Pill (true CircleShape + fixed height prevents corner artifacts)
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD909090B),
                        border = BorderStroke(1.dp, MonoBorder),
                        shadowElevation = 8.dp,
                        modifier = Modifier.height(38.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(start = 12.dp, end = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Device title + fixed-width tabular FPS (zero horizontal jitter)
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable { showDeviceSwitcher = !showDeviceSwitcher }
                                    .padding(horizontal = 4.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusDot(active = isConnected)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = deviceTitle,
                                    color = MonoTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                if (isConnected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.mirror_fps_short, fps),
                                        color = MonoTextSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        textAlign = TextAlign.End,
                                        style = androidx.compose.ui.text.TextStyle(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        modifier = Modifier.width(38.dp)
                                    )
                                }
                                if (connectedDevices.size > 1) {
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Icon(
                                        imageVector = Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.mirror_cd_switch_device),
                                        tint = MonoTextSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(MonoBorder)
                            )
                            Spacer(modifier = Modifier.width(6.dp))

                            // Quick Add / Connect another phone
                            Surface(
                                onClick = {
                                    showDeviceSwitcher = false
                                    onAddDevice()
                                },
                                shape = CircleShape,
                                color = Color(0x26FFFFFF),
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = stringResource(R.string.mirror_cd_add_device),
                                        tint = MonoTextPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Matching Rounded Switcher Popover (replaces boxy DropdownMenu)
                AnimatedVisibility(
                    visible = showDeviceSwitcher,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xEB0E0E12),
                        border = BorderStroke(1.dp, MonoBorder),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .padding(top = 6.dp)
                            .width(232.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            connectedDevices.forEach { dev ->
                                val isActive = dev.id == deviceId
                                val subtitle = when {
                                    isActive && resText.isNotEmpty() -> stringResource(R.string.mirror_res_fps, resText, fps)
                                    dev.params.isUsb -> stringResource(R.string.label_usb_short)
                                    else -> "${dev.params.ip}:${dev.params.port}"
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(
                                            if (isActive) Color(0x1FFFFFFF) else Color.Transparent,
                                            RoundedCornerShape(11.dp)
                                        )
                                        .clickable {
                                            showDeviceSwitcher = false
                                            if (!isActive) onSwitchDevice(dev.id)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    StatusDot(active = dev.session.isSessionAlive())
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = dev.lastKnownName,
                                            color = MonoTextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = subtitle,
                                            color = MonoTextSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            showDeviceSwitcher = false
                                            onDisconnectDevice(dev.id)
                                        },
                                        shape = CircleShape,
                                        color = Color(0x1FEF4444),
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = "Disconnect ${dev.lastKnownName}",
                                                tint = Color(0xFFF87171),
                                                modifier = Modifier.size(12.dp)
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

        // 3. Floating Bottom Controls:
        //    - Left Utility Pill ([ ⏻  ☀ ]) anchored to far left
        //    - Navigation Pill ([ ←  ●  □ ]) mathematically true-center
        AnimatedVisibility(
            visible = showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Left Utility Pill (Power & Display Off/On)
                Surface(
                    shape = CircleShape,
                    color = Color(0xD909090B),
                    border = BorderStroke(1.dp, MonoBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockButton(
                            icon = Icons.Default.PowerSettingsNew,
                            contentDescription = stringResource(R.string.mirror_cd_power),
                            tint = Color(0xFFF87171),
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = { session.controller?.sendPower() }
                        )

                        DockButton(
                            icon = if (isPhysicalScreenOff) Icons.Default.DarkMode else Icons.Default.LightMode,
                            contentDescription = if (isPhysicalScreenOff) stringResource(R.string.mirror_cd_display_on) else stringResource(R.string.mirror_cd_display_off),
                            tint = if (isPhysicalScreenOff) MonoTextPrimary else MonoTextSecondary,
                            size = 38.dp,
                            iconSize = 18.dp,
                            onClick = {
                                isPhysicalScreenOff = !isPhysicalScreenOff
                                session.controller?.setScreenPowerMode(!isPhysicalScreenOff)
                            }
                        )
                    }
                }

                // True-Center Navigation Pill (Back, Home, Recents)
                Surface(
                    shape = CircleShape,
                    color = Color(0xD909090B),
                    border = BorderStroke(1.dp, MonoBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        DockButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.mirror_cd_back),
                            tint = MonoTextPrimary,
                            size = 42.dp,
                            iconSize = 19.dp,
                            onClick = { session.controller?.sendBack() }
                        )

                        DockButton(
                            icon = Icons.Default.FiberManualRecord,
                            contentDescription = stringResource(R.string.mirror_cd_home),
                            tint = MonoTextPrimary,
                            size = 42.dp,
                            iconSize = 18.dp,
                            onClick = { session.controller?.sendHome() }
                        )

                        DockButton(
                            icon = Icons.Default.CropSquare,
                            contentDescription = stringResource(R.string.mirror_cd_recents),
                            tint = MonoTextPrimary,
                            size = 42.dp,
                            iconSize = 19.dp,
                            onClick = { session.controller?.sendRecents() }
                        )
                    }
                }

                // Bottom-Right Standalone Volume Button (opens remote volume slider)
                Surface(
                    onClick = { session.controller?.sendVolumeUp() },
                    shape = CircleShape,
                    color = Color(0xD909090B),
                    border = BorderStroke(1.dp, MonoBorder),
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp, bottom = 1.dp)
                        .size(50.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = stringResource(R.string.mirror_cd_volume),
                            tint = MonoTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 4. Draggable Floating Eye Button (Can be dragged freely anywhere across the screen)
        Surface(
            onClick = { showControls = !showControls },
            shape = CircleShape,
            color = Color(0xD909090B),
            border = BorderStroke(1.dp, MonoBorder),
            shadowElevation = 8.dp,
            modifier = Modifier
                .offset {
                    val x = if (fabOffsetX >= 0f) fabOffsetX.coerceIn(0f, maxFabX).roundToInt() else 0
                    val y = if (fabOffsetY >= 0f) fabOffsetY.coerceIn(0f, maxFabY).roundToInt() else 0
                    IntOffset(x, y)
                }
                .size(46.dp)
                .pointerInput(maxFabX, maxFabY) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        fabOffsetX = (fabOffsetX + dragAmount.x).coerceIn(0f, maxFabX)
                        fabOffsetY = (fabOffsetY + dragAmount.y).coerceIn(0f, maxFabY)
                    }
                }
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (showControls) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (showControls) stringResource(R.string.mirror_cd_hide_controls) else stringResource(R.string.mirror_cd_show_controls),
                    tint = if (showControls) MonoTextSecondary else MonoTextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DockButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    tint: Color = Color.White,
    size: Dp = 44.dp,
    iconSize: Dp = 20.dp
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = Color(0x33FFFFFF),
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
