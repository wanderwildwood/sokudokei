package com.wanderwildwood.sokudokei.ui

/** The height of the large speed's line, as a multiple of its size. */
internal const val SPEED_LINE = 1.2f

private const val SPEED_MOST = 190f
private const val SPEED_LEAST = 48f

/**
 * The type size (in dp) of the large speed: as big as [width] and [height] (dp) allow, given
 * that the figures are [widthAt100] dp wide at a size of 100 dp.
 */
internal fun speedSize(width: Float, height: Float, widthAt100: Float): Float {
    val byWidth = if (widthAt100 > 0f) width * 100f / widthAt100 else SPEED_MOST
    return minOf(SPEED_MOST, byWidth, height / SPEED_LINE).coerceAtLeast(SPEED_LEAST)
}
