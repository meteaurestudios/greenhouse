package org.androidaudioplugin.greenhouse.ui.theme

import androidx.compose.ui.graphics.Color

// Refined Luxury Audio Dark Palette (Neutral Velvet Graphite & Titanium, Zero Green Mud)
val StudioBackground = Color(0xFF121316)     // Sumptuous Deep Neutral Obsidian
val StudioSurface = Color(0xFF191B20)        // Satin Dark Titanium Console Surface
val StudioSurfaceVariant = Color(0xFF23252C) // Tactile Module Well / Card Surface
val StudioSurfaceElevated = Color(0xFF353944)// Elevated Button & Control Container
val StudioTileSelected = Color(0xFF353944)   // The selected slot's chip: lighter again
val StudioTile = Color(0xFF2B2E36)           // Slot chip in the header: a step lighter than the header
val StudioPanelBorder = Color(0xFF454A57)    // Precision-Milled Neutral Hardware Border

// Sophisticated Boutique Accents (Warm & Elegant, Not Techy/Geeky)
val SproutGreen = Color(0xFF5ED5A0)          // Refined Champagne Mint / Organic Jade (Primary Brand Accent)
val SproutGreenBright = Color(0xFF7DE0B4)    // Luminous Jade Glow
val BlossomCoral = Color(0xFFFF7A6B)         // Warm Luxury Coral-Rose (Secondary Accent)
val BlossomCoralSoft = Color(0xFFFFA599)     // Soft Rosy Peach
val PeriwinkleBlue = Color(0xFF8CA7F8)       // Slate Lavender / Periwinkle (Icon Backdrop Accent)
val WarmSunbeam = Color(0xFFF5B738)          // Warm Champagne Gold
val TangerineGlow = Color(0xFFF79440)        // Warm Terracotta Amber (Sequencer Undo Take)
val BerryRose = Color(0xFFE84360)            // Deep Studio Ruby Rose (Bypass / Record / Warning)

// Backward-compatible Theme Aliases
val AccentCyan = PeriwinkleBlue
val AccentViolet = BlossomCoral
val SignalGreen = SproutGreen
val WarningOrange = WarmSunbeam
val DangerRed = BerryRose

val NeonCyan = SproutGreen

// High-Contrast Refined Typography
val TextPrimary = Color(0xFFF9F9FB)          // Warm Porcelain / Crisp Luxury Ivory
val TextSecondary = Color(0xFFB6BAC6)        // Neutral Platinum / Warm Titanium Silver
val TextMuted = Color(0xFF858A9B)            // Refined Slate Graphite

// Hardware Controls & Meters
// Knob and fader tracks sit on filled control tiles (StudioSurfaceVariant): one step lighter
val KnobArcBackground = StudioPanelBorder
val MeterTrackBackground = Color(0xFF0F1013)
val MeterNormalColor = SproutGreen
val MeterWarningColor = WarmSunbeam
val MeterClipColor = BerryRose

// Keyboard Colors
val KeyboardWhiteKey = Color(0xFFFAF9F6)      // Warm Lustrous Ivory Porcelain
val KeyboardBlackKey = Color(0xFF1B1D21)      // Satin Ebony / Matte Obsidian
val KeyboardDivider = Color(0xFF282A30)       // Precision Hairline Slit
val KeyboardBlackKeyOutline = Color(0xFF383C44)// Milled Bezel

/** The colour that identifies a slot: the instrument's, or an effect's. */
fun slotAccentColor(slotIndex: Int): Color {
    return if (slotIndex == 0) {
        BlossomCoral
    } else {
        PeriwinkleBlue
    }
}
