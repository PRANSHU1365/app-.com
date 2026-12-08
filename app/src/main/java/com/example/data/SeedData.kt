package com.example.data

import com.google.firebase.firestore.FieldValue

object SeedData {

    data class SeedCategory(
        val id: String,
        val name: String,
        val slug: String,
        val description: String,
        val iconKey: String,
        val basePrice: Long,
        val sortOrder: Long
    )

    val defaultCategories: List<SeedCategory> = listOf(
        SeedCategory("cat_electricians", "Electricians", "electricians", "Wiring, switches, fans, MCB & inverter repair", "bolt", 299, 1),
        SeedCategory("cat_plumbers", "Plumbers", "plumbers", "Leak repairs, taps, bathroom fittings & pipelines", "water_drop", 249, 2),
        SeedCategory("cat_ac_repair", "AC Repair", "ac-repair", "Split/window AC servicing, gas refill & installation", "ac_unit", 499, 3),
        SeedCategory("cat_carpenters", "Carpenters", "carpenters", "Furniture repair, hinges, doors & custom shelves", "carpenter", 349, 4),
        SeedCategory("cat_painters", "Painters", "painters", "Interior wall painting, texture & waterproofing", "format_paint", 999, 5),
        SeedCategory("cat_home_cleaning", "Home Cleaning", "home-cleaning", "Deep kitchen, bathroom, sofa & full-home cleaning", "cleaning_services", 599, 6),
        SeedCategory("cat_mechanics", "Mechanics", "mechanics", "Doorstep car & bike diagnostics, battery & service", "build", 449, 7),
        SeedCategory("cat_appliance_repair", "Appliance Repair", "appliance-repair", "Washing machine, fridge, microwave & RO servicing", "kitchen", 399, 8),
        SeedCategory("cat_computer_repair", "Computer Repair", "computer-repair", "Laptop screen, SSD upgrade, OS & Wi-Fi setup", "computer", 399, 9),
        SeedCategory("cat_tutors", "Tutors", "tutors", "Home & online tutors for Math, Science & coding", "school", 499, 10),
        SeedCategory("cat_beauty", "Beauty Services", "beauty-services", "At-home salon, grooming, facials & bridal makeup", "spa", 699, 11),
        SeedCategory("cat_packers_movers", "Packers & Movers", "packers-movers", "Safe local shifting, packing & transport teams", "local_shipping", 2499, 12)
    )

    data class SeedProvider(
        val id: String,
        val ownerUid: String,
        val businessName: String,
        val ownerName: String,
        val categoryId: String,
        val categoryName: String,
        val bio: String,
        val city: String,
        val serviceArea: String,
        val latitude: Double,
        val longitude: Double,
        val baseRate: Long,
        val experienceYears: Long,
        val workingHours: String,
        val ratingAvg: Double,
        val reviewCount: Long,
        val completedJobs: Long,
        val services: List<ProviderServiceOffering>
    )

    fun defaultProviders(adminUid: String): List<SeedProvider> = listOf(
        SeedProvider(
            id = "prov_sparkfix",
            ownerUid = adminUid,
            businessName = "SparkFix Electricals",
            ownerName = "Rajesh Verma",
            categoryId = "cat_electricians",
            categoryName = "Electricians",
            bio = "Government-licensed master electrician specializing in smart home switches, MCB panels, inverter wiring, and urgent fault diagnostics.",
            city = "Bengaluru",
            serviceArea = "Indiranagar, Koramangala & HSR",
            latitude = 12.9784,
            longitude = 77.6408,
            baseRate = 299,
            experienceYears = 9,
            workingHours = "07:30 AM - 09:00 PM",
            ratingAvg = 4.9,
            reviewCount = 128,
            completedJobs = 342,
            services = listOf(
                ProviderServiceOffering("Ceiling Fan Installation", 349, 45, "Complete assembly, balancing & regulator setup"),
                ProviderServiceOffering("MCB & Fuse Board Repair", 499, 60, "Load testing, breaker swap & earthing check"),
                ProviderServiceOffering("Inverter & UPS Setup", 799, 90, "Home inverter wiring & battery terminal service")
            )
        ),
        SeedProvider(
            id = "prov_aquaflow",
            ownerUid = "demo_prov_plumber",
            businessName = "AquaFlow Plumbing Pro",
            ownerName = "Suresh Nair",
            categoryId = "cat_plumbers",
            categoryName = "Plumbers",
            bio = "Fast, clean leak detection, bathroom mixer replacements, overhead tank fittings, and blocked drain clearance with 30-day workmanship warranty.",
            city = "Bengaluru",
            serviceArea = "Whitefield, Marathahalli & Bellandur",
            latitude = 12.9698,
            longitude = 77.7500,
            baseRate = 249,
            experienceYears = 11,
            workingHours = "08:00 AM - 08:30 PM",
            ratingAvg = 4.8,
            reviewCount = 94,
            completedJobs = 278,
            services = listOf(
                ProviderServiceOffering("Tap & Mixer Replacement", 299, 35, "Leak-proof installation for kitchen or bath"),
                ProviderServiceOffering("Under-Sink Leak Repair", 399, 45, "Trap cleaning, gasket swap & pressure test"),
                ProviderServiceOffering("Water Motor Servicing", 649, 75, "Pump priming, valve check & capacitor swap")
            )
        ),
        SeedProvider(
            id = "prov_arcticair",
            ownerUid = "demo_prov_ac",
            businessName = "ArcticAir Climate Care",
            ownerName = "Imran Khan",
            categoryId = "cat_ac_repair",
            categoryName = "AC Repair",
            bio = "Certified HVAC specialists for Split, Inverter, and Window ACs. Foam-jet deep cleaning, R32/R410A gas charging, and PCB repair.",
            city = "Bengaluru",
            serviceArea = "Jayanagar, JP Nagar & BTM",
            latitude = 12.9250,
            longitude = 77.5938,
            baseRate = 499,
            experienceYears = 8,
            workingHours = "08:00 AM - 09:00 PM",
            ratingAvg = 4.9,
            reviewCount = 215,
            completedJobs = 520,
            services = listOf(
                ProviderServiceOffering("Foam-Jet Split AC Service", 599, 60, "Indoor/outdoor coil wash, drain flush & cooling check"),
                ProviderServiceOffering("AC Gas Refill & Leak Check", 1899, 90, "Nitrogen pressure test + genuine refrigerant"),
                ProviderServiceOffering("Split AC Installation", 1499, 120, "Mounting, copper piping & vacuum commissioning")
            )
        ),
        SeedProvider(
            id = "prov_woodcraft",
            ownerUid = "demo_prov_carpenter",
            businessName = "WoodCraft Studio",
            ownerName = "Manoj Vishwakarma",
            categoryId = "cat_carpenters",
            categoryName = "Carpenters",
            bio = "Precision woodworking for modular kitchens, soft-close wardrobe hinges, smart door locks, and custom wall shelving.",
            city = "Bengaluru",
            serviceArea = "HSR Layout & Electronic City",
            latitude = 12.9121,
            longitude = 77.6446,
            baseRate = 349,
            experienceYears = 12,
            workingHours = "09:00 AM - 07:30 PM",
            ratingAvg = 4.7,
            reviewCount = 67,
            completedJobs = 189,
            services = listOf(
                ProviderServiceOffering("Door Lock & Latch Fitting", 449, 45, "Smart lock or mortise handle alignment"),
                ProviderServiceOffering("Wardrobe Hinge & Channel Fix", 399, 45, "Soft-close hydraulic hinge replacement"),
                ProviderServiceOffering("Furniture Assembly", 599, 90, "Bed, study desk, or flat-pack cabinet setup")
            )
        ),
        SeedProvider(
            id = "prov_sparklehome",
            ownerUid = "demo_prov_clean",
            businessName = "SparkleNest Deep Clean",
            ownerName = "Priya Menon",
            categoryId = "cat_home_cleaning",
            categoryName = "Home Cleaning",
            bio = "Eco-safe hospital-grade sanitization, kitchen degreasing, sofa shampooing, and move-in deep cleaning by trained 3-member crews.",
            city = "Bengaluru",
            serviceArea = "All Bengaluru Zones",
            latitude = 12.9716,
            longitude = 77.5946,
            baseRate = 599,
            experienceYears = 6,
            workingHours = "07:00 AM - 07:00 PM",
            ratingAvg = 4.85,
            reviewCount = 163,
            completedJobs = 410,
            services = listOf(
                ProviderServiceOffering("Bathroom Deep Descaling", 599, 60, "Tiles, glass partition, exhaust & fittings"),
                ProviderServiceOffering("Kitchen Degrease & Chimney Clean", 1199, 120, "Cabinets, hob, tiles & oil-filter wash"),
                ProviderServiceOffering("2BHK Full Home Deep Clean", 3499, 240, "3-person crew with industrial vacuum & steamer")
            )
        ),
        SeedProvider(
            id = "prov_colorcrest",
            ownerUid = "demo_prov_painter",
            businessName = "ColorCrest Interior Finish",
            ownerName = "Deepak Joshi",
            categoryId = "cat_painters",
            categoryName = "Painters",
            bio = "Dust-free wall putty, luxury emulsion repainting, accent textures, and terrace waterproofing with laser area estimation.",
            city = "Bengaluru",
            serviceArea = "Malleshwaram, Hebbal & Yelahanka",
            latitude = 13.0068,
            longitude = 77.5693,
            baseRate = 999,
            experienceYears = 10,
            workingHours = "08:30 AM - 06:30 PM",
            ratingAvg = 4.6,
            reviewCount = 52,
            completedJobs = 138,
            services = listOf(
                ProviderServiceOffering("Single Accent Wall Painting", 1499, 180, "Primer + 2 coats washable emulsion"),
                ProviderServiceOffering("Damp Wall Waterproofing", 2299, 240, "Crack seal, damp-proof coat & smooth putty")
            )
        ),
        SeedProvider(
            id = "prov_techpulse",
            ownerUid = "demo_prov_comp",
            businessName = "TechPulse Laptop & IT Fix",
            ownerName = "Karthik Rao",
            categoryId = "cat_computer_repair",
            categoryName = "Computer Repair",
            bio = "Chip-level laptop diagnostics, NVMe SSD & RAM upgrades, thermal repasting, MacBook screen replacement, and mesh Wi-Fi setup.",
            city = "Bengaluru",
            serviceArea = "Koramangala, Indiranagar & MG Road",
            latitude = 12.9352,
            longitude = 77.6245,
            baseRate = 399,
            experienceYears = 7,
            workingHours = "09:30 AM - 08:30 PM",
            ratingAvg = 4.9,
            reviewCount = 88,
            completedJobs = 264,
            services = listOf(
                ProviderServiceOffering("Laptop Speedup & SSD Upgrade", 599, 60, "OS migration, dust clean & thermal paste"),
                ProviderServiceOffering("Home Mesh Wi-Fi Optimization", 499, 45, "Router setup, dead-zone fix & security check")
            )
        ),
        SeedProvider(
            id = "prov_glamstudio",
            ownerUid = "demo_prov_beauty",
            businessName = "LuxeAtHome Beauty Studio",
            ownerName = "Ananya Kulkarni",
            categoryId = "cat_beauty",
            categoryName = "Beauty Services",
            bio = "Branded single-use kits for luxury facials, hair spa, manicure-pedicure, and event styling delivered right to your doorstep.",
            city = "Bengaluru",
            serviceArea = "Indiranagar, Ulsoor & Sadashivanagar",
            latitude = 12.9810,
            longitude = 77.6200,
            baseRate = 699,
            experienceYears = 5,
            workingHours = "09:00 AM - 08:00 PM",
            ratingAvg = 4.95,
            reviewCount = 141,
            completedJobs = 319,
            services = listOf(
                ProviderServiceOffering("Hydra-Glow Organic Facial", 1299, 75, "Deep cleanse, steam, mask & lymphatic massage"),
                ProviderServiceOffering("Classic Mani-Pedi Spa", 899, 60, "Cuticle care, scrub, polish & hydration")
            )
        ),
        SeedProvider(
            id = "prov_swiftmove",
            ownerUid = "demo_prov_movers",
            businessName = "SwiftShift Packers & Movers",
            ownerName = "Vikram Choudhary",
            categoryId = "cat_packers_movers",
            categoryName = "Packers & Movers",
            bio = "Damage-free multi-layer bubble & corrugated sheet packing, GPS-tracked closed trucks, and insured intra-city home shifting.",
            city = "Bengaluru",
            serviceArea = "Bengaluru Metro & Suburbs",
            latitude = 12.9592,
            longitude = 77.6974,
            baseRate = 2499,
            experienceYears = 14,
            workingHours = "06:00 AM - 10:00 PM",
            ratingAvg = 4.75,
            reviewCount = 110,
            completedJobs = 480,
            services = listOf(
                ProviderServiceOffering("1BHK Local Shifting Package", 3999, 240, "Packing cartons, 3 helpers & closed mini-truck"),
                ProviderServiceOffering("2BHK Complete Home Move", 6999, 360, "Furniture dismantle, bubble-wrap & reassembly")
            )
        ),
        SeedProvider(
            id = "prov_revdrive",
            ownerUid = "demo_prov_mech",
            businessName = "RevDrive Doorstep Auto",
            ownerName = "Harish Gowda",
            categoryId = "cat_mechanics",
            categoryName = "Mechanics",
            bio = "On-spot car battery jumpstart, periodic oil & filter service, brake pad replacement, and OBD-II fault scanning at home.",
            city = "Bengaluru",
            serviceArea = "South & East Bengaluru",
            latitude = 12.9166,
            longitude = 77.6101,
            baseRate = 449,
            experienceYears = 9,
            workingHours = "07:00 AM - 10:00 PM",
            ratingAvg = 4.8,
            reviewCount = 73,
            completedJobs = 215,
            services = listOf(
                ProviderServiceOffering("Battery Jumpstart & Health Test", 449, 30, "Alternator check + instant jumpstart"),
                ProviderServiceOffering("Doorstep Periodic Bike Service", 699, 75, "Engine oil, air filter, chain lube & wash")
            )
        )
    )

    fun categoryToMap(cat: SeedCategory): Map<String, Any> = mapOf(
        "name" to cat.name,
        "slug" to cat.slug,
        "description" to cat.description,
        "iconKey" to cat.iconKey,
        "basePrice" to cat.basePrice,
        "sortOrder" to cat.sortOrder,
        "active" to true,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun providerToMap(prov: SeedProvider): Map<String, Any> = mapOf(
        "ownerUid" to prov.ownerUid,
        "businessName" to prov.businessName,
        "ownerName" to prov.ownerName,
        "categoryId" to prov.categoryId,
        "categoryName" to prov.categoryName,
        "bio" to prov.bio,
        "city" to prov.city,
        "serviceArea" to prov.serviceArea,
        "latitude" to prov.latitude,
        "longitude" to prov.longitude,
        "baseRate" to prov.baseRate,
        "experienceYears" to prov.experienceYears,
        "workingHours" to prov.workingHours,
        "available" to true,
        "approvalStatus" to "approved",
        "ratingAvg" to prov.ratingAvg,
        "reviewCount" to prov.reviewCount,
        "completedJobs" to prov.completedJobs,
        "photoKey" to "showcase",
        "verificationDocName" to "verified_trade_license.pdf",
        "verificationSubmitted" to true,
        "services" to prov.services.map { it.toMap() },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}
