package com.example.data

import androidx.compose.ui.graphics.Color

enum class FlavorId(val key: String) {
    CLASSIC("classic"),
    BLUE("blue"),
    CAMPA("campa"),
    CAMPA_LEMON("campaLemon"),
    CAMPA_COLA_CAN("campaColaCan"),
    CAMPA_ORANGE("campaOrange"),
    COFFEE("coffee"),
    BIRIYANI("biriyani"),
    BENGALI("bengali");

    companion object {
        fun fromKey(key: String?): FlavorId? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
    }
}

enum class FlavorCategory {
    ALL,
    DRINKS,
    BIRYANI
}

enum class NavSectionId(val label: String) {
    HOME("Home"),
    INGREDIENTS("Ingredients"),
    TASTE("Taste"),
    ECO("Eco"),
    REVIEWS("Reviews")
}

enum class CalloutSide {
    LEFT,
    RIGHT
}

data class AnatomyCalloutSpec(
    val id: String,
    val label: String,
    val detail: String,
    val side: CalloutSide,
    val localAnchorX: Float,
    val localAnchorY: Float,
    val localAnchorZ: Float,
    val explodeLiftY: Float
)

data class IngredientSpec(
    val name: String,
    val detail: String,
    val amount: String
)

data class TasteMetric(
    val label: String,
    val score: Int
)

data class FlavorConfig(
    val id: FlavorId,
    val category: FlavorCategory,
    val name: String,
    val shortNote: String,
    val tagline: String,
    val price: Int,
    val volumeLabel: String,
    val berryLabel: String,
    val heroLine1: String,
    val heroLine2: String,
    val heroDescription: String,
    val sideLine1: String,
    val sideLine2: String,
    val packSizes: List<Int>,
    val bgInner: Color,
    val bgMid: Color,
    val bgOuter: Color,
    val canPrimary: Color,
    val canSecondary: Color,
    val canAccent: Color,
    val notes: List<String>,
    val ingredients: List<IngredientSpec>,
    val tasteProfile: List<TasteMetric>,
    val anatomyCallouts: List<AnatomyCalloutSpec>
)

data class EcoMetric(
    val metric: String,
    val title: String,
    val detail: String
)

data class CustomerReview(
    val author: String,
    val role: String,
    val rating: Int,
    val quote: String
)

object FlavorCatalog {
    val FLAVOR_ORDER: List<FlavorId> = listOf(
        FlavorId.CLASSIC,
        FlavorId.BLUE,
        FlavorId.CAMPA,
        FlavorId.CAMPA_LEMON,
        FlavorId.CAMPA_COLA_CAN,
        FlavorId.CAMPA_ORANGE,
        FlavorId.COFFEE,
        FlavorId.BIRIYANI,
        FlavorId.BENGALI
    )

    val ITEMS: Map<FlavorId, FlavorConfig> = mapOf(
        FlavorId.CLASSIC to FlavorConfig(
            id = FlavorId.CLASSIC,
            category = FlavorCategory.DRINKS,
            name = "Diet Classic",
            shortNote = "Zero Sugar",
            tagline = "Crisp Botanical Guaraná & Tart Cherry",
            price = 60,
            volumeLabel = "350ml",
            berryLabel = "Tart Cherry & Guaraná",
            heroLine1 = "Diet",
            heroLine2 = "Classic",
            heroDescription = "Bold botanical guaraná and wild tart cherry crafted for crisp zero-sugar refreshment. Zero calories. Pure bite.",
            sideLine1 = "Refreshingly",
            sideLine2 = "Clean",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFF0D7A64),
            bgMid = Color(0xFF053B2E),
            bgOuter = Color(0xFF03120F),
            canPrimary = Color(0xFF0C7C59),
            canSecondary = Color(0xFF043828),
            canAccent = Color(0xFFDC2626),
            notes = listOf(
                "Zero Sugar · 0 kcal per 350ml can",
                "Cold-extracted Amazonian guaraná seed essence",
                "Bright orchard cherry finish with micro-effervescence"
            ),
            ingredients = listOf(
                IngredientSpec("Triple-Filtered Sparkling Water", "High-pressure carbonation for fine champagne-grade bubbles", "98.4%"),
                IngredientSpec("Guaraná Seed Extract", "Rainforest-sourced botanical extract for clean lift", "120mg"),
                IngredientSpec("Wild Tart Cherry Essence", "Steam-distilled natural fruit aromatics, zero artificial dyes", "0.8%"),
                IngredientSpec("Plant-Derived Erythritol & Stevia", "Zero-glycemic natural sweetness with zero bitter aftertaste", "0g Sugar")
            ),
            tasteProfile = listOf(
                TasteMetric("Crispness", 96),
                TasteMetric("Tart Berry", 84),
                TasteMetric("Carbonation Bite", 92),
                TasteMetric("Clean Finish", 98)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("pull-tab", "Easy-Open Pull Tab", "Pressure-sealed aluminum ring", CalloutSide.RIGHT, 0.18f, 1.15f, 0.14f, 0.65f),
                AnatomyCalloutSpec("cherry-essence", "Tart Cherry & Guaraná", "120mg botanical extract", CalloutSide.LEFT, -0.52f, 0.45f, 0.34f, 0.18f),
                AnatomyCalloutSpec("chime-shell", "13g Aluminum Shell", "Chilled micro-condensation", CalloutSide.RIGHT, 0.56f, -0.08f, 0.2f, 0f),
                AnatomyCalloutSpec("base-chime", "Sparkling Core", "98.4% triple-filtered water", CalloutSide.LEFT, -0.46f, -0.88f, 0.26f, -0.34f)
            )
        ),
        FlavorId.BLUE to FlavorConfig(
            id = FlavorId.BLUE,
            category = FlavorCategory.DRINKS,
            name = "Zero Lime",
            shortNote = "Key Lime & Berry",
            tagline = "Chilled Key Lime & Wild Blueberry",
            price = 60,
            volumeLabel = "350ml",
            berryLabel = "Wild Blueberry & Lime",
            heroLine1 = "Zero",
            heroLine2 = "Lime",
            heroDescription = "Cold-pressed key lime zest swirled with wild Nordic blueberry in ice-chilled mineral sparkle. Sharp, clean, zero sugar.",
            sideLine1 = "Refreshingly",
            sideLine2 = "Clean",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFF134C91),
            bgMid = Color(0xFF08234A),
            bgOuter = Color(0xFF04070E),
            canPrimary = Color(0xFF1D4ED8),
            canSecondary = Color(0xFF0C2461),
            canAccent = Color(0xFF38BDF8),
            notes = listOf(
                "Zero Sugar · 0 kcal per 350ml can",
                "Cold-pressed key lime zest oils with mountain blueberry",
                "Ice-filtered mineral balance for ultra-clean refreshment"
            ),
            ingredients = listOf(
                IngredientSpec("Triple-Filtered Sparkling Water", "Micro-pearled mineral water chilled to 3°C prior to canning", "98.2%"),
                IngredientSpec("Key Lime Peel Oil", "Cold-pressed citrus aromatics for sharp zesty brightness", "0.9%"),
                IngredientSpec("Nordic Blueberry Infusion", "Antioxidant-rich wild berry essence with crisp acidity", "0.9%"),
                IngredientSpec("Botanical Electrolyte Blend", "Trace sea minerals for balanced mouthfeel", "45mg")
            ),
            tasteProfile = listOf(
                TasteMetric("Citrus Zest", 95),
                TasteMetric("Berry Depth", 88),
                TasteMetric("Carbonation Bite", 94),
                TasteMetric("Clean Finish", 97)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("crown-seal", "Brushed Crown Seal", "Champagne-grade fizz lock", CalloutSide.RIGHT, 0.22f, 1.15f, 0.12f, 0.65f),
                AnatomyCalloutSpec("lime-oil", "Key Lime Peel Oil", "0.9% cold-pressed zest", CalloutSide.LEFT, -0.54f, 0.45f, 0.32f, 0.18f),
                AnatomyCalloutSpec("blueberry-infusion", "Nordic Blueberry", "Zero-sugar wild berry", CalloutSide.RIGHT, 0.56f, -0.05f, 0.24f, 0f),
                AnatomyCalloutSpec("mineral-base", "Ice-Mineral Base", "45mg sea electrolytes", CalloutSide.LEFT, -0.46f, -0.88f, 0.26f, -0.34f)
            )
        ),
        FlavorId.CAMPA to FlavorConfig(
            id = FlavorId.CAMPA,
            category = FlavorCategory.DRINKS,
            name = "Campa Cola",
            shortNote = "Caramel Fizz",
            tagline = "Celebrating 50 Years · Classic Indian Caramel Cola",
            price = 20,
            volumeLabel = "200ml Bottle",
            berryLabel = "Chilled Caramel Fizz & Ice",
            heroLine1 = "Campa",
            heroLine2 = "Cola",
            heroDescription = "Celebrating fifty years of iconic Indian caramelized cola spice in a chilled 200ml contour bottle. Bold fizz. Classic heritage.",
            sideLine1 = "Boldly",
            sideLine2 = "Fizzy",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFF7E2CE0),
            bgMid = Color(0xFF2A094F),
            bgOuter = Color(0xFF07010F),
            canPrimary = Color(0xFF6B21A8),
            canSecondary = Color(0xFF3B0764),
            canAccent = Color(0xFFEF4444),
            notes = listOf(
                "MRP ₹20 · Chilled 200ml PET Bottle",
                "Celebrating 50 years of classic Indian cola heritage",
                "High-effervescence caramel sparkle crafted for ice-cold pours"
            ),
            ingredients = listOf(
                IngredientSpec("Carbonated Sparkling Water", "High-pressure micro-carbonation for a crisp throat bite", "88.6%"),
                IngredientSpec("Caramelized Sugar & Syrup", "Deep roasted amber caramel sweetness with classic cola body", "10.9%"),
                IngredientSpec("Cola Nut & Citrus Spice", "Proprietary blend of kola nut extract, cinnamon, and lime zest", "0.4%"),
                IngredientSpec("Sparkling Phosphoric Tang", "Crisp acidity that cuts richness and lifts aromatics", "0.1%")
            ),
            tasteProfile = listOf(
                TasteMetric("Carbonation Bite", 97),
                TasteMetric("Caramel Body", 93),
                TasteMetric("Spice Kick", 89),
                TasteMetric("Chilled Refresh", 95)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("tamper-cap", "Heritage Twist Cap", "Locks crisp micro-fizz", CalloutSide.RIGHT, 0.16f, 1.32f, 0.1f, 0.72f),
                AnatomyCalloutSpec("cola-label", "50-Year Emblem", "Classic Indian cola wrap", CalloutSide.LEFT, -0.44f, 0.42f, 0.32f, 0.22f),
                AnatomyCalloutSpec("caramel-core", "Roasted Caramel Fizz", "Live-slosh cola extract", CalloutSide.RIGHT, 0.44f, -0.18f, 0.32f, -0.18f),
                AnatomyCalloutSpec("contour-base", "Contour 200ml Grip", "Ice-chilled PET silhouette", CalloutSide.LEFT, -0.42f, -0.96f, 0.28f, -0.14f)
            )
        ),
        FlavorId.CAMPA_LEMON to FlavorConfig(
            id = FlavorId.CAMPA_LEMON,
            category = FlavorCategory.DRINKS,
            name = "Campa Lemon",
            shortNote = "Zesty Citrus Can",
            tagline = "Celebrating 50 Years · Crisp Lemon Flavoured Can",
            price = 40,
            volumeLabel = "250ml Can",
            berryLabel = "Chilled Lemon Zest & Ice",
            heroLine1 = "Campa",
            heroLine2 = "Lemon",
            heroDescription = "Zesty lemon sparkle in a sleek chilled 250ml aluminum can. Bright citrus tang, crisp carbonation, and fifty years of heritage refreshment.",
            sideLine1 = "Zesty",
            sideLine2 = "Crisp",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFFB8C414),
            bgMid = Color(0xFF3F4B04),
            bgOuter = Color(0xFF0B0F01),
            canPrimary = Color(0xFFD8DE22),
            canSecondary = Color(0xFF128A3D),
            canAccent = Color(0xFF147A37),
            notes = listOf(
                "MRP ₹40 · Chilled 250ml Sleek Aluminum Can",
                "Celebrating 50 years of Campa lemon fizz",
                "Sharp lemon zest acidity balanced for ice-cold pours"
            ),
            ingredients = listOf(
                IngredientSpec("Carbonated Sparkling Water", "High-pressure micro-carbonation for a lively citrus sparkle", "89.2%"),
                IngredientSpec("Sugar & Natural Sweetness", "Clean crisp sweetness crafted to amplify lemon zest", "10.1%"),
                IngredientSpec("Lemon Flavoured Essence", "Bright pressed lemon aromatics and tangy citrus notes", "0.5%"),
                IngredientSpec("Sparkling Citric Tang", "Refreshing acidic finish that pairs with rich biryani", "0.2%")
            ),
            tasteProfile = listOf(
                TasteMetric("Citrus Zest", 97),
                TasteMetric("Carbonation Bite", 95),
                TasteMetric("Crisp Finish", 96),
                TasteMetric("Chilled Refresh", 98)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("lemon-lid", "Sleek Pull-Tab Lid", "202 brushed aluminum top", CalloutSide.RIGHT, 0.16f, 1.24f, 0.12f, 0.68f),
                AnatomyCalloutSpec("lemon-slash", "50-Year Green Slash", "Celebrating 50 years emblem", CalloutSide.LEFT, -0.46f, 0.56f, 0.3f, 0.2f),
                AnatomyCalloutSpec("lemon-shell", "Chilled Sleek Can", "250ml satin metallic wrap", CalloutSide.RIGHT, 0.5f, -0.02f, 0.22f, 0f),
                AnatomyCalloutSpec("lemon-base", "Lemon Fizz Core", "Sharp ice-cold citrus", CalloutSide.LEFT, -0.42f, -0.94f, 0.24f, -0.34f)
            )
        ),
        FlavorId.CAMPA_COLA_CAN to FlavorConfig(
            id = FlavorId.CAMPA_COLA_CAN,
            category = FlavorCategory.DRINKS,
            name = "Campa Cola Can",
            shortNote = "Classic Cola Can",
            tagline = "Celebrating 50 Years · Bold Caramel Cola Can",
            price = 40,
            volumeLabel = "250ml Can",
            berryLabel = "Caramel Cola & Ice",
            heroLine1 = "Campa",
            heroLine2 = "Cola Can",
            heroDescription = "The iconic purple-and-crimson Campa Cola poured into a sleek chilled 250ml aluminum can. Deep caramel spice and crisp lasting fizz.",
            sideLine1 = "Boldly",
            sideLine2 = "Classic",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFF9632DC),
            bgMid = Color(0xFF340B68),
            bgOuter = Color(0xFF0A0217),
            canPrimary = Color(0xFF4B218E),
            canSecondary = Color(0xFF280C54),
            canAccent = Color(0xFFDF2B3F),
            notes = listOf(
                "MRP ₹40 · Chilled 250ml Sleek Aluminum Can",
                "Celebrating 50 years of classic Indian cola heritage",
                "Crisp aluminum chill that locks in bold carbonation"
            ),
            ingredients = listOf(
                IngredientSpec("Carbonated Sparkling Water", "High-pressure carbonation for bold throat sparkle", "88.6%"),
                IngredientSpec("Caramelized Sugar & Syrup", "Rich roasted amber caramel body and classic cola taste", "10.9%"),
                IngredientSpec("Cola Nut & Spice Extract", "Traditional blend of kola nut, cinnamon, and citrus peel", "0.4%"),
                IngredientSpec("Crisp Cola Tang", "Balanced acidity that lifts spice and cuts richness", "0.1%")
            ),
            tasteProfile = listOf(
                TasteMetric("Carbonation Bite", 97),
                TasteMetric("Caramel Body", 94),
                TasteMetric("Spice Kick", 90),
                TasteMetric("Chilled Refresh", 96)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("colacan-lid", "Sleek Pull-Tab Lid", "Locks crisp micro-fizz", CalloutSide.RIGHT, 0.16f, 1.24f, 0.12f, 0.68f),
                AnatomyCalloutSpec("colacan-slash", "50-Year Crimson Slash", "Royal purple heritage wrap", CalloutSide.LEFT, -0.46f, 0.56f, 0.3f, 0.2f),
                AnatomyCalloutSpec("colacan-shell", "250ml Sleek Shell", "Fast-chill metallic sleeve", CalloutSide.RIGHT, 0.5f, -0.02f, 0.22f, 0f),
                AnatomyCalloutSpec("colacan-base", "Caramel Fizz Core", "Classic Indian cola blend", CalloutSide.LEFT, -0.42f, -0.94f, 0.24f, -0.34f)
            )
        ),
        FlavorId.CAMPA_ORANGE to FlavorConfig(
            id = FlavorId.CAMPA_ORANGE,
            category = FlavorCategory.DRINKS,
            name = "Campa Orange",
            shortNote = "Orange Fizz Can",
            tagline = "Celebrating 50 Years · Juicy Orange Flavoured Can",
            price = 40,
            volumeLabel = "250ml Can",
            berryLabel = "Sweet Orange Zest & Ice",
            heroLine1 = "Campa",
            heroLine2 = "Orange",
            heroDescription = "Sun-bright orange fizz sealed in a sleek 250ml metallic can. Juicy citrus sweetness balanced with crisp sparkling lift.",
            sideLine1 = "Juicy",
            sideLine2 = "Bright",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFFE06E0D),
            bgMid = Color(0xFF592003),
            bgOuter = Color(0xFF0F0400),
            canPrimary = Color(0xFFEB8D1F),
            canSecondary = Color(0xFF9E2618),
            canAccent = Color(0xFFF59E0B),
            notes = listOf(
                "MRP ₹40 · Chilled 250ml Sleek Aluminum Can",
                "Celebrating 50 years of vibrant Campa orange soda",
                "Bright orange aroma crafted for ice-cold refreshment"
            ),
            ingredients = listOf(
                IngredientSpec("Carbonated Sparkling Water", "Fine sparkling bubbles for juicy citrus lift", "88.8%"),
                IngredientSpec("Sugar & Syrup Blend", "Balanced sweet body complementing ripe orange peel notes", "10.6%"),
                IngredientSpec("Orange Flavoured Essence", "Vibrant sweet orange citrus aroma and bright finish", "0.4%"),
                IngredientSpec("Sparkling Citric Balance", "Clean tang for refreshing hot-day pours", "0.2%")
            ),
            tasteProfile = listOf(
                TasteMetric("Orange Juice Note", 96),
                TasteMetric("Sweetness Balance", 92),
                TasteMetric("Carbonation Bite", 94),
                TasteMetric("Chilled Refresh", 97)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("orange-lid", "Sleek Pull-Tab Lid", "202 brushed aluminum top", CalloutSide.RIGHT, 0.16f, 1.24f, 0.12f, 0.68f),
                AnatomyCalloutSpec("orange-slash", "50-Year Crimson Slash", "Warm amber metallic wrap", CalloutSide.LEFT, -0.46f, 0.56f, 0.3f, 0.2f),
                AnatomyCalloutSpec("orange-shell", "250ml Sleek Shell", "Chilled micro-condensation", CalloutSide.RIGHT, 0.5f, -0.02f, 0.22f, 0f),
                AnatomyCalloutSpec("orange-base", "Orange Fizz Core", "Crisp citrus sparkle", CalloutSide.LEFT, -0.42f, -0.94f, 0.24f, -0.34f)
            )
        ),
        FlavorId.COFFEE to FlavorConfig(
            id = FlavorId.COFFEE,
            category = FlavorCategory.DRINKS,
            name = "Sparkling Coffee",
            shortNote = "Dark Roast · 75mg",
            tagline = "Paper Boat Zero · Sparkling Dark Roast Coffee",
            price = 60,
            volumeLabel = "300ml Can",
            berryLabel = "Dark Roast Beans & Fizz",
            heroLine1 = "Sparkling",
            heroLine2 = "Coffee",
            heroDescription = "Paper Boat Zero bold dark-roast sparkling coffee brewed for crisp mid-day lift with 75mg caffeine. No sugar. No calories.",
            sideLine1 = "Boldly",
            sideLine2 = "Roasted",
            packSizes = listOf(1, 6, 12, 24),
            bgInner = Color(0xFF5A3420),
            bgMid = Color(0xFF27150C),
            bgOuter = Color(0xFF0C0604),
            canPrimary = Color(0xFF2F1E15),
            canSecondary = Color(0xFF180F0A),
            canAccent = Color(0xFFF4C830),
            notes = listOf(
                "300ml Sleek Can · Zero Sugar & Zero Calories",
                "75mg natural caffeine per serve for crisp mid-day energy",
                "No aspartame · sweetened lightly with erythritol & sucralose"
            ),
            ingredients = listOf(
                IngredientSpec("Carbonated Sparkling Water", "Fine effervescent sparkle crafted to lift dark roast aromatics", "96.8%"),
                IngredientSpec("Dark Roast Coffee Extract", "Deeply roasted coffee bean decoction with smooth cocoa bitterness", "75mg Caf."),
                IngredientSpec("Erythritol & Sucralose Blend", "Non-caloric sweetener system with zero aspartame and zero sugar", "0g Sugar"),
                IngredientSpec("Natural Coffee Aromatics", "Toasted nut and caramel crema finish, served chilled", "0 kcal")
            ),
            tasteProfile = listOf(
                TasteMetric("Roast Depth", 97),
                TasteMetric("Fizz Lift", 90),
                TasteMetric("Caffeine Kick", 94),
                TasteMetric("Clean Finish", 96)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("coffee-lid", "Sleek Pull-Tab Lid", "202 brushed aluminum top", CalloutSide.RIGHT, 0.16f, 1.24f, 0.12f, 0.68f),
                AnatomyCalloutSpec("coffee-beans", "Dark Roast Beans", "75mg caffeine per serve", CalloutSide.LEFT, -0.46f, 0.72f, 0.3f, 0.24f),
                AnatomyCalloutSpec("matte-sleeve", "Matte Espresso Sleeve", "Paper Boat Zero 300ml", CalloutSide.RIGHT, 0.5f, 0.02f, 0.22f, 0f),
                AnatomyCalloutSpec("coffee-base", "Zero-Cal Sparkling Base", "No sugar · No aspartame", CalloutSide.LEFT, -0.4f, -0.96f, 0.24f, -0.34f)
            )
        ),
        FlavorId.BIRIYANI to FlavorConfig(
            id = FlavorId.BIRIYANI,
            category = FlavorCategory.BIRYANI,
            name = "Chicken Biriyani",
            shortNote = "Tandoori Dum",
            tagline = "Tandoori Chicken Piece Dum & Toasted Whole Spices",
            price = 150,
            volumeLabel = "480g Handi",
            berryLabel = "Chicken Tangdi, Saffron & Mint",
            heroLine1 = "Chicken",
            heroLine2 = "Biriyani",
            heroDescription = "Aged Himalayan basmati slow-steamed in a sealed copper handi with tandoori-glazed chicken leg and saffron. Smoky, spiced, aromatic.",
            sideLine1 = "Aromatically",
            sideLine2 = "Spiced",
            packSizes = listOf(1, 2, 4, 6),
            bgInner = Color(0xFF9E4410),
            bgMid = Color(0xFF421705),
            bgOuter = Color(0xFF0A0500),
            canPrimary = Color(0xFFB45309),
            canSecondary = Color(0xFF5C2108),
            canAccent = Color(0xFFFBBF24),
            notes = listOf(
                "480g Copper Handi · Slow Chicken Dum Sealed",
                "Crowned with ghee-basted spiced chicken drumstick",
                "100% aged Himalayan basmati & Grade-A saffron masala"
            ),
            ingredients = listOf(
                IngredientSpec("Tandoori Spiced Chicken Tangdi", "Whole yogurt-marinated chicken leg slow-roasted in ghee & Kashmiri chili", "165g"),
                IngredientSpec("Aged Himalayan Basmati", "Two-year cured extra-long grain rice steamed to fluffy separation", "52%"),
                IngredientSpec("Kashmiri Saffron & Whole Masala", "Steeped saffron threads with toasted star anise, cardamom & cloves", "24g"),
                IngredientSpec("Crispy Shallots & Fresh Mint", "Golden caramelized birista onions layered with cool garden herbs", "42g")
            ),
            tasteProfile = listOf(
                TasteMetric("Spice Aroma", 98),
                TasteMetric("Smoky Roast", 95),
                TasteMetric("Saffron Depth", 93),
                TasteMetric("Grain Fluff", 96)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("copper-lid", "Hammered Copper Lid", "Aroma-sealed slow dum", CalloutSide.RIGHT, 0.35f, 1.05f, 0.08f, 0.58f),
                AnatomyCalloutSpec("tandoori-leg", "Tandoori Chicken Leg", "165g ghee-roasted tangdi", CalloutSide.LEFT, -0.26f, 0.56f, 0.28f, 0.45f),
                AnatomyCalloutSpec("saffron-rice", "Himalayan Basmati", "Kashmiri saffron threads", CalloutSide.RIGHT, 0.58f, 0.28f, 0.3f, 0.28f),
                AnatomyCalloutSpec("brass-handi", "Cast Brass Handi", "Star anise & cardamom base", CalloutSide.LEFT, -0.58f, -0.25f, 0.35f, -0.26f)
            )
        ),
        FlavorId.BENGALI to FlavorConfig(
            id = FlavorId.BENGALI,
            category = FlavorCategory.BIRYANI,
            name = "Bengali Biryani",
            shortNote = "Aloo, Egg & Chicken",
            tagline = "Kolkata Dum · Golden Aloo, Egg & Braised Chicken",
            price = 180,
            volumeLabel = "520g Plate",
            berryLabel = "Golden Aloo, Boiled Egg & Chicken",
            heroLine1 = "Bengali",
            heroLine2 = "Biryani",
            heroDescription = "Fragrant Kolkata dum basmati perfumed with kewra and meetha atar, plated with braised chicken, golden aloo, and egg. Royal, mellow, timeless.",
            sideLine1 = "Kolkata",
            sideLine2 = "Classic",
            packSizes = listOf(1, 2, 4, 6),
            bgInner = Color(0xFFA66F18),
            bgMid = Color(0xFF4A2D08),
            bgOuter = Color(0xFF100902),
            canPrimary = Color(0xFFCA8A04),
            canSecondary = Color(0xFF713F12),
            canAccent = Color(0xFFFEF08A),
            notes = listOf(
                "520g Porcelain Platter · Authentic Kolkata Dum Style",
                "Includes signature saffron-braised potato & whole boiled egg",
                "Ghee-tenderized chicken leg piece & meetha atar basmati aroma"
            ),
            ingredients = listOf(
                IngredientSpec("Kolkata Braised Chicken Chaap", "Yogurt & kewra-braised chicken drumstick cooked until tender over dum steam", "175g"),
                IngredientSpec("Signature Saffron Golden Aloo", "Whole chandramukhi potato slow-steamed in turmeric, ghee, and saffron stock", "125g"),
                IngredientSpec("Farm-Fresh Boiled Egg", "Whole tender-yolk boiled egg nestled beside aromatic basmati pearls", "55g"),
                IngredientSpec("Meetha Atar & Kewra Basmati", "Fluffy two-tone ivory & saffron-gold basmati delicately perfumed", "165g")
            ),
            tasteProfile = listOf(
                TasteMetric("Kewra Aroma", 99),
                TasteMetric("Ghee Richness", 95),
                TasteMetric("Tender Chicken", 96),
                TasteMetric("Golden Aloo", 98)
            ),
            anatomyCallouts = listOf(
                AnatomyCalloutSpec("boiled-egg", "Farm-Fresh Boiled Egg", "55g tender-yolk garnish", CalloutSide.RIGHT, 0.34f, 0.34f, 0.24f, 0.65f),
                AnatomyCalloutSpec("chicken-chaap", "Braised Chicken Chaap", "175g kewra & yogurt leg", CalloutSide.LEFT, -0.36f, 0.32f, 0.24f, 0.56f),
                AnatomyCalloutSpec("golden-aloo", "Saffron Golden Aloo", "125g chandramukhi potato", CalloutSide.RIGHT, 0.22f, 0.22f, -0.12f, 0.48f),
                AnatomyCalloutSpec("kewra-rice", "Meetha Atar Basmati", "Two-tone Kolkata dum", CalloutSide.LEFT, -0.58f, 0.08f, 0.36f, 0.24f)
            )
        )
    )

    val ECO_METRICS: List<EcoMetric> = listOf(
        EcoMetric("100%", "Infinitely Recyclable Aluminum", "BPA-free liner and featherweight 13g aerospace-grade aluminum shell."),
        EcoMetric("42%", "Lower Carbon Canning", "Powered by 100% hydroelectric and solar microgrid bottling lines."),
        EcoMetric("0g", "Refined Sugar & Plastics", "Zero plastic six-pack rings—shipped exclusively in FSC-certified pulp sleeves.")
    )

    val CUSTOMER_REVIEWS: List<CustomerReview> = listOf(
        CustomerReview("Camila Mendes", "Beverage Sommelier · São Paulo", 5, "Finally a zero-sugar soda with real botanical spine. The carbonation feels razor-sharp and never syrupy."),
        CustomerReview("Marcus Vance", "Industrial Designer · Portland", 5, "Zero Lime hits like chilled sparkling mineral water dressed up with wild blueberry and crisp citrus oil."),
        CustomerReview("Elena Rostova", "Endurance Cyclist · Zurich", 5, "Diet Classic gives a clean lift after long climbs, and pairing it with the smoky Biriyani handi is unreal.")
    )

    fun filterByCategory(category: FlavorCategory): List<FlavorId> = when (category) {
        FlavorCategory.ALL -> FLAVOR_ORDER
        else -> FLAVOR_ORDER.filter { ITEMS[it]?.category == category }
    }

    fun nextFlavorId(order: List<FlavorId>, current: FlavorId, direction: Int): FlavorId {
        if (order.isEmpty()) return current
        val idx = order.indexOf(current)
        if (idx == -1) return order.first()
        val nextIdx = (idx + direction + order.size) % order.size
        return order[nextIdx]
    }
}
