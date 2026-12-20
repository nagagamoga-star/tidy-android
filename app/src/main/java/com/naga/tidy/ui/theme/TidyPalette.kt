package com.naga.tidy.ui.theme

/**
 * Raw design tokens as ARGB longs. Kept free of Compose types so the contrast
 * unit test can run on the plain JVM.
 */
object TidyPalette {
    // Dark (reference) theme
    const val MIDNIGHT = 0xFF090D1AL
    const val NAVY = 0xFF141C30L
    const val NAVY_ELEVATED = 0xFF202B43L
    const val NAVY_HIGHEST = 0xFF2A3654L
    const val CYAN = 0xFF36D9F5L
    const val VIOLET = 0xFF9875FFL
    const val MINT = 0xFF48E5B2L
    const val ICE = 0xFFF4F7FFL
    const val SLATE = 0xFF8996B0L
    const val AMBER = 0xFFFFB86BL
    const val CORAL = 0xFFFF7185L
    const val DARK_OUTLINE = 0xFF5D6B8CL
    const val DARK_OUTLINE_VARIANT = 0xFF2B3654L

    // Light theme: darker accent shades so text and controls pass AA on white
    const val LIGHT_BG = 0xFFF4F7FCL
    const val WHITE = 0xFFFFFFFFL
    const val LIGHT_CONTAINER_HIGH = 0xFFEDF1F9L
    const val LIGHT_CONTAINER_HIGHEST = 0xFFE3E9F4L
    const val DEEP_NAVY = 0xFF0B1530L
    const val LIGHT_TEXT_SECONDARY = 0xFF4A5878L
    const val LIGHT_CYAN = 0xFF007890L
    const val LIGHT_VIOLET = 0xFF6A44E0L
    const val LIGHT_SUCCESS = 0xFF0A7F5EL
    const val LIGHT_WARNING = 0xFFA35A00L
    const val LIGHT_DANGER = 0xFFC7243FL
    const val LIGHT_OUTLINE = 0xFF6F7C9AL
    const val LIGHT_OUTLINE_VARIANT = 0xFFD5DDEBL
}
