package com.revivelink.ui

enum class ConnectionMode {
    WIFI,
    USB
}

data class ResolutionOption(
    val label: String,
    val maxSize: Int, // 0 = native Max resolution (omit max_size in scrcpy-server)
    val iFrameInterval: Int
)

val DefaultResolutionOptions = listOf(
    ResolutionOption(label = "360p", maxSize = 360, iFrameInterval = 4),
    ResolutionOption(label = "480p", maxSize = 480, iFrameInterval = 4),
    ResolutionOption(label = "720p", maxSize = 720, iFrameInterval = 2),
    ResolutionOption(label = "1080p", maxSize = 1080, iFrameInterval = 2),
    ResolutionOption(label = "Max", maxSize = 0, iFrameInterval = 2)
)

val DefaultFpsOptions = listOf(30, 60, 90)

data class StreamQualityPreset(
    val title: String,
    val subtitle: String,
    val badge: String = "",
    val maxSize: Int,
    val bitRate: Int,
    val maxFps: Int,
    val iFrameInterval: Int = 2,
    val isZeroLag: Boolean = false
)

fun computeSmartBitrate(maxSize: Int, fps: Int): Int {
    return when (maxSize) {
        360 -> when {
            fps >= 90 -> 1_600_000
            fps >= 60 -> 1_200_000
            else -> 800_000
        }
        480 -> when {
            fps >= 90 -> 2_400_000
            fps >= 60 -> 1_800_000
            else -> 1_200_000
        }
        720 -> when {
            fps >= 90 -> 5_500_000
            fps >= 60 -> 4_000_000
            else -> 2_500_000
        }
        1080 -> when {
            fps >= 90 -> 10_000_000
            fps >= 60 -> 8_000_000
            else -> 6_000_000
        }
        else -> when { // Max (native resolution)
            fps >= 90 -> 16_000_000
            fps >= 60 -> 12_000_000
            else -> 8_000_000
        }
    }
}

fun formatBitrateLabel(bitRate: Int): String {
    val mbps = bitRate / 1_000_000f
    return if (mbps == mbps.toInt().toFloat()) {
        "${mbps.toInt()} Mbps"
    } else {
        "${"%.1f".format(mbps)} Mbps"
    }
}

fun buildQualityPreset(resolution: ResolutionOption, fps: Int): StreamQualityPreset {
    val bitRate = computeSmartBitrate(resolution.maxSize, fps)
    return StreamQualityPreset(
        title = "${resolution.label} · $fps FPS",
        subtitle = formatBitrateLabel(bitRate),
        maxSize = resolution.maxSize,
        bitRate = bitRate,
        maxFps = fps,
        iFrameInterval = resolution.iFrameInterval,
        isZeroLag = resolution.maxSize in 1..720
    )
}
