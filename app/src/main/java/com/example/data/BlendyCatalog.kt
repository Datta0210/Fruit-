package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.BananaBackdrop
import com.example.ui.theme.BerryBackdrop
import com.example.ui.theme.BlendyBananaDeep
import com.example.ui.theme.BlendyBerryDeep
import com.example.ui.theme.BlendyKiwiDeep
import com.example.ui.theme.BlendyStrawberryDeep
import com.example.ui.theme.KiwiBackdrop
import com.example.ui.theme.StrawberryBackdrop
import java.net.URLEncoder

enum class FlavourId {
    BERRY,
    KIWI,
    BANANA,
    STRAWBERRY
}

data class SpriteBox(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)

data class FloorShadowSpec(
    val cx: Float,
    val cy: Float,
    val w: Float,
    val h: Float
)

data class BottleSpec(
    val x: Float,
    val y: Float,
    val w: Float
)

data class FruitPieceSpec(
    val id: String,
    val itemIndex: Int,
    val x: Float,
    val y: Float,
    val w: Float,
    val baseRotationDeg: Float,
    val mirrorX: Boolean,
    val isCorner: Boolean,
    val bobDurationMs: Int,
    val bobDelayOffsetMs: Int
)

data class FlavourJuicePalette(
    val juicePrimary: Color,
    val juiceBright: Color,
    val creamRibbon: Color,
    val creamHighlight: Color,
    val seedColor: Color? = null
)

data class FlavourSpec(
    val id: FlavourId,
    val name: String,
    val backdropColor: Color,
    val accentColor: Color,
    val juicePalette: FlavourJuicePalette,
    val originalSheetUrl: String,
    val items: List<SpriteBox>,
    val bottle: BottleSpec,
    val fruits: List<FruitPieceSpec>,
    val tastingNote: String,
    val ingredients: String,
    val calories: Int,
    val vitaminCPercent: Int,
    val priceSingle: Int = 5,
    val pricePack: Int = 24
) {
    val proxiedSheetUrl: String
        get() = "https://images.higgs.ai/?default=1&output=webp&w=2048&q=85&url=" +
            URLEncoder.encode(originalSheetUrl, "UTF-8")
}

object BlendyCatalog {
    const val DESIGN_WIDTH = 1440f
    const val DESIGN_HEIGHT = 900f
    const val SHEET_SIZE = 2048f

    // Exact four floor shadows shared by every slide
    val floorShadows: List<FloorShadowSpec> = listOf(
        FloorShadowSpec(cx = 345f, cy = 650f, w = 170f, h = 24f),
        FloorShadowSpec(cx = 720f, cy = 708f, w = 320f, h = 30f),
        FloorShadowSpec(cx = 1318f, cy = 638f, w = 160f, h = 22f),
        FloorShadowSpec(cx = 1045f, cy = 760f, w = 150f, h = 22f)
    )

    val flavours: List<FlavourSpec> = listOf(
        FlavourSpec(
            id = FlavourId.BERRY,
            name = "Berry",
            backdropColor = BerryBackdrop,
            accentColor = BlendyBerryDeep,
            juicePalette = FlavourJuicePalette(
                juicePrimary = Color(0xFF7B2B8C),
                juiceBright = Color(0xFFD94A8C),
                creamRibbon = Color(0xFFF3E6FF),
                creamHighlight = Color(0xFFFFFFFF),
                seedColor = Color(0xFF3E134A)
            ),
            originalSheetUrl = "https://d8j0ntlcm91z4.cloudfront.net/user_38xzZboKViGWJOttwIXH07lWA1P/hf_20261117_053958_8803e421-29b1-4c24-8efd-54cae3f479b4.png",
            items = listOf(
                SpriteBox(233, 60, 598, 917),    // 0: bottle with leaves
                SpriteBox(1209, 272, 569, 573),  // 1: raspberry
                SpriteBox(265, 1230, 579, 572),  // 2: blueberry
                SpriteBox(1192, 1192, 626, 641)  // 3: blackberry
            ),
            bottle = BottleSpec(x = 518f, y = 138f, w = 372f),
            fruits = listOf(
                FruitPieceSpec("berry_tl", 2, 383f, 178f, 104f, 0f, false, false, 3420, 810),
                FruitPieceSpec("berry_ur", 3, 960f, 232f, 118f, 0f, false, false, 4180, 2150),
                FruitPieceSpec("berry_ml", 1, 295f, 478f, 129f, -8f, false, false, 3760, 3290),
                FruitPieceSpec("berry_fr", 1, 1247f, 455f, 123f, 15f, false, false, 4640, 1440),
                FruitPieceSpec("berry_lr", 2, 968f, 590f, 110f, 30f, false, false, 3910, 2720),
                FruitPieceSpec("berry_c_bl", 1, -15f, 590f, 255f, 0f, false, true, 4880, 560),
                FruitPieceSpec("berry_c_tr", 3, 1282f, 40f, 200f, 0f, false, true, 4390, 3680)
            ),
            tastingNote = "Velvety triple-berry tartness with a silky oat-cream finish.",
            ingredients = "Wild blueberries, raspberries, blackberries, and oat milk.",
            calories = 165,
            vitaminCPercent = 85
        ),
        FlavourSpec(
            id = FlavourId.KIWI,
            name = "Kiwi",
            backdropColor = KiwiBackdrop,
            accentColor = BlendyKiwiDeep,
            juicePalette = FlavourJuicePalette(
                juicePrimary = Color(0xFF56A626),
                juiceBright = Color(0xFFA9E34B),
                creamRibbon = Color(0xFFF1FCE4),
                creamHighlight = Color(0xFFFFFFFF),
                seedColor = Color(0xFF233814)
            ),
            originalSheetUrl = "https://d8j0ntlcm91z4.cloudfront.net/user_38xzZboKViGWJOttwIXH07lWA1P/hf_20261117_053958_b5695e60-72da-4b5b-bfb7-a091d528af75.png",
            items = listOf(
                SpriteBox(217, 90, 610, 874),    // 0: bottle with leaves
                SpriteBox(1204, 257, 619, 601),  // 1: kiwi round half
                SpriteBox(250, 1197, 619, 522),  // 2: kiwi wedge
                SpriteBox(1200, 1186, 633, 650)  // 3: kiwi round slice
            ),
            bottle = BottleSpec(x = 504f, y = 135f, w = 403f),
            fruits = listOf(
                FruitPieceSpec("kiwi_tl", 2, 376f, 170f, 144f, -150f, true, false, 3580, 1190),
                FruitPieceSpec("kiwi_ur", 3, 960f, 228f, 152f, 0f, false, false, 4420, 2940),
                FruitPieceSpec("kiwi_ml", 1, 303f, 460f, 168f, 0f, false, false, 3890, 420),
                FruitPieceSpec("kiwi_fr", 2, 1187f, 462f, 148f, -25f, false, false, 4710, 1870),
                FruitPieceSpec("kiwi_lr", 2, 946f, 606f, 150f, 10f, true, false, 3360, 3410),
                FruitPieceSpec("kiwi_c_bl", 1, -10f, 575f, 260f, 0f, false, true, 4920, 2310),
                FruitPieceSpec("kiwi_c_tr", 3, 1285f, 30f, 200f, 0f, false, true, 4150, 960)
            ),
            tastingNote = "Bright emerald tang balanced with cool garden mint and apple.",
            ingredients = "Sun-ripened green kiwi, crisp green apple, lime, and mint.",
            calories = 140,
            vitaminCPercent = 120
        ),
        FlavourSpec(
            id = FlavourId.BANANA,
            name = "Banana",
            backdropColor = BananaBackdrop,
            accentColor = BlendyBananaDeep,
            juicePalette = FlavourJuicePalette(
                juicePrimary = Color(0xFFE0A71B),
                juiceBright = Color(0xFFFFD86B),
                creamRibbon = Color(0xFFFFF8DF),
                creamHighlight = Color(0xFFFFFFFF),
                seedColor = Color(0xFF9C7016)
            ),
            originalSheetUrl = "https://d8j0ntlcm91z4.cloudfront.net/user_38xzZboKViGWJOttwIXH07lWA1P/hf_20261117_053958_6cf14029-4bce-4c9a-b9fc-1c5b185082e3.png",
            items = listOf(
                SpriteBox(194, 76, 579, 873),    // 0: bottle with leaves
                SpriteBox(1205, 228, 596, 597),  // 1: banana coin, angled
                SpriteBox(230, 1181, 624, 648),  // 2: peeled banana chunk
                SpriteBox(1193, 1182, 646, 659)  // 3: banana coin, face-on
            ),
            bottle = BottleSpec(x = 512f, y = 135f, w = 383f),
            fruits = listOf(
                FruitPieceSpec("banana_tl", 1, 387f, 147f, 123f, 0f, false, false, 3690, 2610),
                FruitPieceSpec("banana_ur", 2, 970f, 223f, 136f, -10f, true, false, 4310, 680),
                FruitPieceSpec("banana_ml", 3, 298f, 483f, 132f, 15f, false, false, 3490, 1790),
                FruitPieceSpec("banana_fr", 2, 1245f, 462f, 150f, 20f, false, false, 4830, 3120),
                FruitPieceSpec("banana_lr", 3, 950f, 582f, 130f, -12f, false, false, 4040, 1250),
                FruitPieceSpec("banana_c_bl", 3, 0f, 585f, 235f, 0f, false, true, 4610, 3820),
                FruitPieceSpec("banana_c_tr", 1, 1280f, 30f, 190f, 0f, false, true, 3980, 2040)
            ),
            tastingNote = "Whipped golden banana sweetness folded with Madagascar vanilla.",
            ingredients = "Creamy Cavendish banana, vanilla bean, coconut water, and honey.",
            calories = 180,
            vitaminCPercent = 45
        ),
        FlavourSpec(
            id = FlavourId.STRAWBERRY,
            name = "Strawberry",
            backdropColor = StrawberryBackdrop,
            accentColor = BlendyStrawberryDeep,
            juicePalette = FlavourJuicePalette(
                juicePrimary = Color(0xFFDF3868),
                juiceBright = Color(0xFFFF7DA1),
                creamRibbon = Color(0xFFFFEDF2),
                creamHighlight = Color(0xFFFFFFFF),
                seedColor = Color(0xFFF6D265)
            ),
            originalSheetUrl = "https://d8j0ntlcm91z4.cloudfront.net/user_38xzZboKViGWJOttwIXH07lWA1P/hf_20261117_055135_cbfb5a8d-c52b-4358-a6ee-d941c6c42285.png",
            items = listOf(
                SpriteBox(226, 88, 594, 887),    // 0: bottle with leaves
                SpriteBox(1190, 216, 561, 653),  // 1: whole strawberry
                SpriteBox(257, 1168, 604, 662),  // 2: strawberry half
                SpriteBox(1240, 1169, 632, 686)  // 3: whole strawberry, tilted
            ),
            bottle = BottleSpec(x = 512f, y = 135f, w = 386f),
            fruits = listOf(
                FruitPieceSpec("straw_tl", 1, 372f, 142f, 128f, 0f, false, false, 3520, 1930),
                FruitPieceSpec("straw_ur", 2, 955f, 225f, 117f, 20f, false, false, 4270, 350),
                FruitPieceSpec("straw_ml", 3, 290f, 455f, 140f, -10f, false, false, 3810, 2890),
                FruitPieceSpec("straw_fr", 3, 1250f, 432f, 135f, 15f, false, false, 4560, 1120),
                FruitPieceSpec("straw_lr", 2, 962f, 558f, 146f, -15f, false, false, 3640, 3560),
                FruitPieceSpec("straw_c_bl", 1, -10f, 555f, 245f, 0f, false, true, 4950, 1520),
                FruitPieceSpec("straw_c_tr", 1, 1285f, 35f, 200f, 20f, false, true, 4340, 2470)
            ),
            tastingNote = "Sun-warmed garden strawberries blended into a lush floral cream.",
            ingredients = "Sweet garden strawberries, pink guava, yogurt, and hibiscus.",
            calories = 155,
            vitaminCPercent = 110
        )
    )
}
