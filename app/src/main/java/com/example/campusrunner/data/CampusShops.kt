package com.example.campusrunner.data

data class CampusShop(
    val name: String,
    val category: String,
    val lat: Double,
    val lng: Double
)

object CampusShops {
    val list = listOf(
        // Canteens
        CampusShop("Block 25 Canteen", "Canteen", 37.4219, -122.0840),
        CampusShop("Block 26 Canteen", "Canteen", 37.4225, -122.0848),
        CampusShop("Block 27 Canteen", "Canteen", 37.4230, -122.0855),
        CampusShop("Block 28 Canteen", "Canteen", 37.4235, -122.0862),
        CampusShop("Block 33 Canteen", "Canteen", 37.4240, -122.0870),
        CampusShop("Block 34 Canteen", "Canteen", 37.4245, -122.0878),
        CampusShop("Block 36 Canteen", "Canteen", 37.4250, -122.0885),
        CampusShop("Block 37 Canteen", "Canteen", 37.4255, -122.0892),
        CampusShop("Block 38 Canteen", "Canteen", 37.4260, -122.0900),

        // Tuck Shops
        CampusShop("Block 25 Tuck Shop", "Tuck Shop", 37.4215, -122.0835),
        CampusShop("Block 26 Tuck Shop", "Tuck Shop", 37.4220, -122.0842),
        CampusShop("Block 27 Tuck Shop", "Tuck Shop", 37.4226, -122.0850),
        CampusShop("Block 28 Tuck Shop", "Tuck Shop", 37.4231, -122.0858),
        CampusShop("Block 33 Tuck Shop", "Tuck Shop", 37.4236, -122.0865),
        CampusShop("Block 34 Tuck Shop", "Tuck Shop", 37.4241, -122.0872),
        CampusShop("Block 36 Tuck Shop", "Tuck Shop", 37.4246, -122.0880),
        CampusShop("Block 38 Tuck Shop", "Tuck Shop", 37.4256, -122.0895),

        // UniMall Levels
        CampusShop("UniMall Level 1", "UniMall", 37.4200, -122.0820),
        CampusShop("UniMall Level 2", "UniMall", 37.4202, -122.0822),
        CampusShop("UniMall Level 3", "UniMall", 37.4204, -122.0824),
        CampusShop("UniMall Level 4", "UniMall", 37.4206, -122.0826),
        CampusShop("UniMall Level 5", "UniMall", 37.4208, -122.0828),

        // Food Courts & Others
        CampusShop("BH1 Food Court", "Food Court", 37.4270, -122.0910),
        CampusShop("N.K Food Court", "Food Court", 37.4275, -122.0918),
        CampusShop("Kittchen Ette", "Food Court", 37.4280, -122.0925),
        CampusShop("Apartment Food Court", "Food Court", 37.4285, -122.0932),
        CampusShop("C.C Food Court", "Food Court", 37.4290, -122.0940),
        CampusShop("UniHospital Pharmacy", "Pharmacy", 37.4190, -122.0810),
        CampusShop("34 Block Food Court", "Food Court", 37.4248, -122.0875)
    )
}
