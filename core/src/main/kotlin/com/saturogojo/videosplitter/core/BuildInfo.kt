package com.saturogojo.videosplitter.core

/**
 * Small, dependency-free values shared by the first Android build and the future planner.
 *
 * The package id and display name are provisional until the user confirms the release identity.
 */
object BuildDefaults {
    const val displayName = "Video Splitter"
    const val provisionalPackageId = "com.saturogojo.videosplitter"
    const val minSdk = 26
    const val targetSdk = 36
    const val provisionalVersionName = "0.1.0"
    const val whatsappStatusMaximumSeconds = 90L
}

/** The product stage shown by the Android build; this is not a device-validation claim. */
enum class ProductStage {
    M0_SHELL,
    HALF_MILESTONE,
    M1_ENGINE_TRIAL,
    V1,
}

/** Parses seconds or mm:ss without accepting ambiguous negative/overflow input. */
fun parseDurationSeconds(input: String): Long? {
    val value = input.trim()
    if (value.isEmpty()) return null

    val components = value.split(":")
    return when (components.size) {
        1 -> components[0].toLongOrNull()?.takeIf { it > 0 }
        2 -> {
            val minutes = components[0].toLongOrNull()
            val seconds = components[1].toLongOrNull()
            if (minutes == null || seconds == null || minutes < 0 || seconds !in 0..59) {
                null
            } else {
                (minutes * 60L + seconds).takeIf { it > 0 }
            }
        }
        else -> null
    }
}
