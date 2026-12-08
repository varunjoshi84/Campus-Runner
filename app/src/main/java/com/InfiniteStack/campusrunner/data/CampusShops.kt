package com.InfiniteStack.campusrunner.data

import kotlin.math.*

data class CampusShop(
    val id: Int = 0,
    val name: String,
    val category: String,
    val lat: Double,
    val lng: Double,
    val placeId: String? = null,
    val address: String? = null,
    val distanceMeters: Int? = null
)

object CampusLocationConfig {
    // Lovely Professional University (Phagwara, Punjab) centralized campus coordinates
    const val LPU_LAT = 31.2554
    const val LPU_LNG = 75.7049
    const val LPU_CAMPUS_NAME = "LPU Campus, Phagwara"

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Int {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
        return (r * 2 * atan2(sqrt(a), sqrt(1 - a))).roundToInt()
    }

    fun formatDistance(meters: Int?): String {
        if (meters == null) return ""
        return if (meters < 1000) "${meters}m" else String.format("%.1f km", meters / 1000.0)
    }
}

object CampusShops {
    val list = listOf(
        // UniMall Levels
        CampusShop(1, "UniMall Level 1", "UniMall", 31.2548, 75.7038, address = "UniMall Ground Floor, LPU"),
        CampusShop(2, "UniMall Level 2", "UniMall", 31.2549, 75.7039, address = "UniMall 2nd Floor, LPU"),
        CampusShop(3, "UniMall Level 3", "UniMall", 31.2550, 75.7040, address = "UniMall 3rd Floor, LPU"),
        CampusShop(4, "UniMall Level 4", "UniMall", 31.2551, 75.7041, address = "UniMall 4th Floor, LPU"),
        CampusShop(5, "UniMall Level 5", "UniMall", 31.2552, 75.7042, address = "UniMall 5th Floor, LPU"),

        // Canteens
        CampusShop(6, "Block 25 Canteen", "Canteen", 31.2535, 75.7025, address = "Block 25, LPU"),
        CampusShop(7, "Block 26 Canteen", "Canteen", 31.2540, 75.7030, address = "Block 26, LPU"),
        CampusShop(8, "Block 27 Canteen", "Canteen", 31.2543, 75.7034, address = "Block 27, LPU"),
        CampusShop(9, "Block 28 Canteen", "Canteen", 31.2546, 75.7037, address = "Block 28, LPU"),
        CampusShop(10, "Block 33 Canteen", "Canteen", 31.2556, 75.7052, address = "Block 33, LPU"),
        CampusShop(11, "Block 34 Canteen", "Canteen", 31.2560, 75.7056, address = "Block 34, LPU"),
        CampusShop(12, "Block 36 Canteen", "Canteen", 31.2564, 75.7060, address = "Block 36, LPU"),
        CampusShop(13, "Block 37 Canteen", "Canteen", 31.2568, 75.7064, address = "Block 37, LPU"),
        CampusShop(14, "Block 38 Canteen", "Canteen", 31.2572, 75.7068, address = "Block 38, LPU"),

        // Tuck Shops
        CampusShop(15, "Block 25 Tuck Shop", "Tuck Shop", 31.2536, 75.7026, address = "Near Block 25, LPU"),
        CampusShop(16, "Block 26 Tuck Shop", "Tuck Shop", 31.2541, 75.7031, address = "Near Block 26, LPU"),
        CampusShop(17, "Block 27 Tuck Shop", "Tuck Shop", 31.2544, 75.7035, address = "Near Block 27, LPU"),
        CampusShop(18, "Block 28 Tuck Shop", "Tuck Shop", 31.2547, 75.7038, address = "Near Block 28, LPU"),
        CampusShop(19, "Block 33 Tuck Shop", "Tuck Shop", 31.2557, 75.7053, address = "Near Block 33, LPU"),
        CampusShop(20, "Block 34 Tuck Shop", "Tuck Shop", 31.2561, 75.7057, address = "Near Block 34, LPU"),
        CampusShop(21, "Block 36 Tuck Shop", "Tuck Shop", 31.2565, 75.7061, address = "Near Block 36, LPU"),
        CampusShop(22, "Block 38 Tuck Shop", "Tuck Shop", 31.2573, 75.7069, address = "Near Block 38, LPU"),

        // Food Courts, Pharmacy & Stationery
        CampusShop(23, "BH1 Food Court", "Food Court", 31.2582, 75.7082, address = "Boys Hostel 1, LPU"),
        CampusShop(24, "N.K Food Court", "Food Court", 31.2576, 75.7074, address = "Near BH1-BH2 Road, LPU"),
        CampusShop(25, "Kittchen Ette", "Food Court", 31.2566, 75.7048, address = "Campus Central, LPU"),
        CampusShop(26, "Apartment Food Court", "Food Court", 31.2590, 75.7092, address = "Campus Apartments, LPU"),
        CampusShop(27, "C.C Food Court", "Food Court", 31.2553, 75.7045, address = "Campus Center, LPU"),
        CampusShop(28, "34 Block Food Court", "Food Court", 31.2562, 75.7058, address = "Block 34 Plaza, LPU"),
        CampusShop(29, "UniHospital Pharmacy", "Pharmacy", 31.2528, 75.7018, address = "UniHospital, LPU"),
        CampusShop(30, "Campus Stationery Hub", "Stationery", 31.2550, 75.7044, address = "UniMall Block, LPU")
    )
}
