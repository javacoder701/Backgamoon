package com.example.customization

import androidx.compose.ui.graphics.Color

enum class DiceMaterial {
    PLASTIC,
    WOOD,
    METAL,
    CRYSTAL
}

enum class DiceSkin(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val material: DiceMaterial,
    val bodyColor: Color,
    val bodyHighlight: Color,
    val bodyShadow: Color,
    val pipColor: Color,
    val pipSixAccent: Color,
    val borderColor: Color,
    val alpha: Float = 1f
) {
    CLASSIC_IVORY(
        "classic_ivory", "Classic Ivory", "Warm bone & ebony pips", DiceMaterial.PLASTIC,
        Color(0xFFF3EAD8), Color(0xFFFFFBF2), Color(0xFFD5C7AD),
        Color(0xFF1D1814), Color(0xFF9E2A2B), Color(0xFFCBB898)
    ),
    BLACK_LUXURY(
        "black_luxury", "Black Luxury", "Obsidian resin & 24K gold", DiceMaterial.PLASTIC,
        Color(0xFF1A191B), Color(0xFF333036), Color(0xFF0C0B0D),
        Color(0xFFE5C158), Color(0xFFFFDF7E), Color(0xFF524424)
    ),
    TRANSPARENT_CRYSTAL(
        "crystal", "Crystal Quartz", "Faceted clear glass", DiceMaterial.CRYSTAL,
        Color(0xFFCDE9F6), Color(0xFFF2FBFF), Color(0xFF8AB8D0),
        Color(0xFF16324A), Color(0xFF1D5B8C), Color(0xFFE5F6FF), alpha = 0.78f
    ),
    GOLDEN(
        "golden", "24K Gold", "Solid burnished bullion", DiceMaterial.METAL,
        Color(0xFFD9AE3B), Color(0xFFFFE58A), Color(0xFF9A7315),
        Color(0xFF281A04), Color(0xFF5A160B), Color(0xFFFFECAA)
    ),
    RED_CASINO(
        "red_casino", "Monte Carlo Ruby", "Translucent casino acrylic", DiceMaterial.PLASTIC,
        Color(0xFFB31B26), Color(0xFFE63E4A), Color(0xFF6B0B12),
        Color(0xFFFDF8EE), Color(0xFFFFE082), Color(0xFFEF6A73), alpha = 0.90f
    ),
    MARBLE(
        "marble", "Carrara Marble", "Veined Italian stone", DiceMaterial.CRYSTAL,
        Color(0xFFE7E5E0), Color(0xFFFAF9F7), Color(0xFFB7B3AA),
        Color(0xFF2B3036), Color(0xFFB38B32), Color(0xFFD4D0C7)
    ),
    METALLIC(
        "metallic", "Brushed Titanium", "Machined precision steel", DiceMaterial.METAL,
        Color(0xFF8E97A1), Color(0xFFC8D0D8), Color(0xFF535B63),
        Color(0xFF111417), Color(0xFFD96B27), Color(0xFFB4BDC7)
    ),
    WOODEN(
        "wooden", "Carved Rosewood", "Hand-turned hardwood", DiceMaterial.WOOD,
        Color(0xFF7B4326), Color(0xFFA6643E), Color(0xFF4B2512),
        Color(0xFFF5DFC0), Color(0xFFE8B45E), Color(0xFF5E3119)
    ),
    NEON(
        "neon", "Cyber Emerald", "Luminescent edge glow", DiceMaterial.PLASTIC,
        Color(0xFF102421), Color(0xFF1B453F), Color(0xFF071311),
        Color(0xFF39FFBF), Color(0xFFFF4EDB), Color(0xFF39FFBF)
    );

    companion object {
        fun fromId(id: String): DiceSkin = entries.find { it.id == id } ?: CLASSIC_IVORY
    }
}

enum class BoardSkin(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val frameOuter: Color,
    val frameInner: Color,
    val frameTrim: Color,
    val surfaceColor: Color,
    val surfaceSecondary: Color,
    val barColor: Color,
    val pointLight: Color,
    val pointDark: Color,
    val pointBorder: Color,
    val labelColor: Color
) {
    CLASSIC_WOOD(
        "classic_wood", "Classic Heritage", "Warm oak & walnut inlay",
        Color(0xFF4A2B18), Color(0xFF6B4126), Color(0xFFC59B47),
        Color(0xFFDDC7A0), Color(0xFFCBB288), Color(0xFF54321D),
        Color(0xFFA63D2D), Color(0xFF2B2019), Color(0x443B2314), Color(0xFFE8D8BE)
    ),
    DARK_WALNUT(
        "dark_walnut", "Dark Walnut", "Aged espresso & brass",
        Color(0xFF21140E), Color(0xFF362118), Color(0xFFD4AF37),
        Color(0xFF2D211A), Color(0xFF251B15), Color(0xFF241610),
        Color(0xFF8C6239), Color(0xFF14100D), Color(0x44D4AF37), Color(0xFFD4C1A5)
    ),
    LUXURY_MAHOGANY(
        "mahogany", "Royal Mahogany", "Deep crimson wood & gold",
        Color(0xFF3D1310), Color(0xFF5B1E19), Color(0xFFE2BE5A),
        Color(0xFF421A17), Color(0xFF371412), Color(0xFF491713),
        Color(0xFFC4944A), Color(0xFF1B0C0B), Color(0x55E2BE5A), Color(0xFFF2DEC0)
    ),
    BLACK_GOLD(
        "black_gold", "Obsidian & Gold", "Matte onyx & bullion trim",
        Color(0xFF0E0E10), Color(0xFF1C1C20), Color(0xFFE5C158),
        Color(0xFF141417), Color(0xFF101013), Color(0xFF18181C),
        Color(0xFFD4AF37), Color(0xFF26262B), Color(0x66E5C158), Color(0xFFE5C158)
    ),
    ROYAL_BLUE(
        "royal_blue", "Royal Sapphire", "Navy baize & silver",
        Color(0xFF101D33), Color(0xFF1B3052), Color(0xFFC9D4E3),
        Color(0xFF132642), Color(0xFF0F2038), Color(0xFF14243D),
        Color(0xFF4B7BB8), Color(0xFF0A1424), Color(0x44C9D4E3), Color(0xFFD6E2F0)
    ),
    GREEN_CASINO(
        "green_casino", "Monte Carlo Baize", "Tournament emerald felt",
        Color(0xFF3B2214), Color(0xFF563420), Color(0xFFD8B454),
        Color(0xFF124D36), Color(0xFF0E3F2C), Color(0xFF432717),
        Color(0xFFC93A3A), Color(0xFFE6DEC8), Color(0x440B291D), Color(0xFFE8DFC9)
    ),
    MINIMALIST_MODERN(
        "minimalist", "Nordic Minimalist", "Ash wood & slate matte",
        Color(0xFF2E3238), Color(0xFF3F454D), Color(0xFF9AA3AE),
        Color(0xFFE8E4DC), Color(0xFFDCD7CD), Color(0xFF333840),
        Color(0xFF5E6A75), Color(0xFF22262B), Color(0x3322262B), Color(0xFFD8DCDF)
    ),
    MARBLE_LUXURY(
        "marble_luxury", "Imperial Marble", "Nero Marquina & travertine",
        Color(0xFF1E1E20), Color(0xFF2F2F33), Color(0xFFD4B56A),
        Color(0xFF272729), Color(0xFF202022), Color(0xFF242426),
        Color(0xFFD8D0C1), Color(0xFF454549), Color(0x44D4B56A), Color(0xFFE6DFD3)
    ),
    VINTAGE_LEATHER(
        "vintage_leather", "Vintage Leather", "Stitched cognac & saddle",
        Color(0xFF3B2314), Color(0xFF5C3822), Color(0xFFC89D54),
        Color(0xFF7B4A2D), Color(0xFF6E4126), Color(0xFF482B19),
        Color(0xFFD6B98E), Color(0xFF2E1A10), Color(0x552E1A10), Color(0xFFF0DEC2)
    ),
    MEDIEVAL(
        "medieval", "Sovereign Keep", "Ironwood & heraldic crimson",
        Color(0xFF241D18), Color(0xFF3A2F27), Color(0xFFB59449),
        Color(0xFF312822), Color(0xFF29211C), Color(0xFF2B221D),
        Color(0xFF8E2424), Color(0xFF191512), Color(0x55B59449), Color(0xFFD9C7A3)
    ),
    PERSIAN(
        "persian", "Isfahan Heritage", "Turquoise, lapis & gold filigree",
        Color(0xFF1B2B3A), Color(0xFF274056), Color(0xFFE3BE5E),
        Color(0xFF123B48), Color(0xFF0E303B), Color(0xFF1D3144),
        Color(0xFF248C8E), Color(0xFFA8332E), Color(0x66E3BE5E), Color(0xFFF4DFB0)
    );

    companion object {
        fun fromId(id: String): BoardSkin = entries.find { it.id == id } ?: DARK_WALNUT
    }
}

enum class CheckerSkin(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val p1Base: Color,
    val p1Highlight: Color,
    val p1Rim: Color,
    val p2Base: Color,
    val p2Highlight: Color,
    val p2Rim: Color,
    val isTranslucent: Boolean = false,
    val isMetallic: Boolean = false
) {
    CLASSIC_WOOD(
        "classic_wood", "Turned Hardwood", "Maple & dark rosewood",
        Color(0xFFE7CFA8), Color(0xFFFFF3DC), Color(0xFFB39467),
        Color(0xFF3E2216), Color(0xFF693D29), Color(0xFF211009)
    ),
    IVORY(
        "ivory", "Ivory & Onyx", "Cream ivory & midnight black",
        Color(0xFFF2EAD9), Color(0xFFFFFFFF), Color(0xFFC8B99B),
        Color(0xFF1D1B1C), Color(0xFF423D40), Color(0xFF0B0A0B)
    ),
    BLACK_WHITE(
        "black_white", "Porcelain & Carbon", "Crisp monochrome",
        Color(0xFFF5F6F7), Color(0xFFFFFFFF), Color(0xFFBDC3C9),
        Color(0xFF14171A), Color(0xFF343B42), Color(0xFF08090B)
    ),
    RED_BLACK(
        "red_black", "Crimson & Ebony", "Venetian lacquer",
        Color(0xFFB9262B), Color(0xFFE85258), Color(0xFF6E1114),
        Color(0xFF1B1A1D), Color(0xFF3D3A42), Color(0xFF0B0A0C)
    ),
    MARBLE(
        "marble", "Polished Marble", "Carrara & Verde Alpi",
        Color(0xFFEBE7DE), Color(0xFFFFFFFF), Color(0xFFBEB7A9),
        Color(0xFF1C4236), Color(0xFF35725E), Color(0xFF0F261F)
    ),
    GOLD_SILVER(
        "gold_silver", "Gold & Silver", "Bullion & sterling",
        Color(0xFFD6AC3A), Color(0xFFFFEA94), Color(0xFF8C6914),
        Color(0xFFC2C9D1), Color(0xFFF2F6FA), Color(0xFF7B838C),
        isMetallic = true
    ),
    CRYSTAL(
        "crystal", "Crystal Prism", "Amber & sapphire glass",
        Color(0xFFD8EFFA), Color(0xFFFFFFFF), Color(0xFF7BB8D8),
        Color(0xFF4D2B7A), Color(0xFF8E5CD4), Color(0xFF281345),
        isTranslucent = true
    ),
    CARBON_FIBER(
        "carbon_fiber", "Carbon & Titanium", "Motorsport weave",
        Color(0xFFD4D8DE), Color(0xFFF4F7FA), Color(0xFF7F8791),
        Color(0xFF22252A), Color(0xFF464C54), Color(0xFF111316)
    ),
    LUXURY_METALLIC(
        "luxury_metallic", "Champagne & Gunmetal", "Anodized alloy",
        Color(0xFFD4B483), Color(0xFFF7E2BD), Color(0xFF8A6E43),
        Color(0xFF3B414A), Color(0xFF6A7382), Color(0xFF1E2228),
        isMetallic = true
    );

    companion object {
        fun fromId(id: String): CheckerSkin = entries.find { it.id == id } ?: IVORY
    }
}

enum class BoardLighting(val id: String, val displayName: String, val glowAlpha: Float, val tint: Color) {
    WARM_GALLERY("warm_gallery", "Gallery Spotlight", 0.22f, Color(0xFFFFD89C)),
    DAYLIGHT("daylight", "Crisp Daylight", 0.14f, Color(0xFFFFFFFF)),
    CANDLELIGHT("candlelight", "Amber Candlelight", 0.28f, Color(0xFFFFAE52)),
    CASINO_SPOT("casino_spot", "Casino Table Lamp", 0.20f, Color(0xFFE7FFE8));

    companion object {
        fun fromId(id: String): BoardLighting = entries.find { it.id == id } ?: WARM_GALLERY
    }
}

enum class TabletopEnvironment(
    val id: String,
    val displayName: String,
    val topColor: Color,
    val bottomColor: Color
) {
    DARK_OAK("dark_oak", "Walnut Study", Color(0xFF1A120D), Color(0xFF0A0705)),
    VELVET_LOUNGE("velvet_lounge", "Emerald Lounge", Color(0xFF0B1F18), Color(0xFF050E0B)),
    MARBLE_TERRACE("marble_terrace", "Nocturne Slate", Color(0xFF14181F), Color(0xFF090B0E)),
    PERSIAN_CARPET("persian_carpet", "Crimson Salon", Color(0xFF261012), Color(0xFF0F0607));

    companion object {
        fun fromId(id: String): TabletopEnvironment = entries.find { it.id == id } ?: DARK_OAK
    }
}

data class CustomizationConfig(
    val boardSkinId: String = BoardSkin.DARK_WALNUT.id,
    val checkerSkinId: String = CheckerSkin.IVORY.id,
    val diceSkinId: String = DiceSkin.CLASSIC_IVORY.id,
    val diceSizeScale: Float = 1.0f,
    val lightingId: String = BoardLighting.WARM_GALLERY.id,
    val environmentId: String = TabletopEnvironment.DARK_OAK.id,
    val customSurfaceArgb: Long? = null,
    val customFrameArgb: Long? = null,
    val customPointLightArgb: Long? = null,
    val customPointDarkArgb: Long? = null,
    val customP1CheckerArgb: Long? = null,
    val customP2CheckerArgb: Long? = null,
    val customDiceArgb: Long? = null
) {
    val boardSkin: BoardSkin get() = BoardSkin.fromId(boardSkinId)
    val checkerSkin: CheckerSkin get() = CheckerSkin.fromId(checkerSkinId)
    val diceSkin: DiceSkin get() = DiceSkin.fromId(diceSkinId)
    val lighting: BoardLighting get() = BoardLighting.fromId(lightingId)
    val environment: TabletopEnvironment get() = TabletopEnvironment.fromId(environmentId)

    fun effectiveSurfaceColor(): Color = customSurfaceArgb?.let { Color(it) } ?: boardSkin.surfaceColor
    fun effectiveFrameColor(): Color = customFrameArgb?.let { Color(it) } ?: boardSkin.frameOuter
    fun effectivePointLight(): Color = customPointLightArgb?.let { Color(it) } ?: boardSkin.pointLight
    fun effectivePointDark(): Color = customPointDarkArgb?.let { Color(it) } ?: boardSkin.pointDark
    fun effectiveP1Color(): Color = customP1CheckerArgb?.let { Color(it) } ?: checkerSkin.p1Base
    fun effectiveP2Color(): Color = customP2CheckerArgb?.let { Color(it) } ?: checkerSkin.p2Base
    fun effectiveDiceColor(): Color = customDiceArgb?.let { Color(it) } ?: diceSkin.bodyColor
}
