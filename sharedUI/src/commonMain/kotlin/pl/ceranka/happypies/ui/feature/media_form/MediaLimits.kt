package pl.ceranka.happypies.ui.feature.media_form

import pl.ceranka.happypies.data.media.MediaType

private const val MEGABYTE = 1024L * 1024

sealed interface MediaCountLimit {
    fun isExceededBy(count: Int): Boolean
    fun allowsMoreThan(count: Int): Boolean

    /** For the file picker, where `null` means no limit. */
    fun pickerMaxItemsAfter(count: Int): Int?

    data object Unlimited : MediaCountLimit {
        override fun isExceededBy(count: Int): Boolean = false
        override fun allowsMoreThan(count: Int): Boolean = true
        override fun pickerMaxItemsAfter(count: Int): Int? = null
    }

    data class AtMost(val maxCount: Int) : MediaCountLimit {
        override fun isExceededBy(count: Int): Boolean = count > maxCount
        override fun allowsMoreThan(count: Int): Boolean = count < maxCount
        override fun pickerMaxItemsAfter(count: Int): Int? = (maxCount - count).coerceAtLeast(1)
    }
}

data class MediaLimits(
    val photoCount: MediaCountLimit,
    val videoCount: MediaCountLimit,
    val maxPhotoBytes: Long,
    val maxVideoBytes: Long
) {
    fun countLimitOf(type: MediaType): MediaCountLimit = when (type) {
        MediaType.PHOTO -> photoCount
        MediaType.VIDEO -> videoCount
    }

    fun maxSizeBytesOf(type: MediaType): Long = when (type) {
        MediaType.PHOTO -> maxPhotoBytes
        MediaType.VIDEO -> maxVideoBytes
    }

    val maxVideoMegabytes: Long get() = maxVideoBytes / MEGABYTE

    companion object {
        val REPORT = MediaLimits(
            photoCount = MediaCountLimit.AtMost(5),
            videoCount = MediaCountLimit.AtMost(3),
            maxPhotoBytes = 5 * MEGABYTE,
            maxVideoBytes = 35 * MEGABYTE
        )
        val MATERIAL = MediaLimits(
            photoCount = MediaCountLimit.Unlimited,
            videoCount = MediaCountLimit.Unlimited,
            maxPhotoBytes = 5 * MEGABYTE,
            maxVideoBytes = 150 * MEGABYTE
        )
    }
}