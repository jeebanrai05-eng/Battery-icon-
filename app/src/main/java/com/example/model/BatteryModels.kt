package com.example.model

import androidx.compose.ui.graphics.Color

enum class StyleCategory(val label: String) {
    ALL("All"),
    CUTE("Cute"),
    ANIMATED("Animated"),
    GLOW("Glow"),
    MINIMAL("Minimal")
}

enum class BatteryMood(
    val title: String,
    val message: String,
    val badgeSymbol: String,
    val accentHex: Long
) {
    CHARGING("Powering Up", "Yippee! Charging fast", "⚡", 0xFF00C853),
    SUPER_HAPPY("Super Happy", "Full of playful energy!", "♥", 0xFFE91E63),
    CHEERFUL("Feeling Great", "Ready for adventures", "★", 0xFF00A870),
    CALM("Cozy Mode", "Save a little energy", "☾", 0xFFFFA000),
    SLEEPY("Sleepy Low", "Time to find a charger!", "Zzz", 0xFFFF3D57);

    companion object {
        fun from(level: Int, isCharging: Boolean): BatteryMood = when {
            isCharging -> CHARGING
            level >= 80 -> SUPER_HAPPY
            level >= 50 -> CHEERFUL
            level >= 21 -> CALM
            else -> SLEEPY
        }
    }
}

enum class MashaPoseType {
    DUO_PEEK,
    SIT_ON_TOP,
    HOLD_SIDE,
    CUSTOM_HUG,
    CUSTOM_CHILL,
    PHOTO_CIRCLE
}

enum class MashaIconStyle(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val category: StyleCategory,
    val startColor: Long,
    val endColor: Long,
    val surfaceBg: Long,
    val badgeColor: Long,
    val isDarkCard: Boolean = false,
    val useFullPhoto: Boolean = false,
    val poseType: MashaPoseType = MashaPoseType.DUO_PEEK
) {
    CUSTOM_HUG_STYLE(
        id = "custom_hug_style",
        displayName = "Hug Love",
        subtitle = "3D Masha hugging with glowing hearts",
        category = StyleCategory.CUTE,
        startColor = 0xFFFF66C4,
        endColor = 0xFFE01483,
        surfaceBg = 0xFFFFECF5,
        badgeColor = 0xFFFFD54F,
        isDarkCard = false,
        poseType = MashaPoseType.CUSTOM_HUG
    ),
    CUSTOM_CHILL_STYLE(
        id = "custom_chill_style",
        displayName = "Bestie Peek",
        subtitle = "3D peeking together with pink hearts",
        category = StyleCategory.GLOW,
        startColor = 0xFFFF70C8,
        endColor = 0xFFD9167F,
        surfaceBg = 0xFFFFE6F3,
        badgeColor = 0xFFFF80CC,
        isDarkCard = false,
        poseType = MashaPoseType.CUSTOM_CHILL
    ),
    BERRY_PEEK(
        id = "berry_peek",
        displayName = "Masha & Bear",
        subtitle = "Peeking together over battery",
        category = StyleCategory.CUTE,
        startColor = 0xFFFF59B6,
        endColor = 0xFFE91E8C,
        surfaceBg = 0xFFFFE6F3,
        badgeColor = 0xFFFFD54F,
        poseType = MashaPoseType.DUO_PEEK
    ),
    LOVE_HEART(
        id = "love_heart",
        displayName = "Sweet Sit",
        subtitle = "Sitting playfully on battery",
        category = StyleCategory.CUTE,
        startColor = 0xFFFF88B5,
        endColor = 0xFFFF4D8D,
        surfaceBg = 0xFFFFEAF2,
        badgeColor = 0xFFFF1744,
        poseType = MashaPoseType.SIT_ON_TOP
    ),
    RIBBON_STICKER(
        id = "ribbon_sticker",
        displayName = "Hold & Love",
        subtitle = "Standing beside with heart",
        category = StyleCategory.CUTE,
        startColor = 0xFFFF7AA8,
        endColor = 0xFFEA4C89,
        surfaceBg = 0xFFFFECF4,
        badgeColor = 0xFFFF4081,
        poseType = MashaPoseType.HOLD_SIDE
    ),
    EMERALD_FOREST(
        id = "emerald_forest",
        displayName = "Forest Photo",
        subtitle = "Classic tree photo orbiting 3D",
        category = StyleCategory.ANIMATED,
        startColor = 0xFF00E676,
        endColor = 0xFF00895A,
        surfaceBg = 0xFFD9FAEA,
        badgeColor = 0xFF69F0AE,
        useFullPhoto = true,
        poseType = MashaPoseType.PHOTO_CIRCLE
    ),
    LIQUID_WAVE(
        id = "liquid_wave",
        displayName = "Wave Surfer",
        subtitle = "Masha surfing energy wave",
        category = StyleCategory.ANIMATED,
        startColor = 0xFF29B6F6,
        endColor = 0xFF00838F,
        surfaceBg = 0xFFDDF5FF,
        badgeColor = 0xFF80DEEA,
        poseType = MashaPoseType.SIT_ON_TOP
    ),
    NEON_GLOW(
        id = "neon_glow",
        displayName = "Neon Duo",
        subtitle = "Dark glow with Masha & Bear",
        category = StyleCategory.GLOW,
        startColor = 0xFF00E5FF,
        endColor = 0xFFFF2E93,
        surfaceBg = 0xFF191224,
        badgeColor = 0xFF00E5FF,
        isDarkCard = true,
        poseType = MashaPoseType.DUO_PEEK
    ),
    BUBBLE_POP(
        id = "bubble_pop",
        displayName = "Bubble Hop",
        subtitle = "Hopping across candy bubbles",
        category = StyleCategory.ANIMATED,
        startColor = 0xFFAB47BC,
        endColor = 0xFFEC407A,
        surfaceBg = 0xFFF6E4FF,
        badgeColor = 0xFFFF80AB,
        poseType = MashaPoseType.HOLD_SIDE
    ),
    ORBITAL_RING(
        id = "orbital_ring",
        displayName = "Halo Ring",
        subtitle = "3D orbital arc around Masha",
        category = StyleCategory.ANIMATED,
        startColor = 0xFFFF9800,
        endColor = 0xFFFF2E86,
        surfaceBg = 0xFFFFF1E0,
        badgeColor = 0xFFFFCA28,
        poseType = MashaPoseType.PHOTO_CIRCLE
    ),
    GOLDEN_SUN(
        id = "golden_sun",
        displayName = "Sunny Duo",
        subtitle = "Golden sunrise with Bear",
        category = StyleCategory.GLOW,
        startColor = 0xFFFFD54F,
        endColor = 0xFFFF8F00,
        surfaceBg = 0xFFFFF5D4,
        badgeColor = 0xFFFFAB00,
        poseType = MashaPoseType.DUO_PEEK
    ),
    NIGHT_MOON(
        id = "night_moon",
        displayName = "Starry Sit",
        subtitle = "Bedtime moon watching stars",
        category = StyleCategory.GLOW,
        startColor = 0xFF7C4DFF,
        endColor = 0xFF3949AB,
        surfaceBg = 0xFF1B1936,
        badgeColor = 0xFFFFE57F,
        isDarkCard = true,
        poseType = MashaPoseType.SIT_ON_TOP
    ),
    TWIN_CAPSULE(
        id = "twin_capsule",
        displayName = "Segment Bar",
        subtitle = "Holding 5-step power bars",
        category = StyleCategory.MINIMAL,
        startColor = 0xFF26A69A,
        endColor = 0xFF00796B,
        surfaceBg = 0xFFE0F5F2,
        badgeColor = 0xFF4DB6AC,
        poseType = MashaPoseType.HOLD_SIDE
    ),
    FROST_CRYSTAL(
        id = "frost_crystal",
        displayName = "Frost Glass",
        subtitle = "Icy minimal sit cutout",
        category = StyleCategory.MINIMAL,
        startColor = 0xFF64B5F6,
        endColor = 0xFF42A5F5,
        surfaceBg = 0xFFE7F4FF,
        badgeColor = 0xFF90CAF9,
        poseType = MashaPoseType.SIT_ON_TOP
    );

    companion object {
        fun fromId(id: String?): MashaIconStyle = entries.firstOrNull { it.id == id } ?: BERRY_PEEK
    }
}

enum class StatusBarTheme(
    val id: String,
    val label: String,
    val startColor: Long,
    val endColor: Long,
    val isLightContent: Boolean = true
) {
    BERRY("berry", "Blush", 0xFFFFE6EE, 0xFFFFD1E2, isLightContent = false),
    SUN("sun", "Cream", 0xFFFFF5E1, 0xFFFFE5B4, isLightContent = false),
    MINT("mint", "Mint", 0xFFD9F7EC, 0xFFB8EEDD, isLightContent = false),
    SKY("sky", "Pink", 0xFFD81B60, 0xFFFF5C93),
    VIOLET("violet", "Violet", 0xFF7B1FA2, 0xFFBA68C8),
    RAINBOW("rainbow", "Rainbow", 0xFFFF2E86, 0xFF00C6FF),
    MIDNIGHT("midnight", "Night", 0xFF14111F, 0xFF2E2242);

    companion object {
        fun fromId(id: String?): StatusBarTheme = entries.firstOrNull { it.id == id } ?: BERRY
    }
}

enum class StatusBarAvatarMode(val id: String, val label: String) {
    PEEK("peek", "Duo"),
    CIRCLE("circle", "Sit"),
    STICKER("sticker", "Hold"),
    HUG_FRAME("hug_frame", "Hug"),
    CHILL_FRAME("chill_frame", "Bestie"),
    FULL("full", "Photo");

    companion object {
        fun fromId(id: String?): StatusBarAvatarMode = entries.firstOrNull { it.id == id } ?: PEEK
    }
}

data class BatterySnapshot(
    val level: Int = 0,
    val levelAvailable: Boolean = true,
    val isCharging: Boolean = false,
    val powerSource: String = "Not Available",
    val healthLabel: String = "Not Available",
    val healthAvailable: Boolean = false,
    val temperatureC: Float? = null,
    val voltageMv: Int? = null,
    val technology: String? = null,
    val statusLabel: String = "Unknown"
) {
    val mood: BatteryMood get() = BatteryMood.from(level, isCharging)
    val voltageVolts: Float? get() = voltageMv?.takeIf { it > 0 }?.let { it / 1000f }
}

data class AppPrefsState(
    val selectedStyle: MashaIconStyle = MashaIconStyle.BERRY_PEEK,
    val customPhotoUri: String? = null,
    val notificationEnabled: Boolean = false,
    val overlayEnabled: Boolean = false,
    val setupCompleted: Boolean = false,
    val fullCoverStatusBar: Boolean = true,
    val overlayAnimationEnabled: Boolean = true,
    val barTheme: StatusBarTheme = StatusBarTheme.BERRY,
    val barAvatarMode: StatusBarAvatarMode = StatusBarAvatarMode.PEEK,
    val barHeightDp: Float = 40f,
    val barOpacity: Float = 1.0f,
    val barTopOffsetDp: Float = 0f,
    val barCornerRadiusDp: Float = 0f,
    val showClock: Boolean = true,
    val showSignal: Boolean = true,
    val showWifi: Boolean = true,
    val showPercentage: Boolean = true
)

fun MashaIconStyle.accentStartColor(): Color = Color(startColor)
fun MashaIconStyle.accentEndColor(): Color = Color(endColor)
fun MashaIconStyle.cardBgColor(): Color = Color(surfaceBg)
