package com.example.data.model

object BangladeshCatalog {

    val liveryPalette = listOf(
        "#00E5FF" to "R8 Cyan",
        "#2979FF" to "Dhaka Blue",
        "#00E676" to "Bengal Green",
        "#FFB300" to "Padma Gold",
        "#FF3D57" to "Crimson Express",
        "#E0E7FF" to "Arctic Coach"
    )

    val buses: List<BusSpec> = listOf(
        BusSpec(
            id = "r8_express_ac",
            nameEn = "R8 Express AC",
            nameBn = "R8 এক্সপ্রেস এসি",
            operatorTag = "PILOT EDITION",
            priceBdt = 0L,
            horsepower = 360,
            topSpeedKmh = 112,
            seats = 40,
            comfortRating = 4,
            defaultAccentHex = "#00E5FF"
        ),
        BusSpec(
            id = "padma_royal",
            nameEn = "Padma Royal Coach",
            nameBn = "পদ্মা রয়্যাল কোচ",
            operatorTag = "INTERCITY",
            priceBdt = 65000L,
            horsepower = 410,
            topSpeedKmh = 118,
            seats = 36,
            comfortRating = 5,
            defaultAccentHex = "#FFB300"
        ),
        BusSpec(
            id = "bengal_sleeper",
            nameEn = "Green Bengal Sleeper",
            nameBn = "গ্রিন বেঙ্গল স্লিপার",
            operatorTag = "LUXURY NIGHT",
            priceBdt = 120000L,
            horsepower = 440,
            topSpeedKmh = 120,
            seats = 32,
            comfortRating = 5,
            defaultAccentHex = "#00E676"
        ),
        BusSpec(
            id = "dhaka_volvo_b11r",
            nameEn = "R8 Multi-Axle B11R",
            nameBn = "R8 মাল্টি-অ্যাক্সেল B11R",
            operatorTag = "FLAGSHIP",
            priceBdt = 185000L,
            horsepower = 480,
            topSpeedKmh = 125,
            seats = 45,
            comfortRating = 5,
            defaultAccentHex = "#2979FF"
        )
    )

    val pilotRoutes: List<BangladeshRoute> = listOf(
        BangladeshRoute(
            id = "dhaka_flyover",
            nameEn = "Dhaka Elevated Pilot",
            nameBn = "ঢাকা এলিভেটেড পাইলট",
            division = "Dhaka",
            highwayCode = "N1 / DEE",
            distanceKm = 2.4,
            difficulty = "Easy",
            startStop = "Jatrabari",
            endStop = "Airport Terminal",
            isPilotReady = true,
            waypoints = listOf(
                GeoPoint(23.7104, 90.4352),
                GeoPoint(23.7330, 90.4125),
                GeoPoint(23.7592, 90.3910),
                GeoPoint(23.7925, 90.4018),
                GeoPoint(23.8434, 90.4070)
            ),
            curvatureProfile = listOf(0f, 0.25f, -0.35f, 0.2f, 0f, -0.15f),
            bridgeRanges = listOf(350f to 850f, 1500f to 1950f)
        ),
        BangladeshRoute(
            id = "padma_mawa",
            nameEn = "Padma Bridge Expressway",
            nameBn = "পদ্মা সেতু এক্সপ্রেসওয়ে",
            division = "Dhaka–Mawa",
            highwayCode = "N8",
            distanceKm = 3.2,
            difficulty = "Medium",
            startStop = "Mawa Toll Plaza",
            endStop = "Jajira Bank",
            isPilotReady = true,
            waypoints = listOf(
                GeoPoint(23.4706, 90.2642),
                GeoPoint(23.4460, 90.2620),
                GeoPoint(23.4215, 90.2602),
                GeoPoint(23.3948, 90.2580)
            ),
            curvatureProfile = listOf(0f, 0.1f, -0.05f, 0.05f, -0.18f, 0f),
            bridgeRanges = listOf(450f to 2200f)
        ),
        BangladeshRoute(
            id = "chattogram_n1",
            nameEn = "Dhaka–Chattogram N1",
            nameBn = "ঢাকা–চট্টগ্রাম N1",
            division = "Chattogram",
            highwayCode = "N1",
            distanceKm = 3.8,
            difficulty = "Medium",
            startStop = "Comilla Cantt",
            endStop = "Feni Bypass",
            isPilotReady = true,
            waypoints = listOf(
                GeoPoint(23.4607, 91.1809),
                GeoPoint(23.3204, 91.2800),
                GeoPoint(23.1450, 91.3512),
                GeoPoint(23.0159, 91.3976)
            ),
            curvatureProfile = listOf(0f, -0.4f, 0.35f, -0.25f, 0.4f, -0.1f),
            bridgeRanges = listOf(900f to 1320f, 2400f to 2750f)
        ),
        BangladeshRoute(
            id = "sylhet_tea",
            nameEn = "Sylhet Tea Highway",
            nameBn = "সিলেট চা হাইওয়ে",
            division = "Sylhet",
            highwayCode = "N2",
            distanceKm = 2.9,
            difficulty = "Scenic",
            startStop = "Srimangal",
            endStop = "Sylhet Kadamtali",
            isPilotReady = true,
            waypoints = listOf(
                GeoPoint(24.3065, 91.7296),
                GeoPoint(24.5120, 91.7850),
                GeoPoint(24.7100, 91.8320),
                GeoPoint(24.8949, 91.8687)
            ),
            curvatureProfile = listOf(0f, 0.55f, -0.5f, 0.35f, -0.45f, 0.15f),
            bridgeRanges = listOf(1200f to 1480f)
        ),
        BangladeshRoute(
            id = "coxs_marine",
            nameEn = "Cox's Bazar Marine Drive",
            nameBn = "কক্সবাজার মেরিন ড্রাইভ",
            division = "Chattogram",
            highwayCode = "MD-80",
            distanceKm = 3.5,
            difficulty = "Coastal",
            startStop = "Kolatoli Point",
            endStop = "Inani Beach",
            isPilotReady = true,
            waypoints = listOf(
                GeoPoint(21.4112, 91.9845),
                GeoPoint(21.3450, 92.0080),
                GeoPoint(21.2680, 92.0290),
                GeoPoint(21.2241, 92.0462)
            ),
            curvatureProfile = listOf(0f, 0.3f, 0.25f, -0.35f, 0.2f, -0.25f),
            bridgeRanges = listOf(600f to 820f)
        )
    )

    val missions: List<PassengerMission> = listOf(
        PassengerMission(
            id = "m_dhaka_airport",
            routeId = "dhaka_flyover",
            titleEn = "Airport Morning Express",
            titleBn = "এয়ারপোর্ট সকালের এক্সপ্রেস",
            passengers = 34,
            fareBdt = 18500L,
            xpReward = 220L,
            distanceKm = 2.4,
            timeLimitSec = 180
        ),
        PassengerMission(
            id = "m_padma_commute",
            routeId = "padma_mawa",
            titleEn = "Padma Bridge Crossing",
            titleBn = "পদ্মা সেতু পারাপার",
            passengers = 38,
            fareBdt = 26000L,
            xpReward = 320L,
            distanceKm = 3.2,
            timeLimitSec = 220
        ),
        PassengerMission(
            id = "m_ctg_highway",
            routeId = "chattogram_n1",
            titleEn = "Comilla–Feni Nonstop",
            titleBn = "কুমিল্লা–ফেনী ননস্টপ",
            passengers = 40,
            fareBdt = 32000L,
            xpReward = 410L,
            distanceKm = 3.8,
            timeLimitSec = 260
        ),
        PassengerMission(
            id = "m_sylhet_tour",
            routeId = "sylhet_tea",
            titleEn = "Tea Garden Tourist Line",
            titleBn = "চা বাগান ট্যুরিস্ট লাইন",
            passengers = 29,
            fareBdt = 24000L,
            xpReward = 290L,
            distanceKm = 2.9,
            timeLimitSec = 210
        ),
        PassengerMission(
            id = "m_coxs_sunset",
            routeId = "coxs_marine",
            titleEn = "Inani Beach Sunset Shuttle",
            titleBn = "ইনানী বিচ সন্ধ্যার শাটল",
            passengers = 36,
            fareBdt = 29500L,
            xpReward = 360L,
            distanceKm = 3.5,
            timeLimitSec = 240
        )
    )

    // Scalable district index across all 8 divisions (pilot regions unlocked, full 64-district expansion ready)
    val districtRegistry: List<DistrictInfo> = listOf(
        // Dhaka Division (13)
        DistrictInfo("Dhaka", "Dhaka", true),
        DistrictInfo("Gazipur", "Dhaka", true),
        DistrictInfo("Narayanganj", "Dhaka", true),
        DistrictInfo("Munshiganj (Mawa)", "Dhaka", true),
        DistrictInfo("Tangail", "Dhaka", false),
        DistrictInfo("Faridpur", "Dhaka", false),
        DistrictInfo("Gopalganj", "Dhaka", false),
        DistrictInfo("Kishoreganj", "Dhaka", false),
        DistrictInfo("Madaripur", "Dhaka", false),
        DistrictInfo("Manikganj", "Dhaka", false),
        DistrictInfo("Narsingdi", "Dhaka", false),
        DistrictInfo("Rajbari", "Dhaka", false),
        DistrictInfo("Shariatpur", "Dhaka", true),
        // Chattogram Division (11)
        DistrictInfo("Chattogram", "Chattogram", true),
        DistrictInfo("Cumilla", "Chattogram", true),
        DistrictInfo("Feni", "Chattogram", true),
        DistrictInfo("Cox's Bazar", "Chattogram", true),
        DistrictInfo("Brahmanbaria", "Chattogram", false),
        DistrictInfo("Chandpur", "Chattogram", false),
        DistrictInfo("Lakshmipur", "Chattogram", false),
        DistrictInfo("Noakhali", "Chattogram", false),
        DistrictInfo("Bandarban", "Chattogram", false),
        DistrictInfo("Khagrachhari", "Chattogram", false),
        DistrictInfo("Rangamati", "Chattogram", false),
        // Sylhet Division (4)
        DistrictInfo("Sylhet", "Sylhet", true),
        DistrictInfo("Moulvibazar", "Sylhet", true),
        DistrictInfo("Habiganj", "Sylhet", false),
        DistrictInfo("Sunamganj", "Sylhet", false),
        // Rajshahi (8)
        DistrictInfo("Rajshahi", "Rajshahi", false),
        DistrictInfo("Bogura", "Rajshahi", false),
        DistrictInfo("Pabna", "Rajshahi", false),
        DistrictInfo("Sirajganj", "Rajshahi", false),
        DistrictInfo("Naogaon", "Rajshahi", false),
        DistrictInfo("Natore", "Rajshahi", false),
        DistrictInfo("Chapainawabganj", "Rajshahi", false),
        DistrictInfo("Joypurhat", "Rajshahi", false),
        // Khulna (10)
        DistrictInfo("Khulna", "Khulna", false),
        DistrictInfo("Jashore", "Khulna", false),
        DistrictInfo("Kushtia", "Khulna", false),
        DistrictInfo("Bagerhat", "Khulna", false),
        DistrictInfo("Satkhira", "Khulna", false),
        DistrictInfo("Chuadanga", "Khulna", false),
        DistrictInfo("Jhenaidah", "Khulna", false),
        DistrictInfo("Magura", "Khulna", false),
        DistrictInfo("Meherpur", "Khulna", false),
        DistrictInfo("Narail", "Khulna", false),
        // Barishal (6)
        DistrictInfo("Barishal", "Barishal", false),
        DistrictInfo("Patuakhali", "Barishal", false),
        DistrictInfo("Bhola", "Barishal", false),
        DistrictInfo("Barguna", "Barishal", false),
        DistrictInfo("Jhalokati", "Barishal", false),
        DistrictInfo("Pirojpur", "Barishal", false),
        // Rangpur (8)
        DistrictInfo("Rangpur", "Rangpur", false),
        DistrictInfo("Dinajpur", "Rangpur", false),
        DistrictInfo("Gaibandha", "Rangpur", false),
        DistrictInfo("Kurigram", "Rangpur", false),
        DistrictInfo("Lalmonirhat", "Rangpur", false),
        DistrictInfo("Nilphamari", "Rangpur", false),
        DistrictInfo("Panchagarh", "Rangpur", false),
        DistrictInfo("Thakurgaon", "Rangpur", false),
        // Mymensingh (4)
        DistrictInfo("Mymensingh", "Mymensingh", false),
        DistrictInfo("Jamalpur", "Mymensingh", false),
        DistrictInfo("Netrokona", "Mymensingh", false),
        DistrictInfo("Sherpur", "Mymensingh", false)
    )

    fun getBus(busId: String): BusSpec =
        buses.firstOrNull { it.id == busId } ?: buses.first()

    fun getRoute(routeId: String): BangladeshRoute =
        pilotRoutes.firstOrNull { it.id == routeId } ?: pilotRoutes.first()
}
