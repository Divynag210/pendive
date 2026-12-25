package com.pendive.photosync

enum class AccessLevel {
    NONE,
    /** Only the photos the person picked are visible (Android 14 and later). */
    PARTIAL,
    FULL
}

/** Which permissions each Android version needs. */
object Access {
    const val IMAGES = "android.permission.READ_MEDIA_IMAGES"
    const val VIDEO = "android.permission.READ_MEDIA_VIDEO"
    const val SELECTED = "android.permission.READ_MEDIA_VISUAL_USER_SELECTED"
    const val STORAGE = "android.permission.READ_EXTERNAL_STORAGE"
    const val LOCATION = "android.permission.ACCESS_MEDIA_LOCATION"

    fun toRequest(sdk: Int): List<String> = when {
        sdk >= 34 -> listOf(IMAGES, VIDEO, SELECTED, LOCATION)
        sdk >= 33 -> listOf(IMAGES, VIDEO, LOCATION)
        sdk >= 29 -> listOf(STORAGE, LOCATION)
        else -> listOf(STORAGE)
    }

    fun level(sdk: Int, granted: (String) -> Boolean): AccessLevel = when {
        sdk < 33 -> if (granted(STORAGE)) AccessLevel.FULL else AccessLevel.NONE
        granted(IMAGES) && granted(VIDEO) -> AccessLevel.FULL
        granted(IMAGES) || granted(VIDEO) -> AccessLevel.PARTIAL
        sdk >= 34 && granted(SELECTED) -> AccessLevel.PARTIAL
        else -> AccessLevel.NONE
    }
}
