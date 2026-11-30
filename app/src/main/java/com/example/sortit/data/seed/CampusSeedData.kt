package com.example.sortit.data.seed

import com.example.sortit.core.model.ConfidenceLevel
import com.example.sortit.core.model.ScanSource
import com.example.sortit.core.model.WasteCategory
import com.example.sortit.data.local.CampusBinEntity
import com.example.sortit.data.local.CampusZoneEntity
import com.example.sortit.data.local.ScanRecordEntity
import com.example.sortit.data.local.WasteGuideEntity

object CampusSeedData {

    val dailyTips = listOf(
        "Empty containers before recycling so liquid does not contaminate dry paper.",
        "Keep food-soiled wrappers out of the recycling bin — place them in dry or wet waste per campus rule.",
        "Never drop batteries or e-waste in regular bins; use the marked hazardous collection point.",
        "Flatten clean cardboard and crush empty bottles to save bin space between collections."
    )

    val campusZones = listOf(
        CampusZoneEntity(
            id = "main_campus",
            name = "Main Academic Campus",
            description = "Classrooms, library, and central courtyard bins",
            specialRuleNote = "Blue recycling bins accept clean bottles & cans; lined coffee cups go to Dry Waste.",
            centerLat = 31.2554,
            centerLng = 75.7049
        ),
        CampusZoneEntity(
            id = "cafeteria_hub",
            name = "Central Cafeteria & Food Court",
            description = "High-volume compost, liquid drain, and dry packaging stations",
            specialRuleNote = "Pour out leftover drinks at the liquid station before sorting cups or bottles.",
            centerLat = 31.2562,
            centerLng = 75.7061
        ),
        CampusZoneEntity(
            id = "hostel_block",
            name = "Hostel Residential Wing",
            description = "Corridor wet/dry bins plus lobby e-waste drop box",
            specialRuleNote = "Used batteries, chargers, and bulbs must go into the lobby Hazardous e-waste box.",
            centerLat = 31.2541,
            centerLng = 75.7034
        ),
        CampusZoneEntity(
            id = "engineering_labs",
            name = "Engineering & Science Labs",
            description = "Workshops, makerspace, and lab safety disposal points",
            specialRuleNote = "Lab sharps, chemical vials, and solder scraps require the marked Hazardous collection point.",
            centerLat = 31.2569,
            centerLng = 75.7038
        )
    )

    val campusBins = listOf(
        CampusBinEntity(
            id = "bin_acad_1",
            campusId = "main_campus",
            buildingName = "Central Library Entrance",
            floorOrSpot = "Ground Floor Courtyard",
            acceptedCategories = listOf(WasteCategory.WET, WasteCategory.DRY, WasteCategory.RECYCLABLE),
            latitude = 31.2556,
            longitude = 75.7051,
            note = "3-bin sorting station with liquid drain tray"
        ),
        CampusBinEntity(
            id = "bin_acad_2",
            campusId = "main_campus",
            buildingName = "Block 34 Lecture Hall",
            floorOrSpot = "Main Corridor, Near Stairs",
            acceptedCategories = listOf(WasteCategory.DRY, WasteCategory.RECYCLABLE),
            latitude = 31.2550,
            longitude = 75.7044,
            note = "Clean paper, wrappers, and rinsed bottles only"
        ),
        CampusBinEntity(
            id = "bin_acad_3",
            campusId = "main_campus",
            buildingName = "Student Helpdesk & Admin",
            floorOrSpot = "Reception E-Waste Kiosk",
            acceptedCategories = listOf(WasteCategory.HAZARDOUS, WasteCategory.DRY),
            latitude = 31.2559,
            longitude = 75.7042,
            note = "Marked collection point for batteries, old cables, and small electronics"
        ),
        CampusBinEntity(
            id = "bin_cafe_1",
            campusId = "cafeteria_hub",
            buildingName = "Central Food Court",
            floorOrSpot = "Tray Return Counter",
            acceptedCategories = listOf(WasteCategory.WET, WasteCategory.DRY, WasteCategory.RECYCLABLE),
            latitude = 31.2563,
            longitude = 75.7062,
            note = "Separate food scraps (Wet) from clean bottles (Recyclable)"
        ),
        CampusBinEntity(
            id = "bin_hostel_1",
            campusId = "hostel_block",
            buildingName = "Hostel A Lobby",
            floorOrSpot = "Ground Floor Security Desk",
            acceptedCategories = listOf(WasteCategory.WET, WasteCategory.DRY, WasteCategory.HAZARDOUS),
            latitude = 31.2542,
            longitude = 75.7035,
            note = "Includes locked red battery & e-waste collection box"
        ),
        CampusBinEntity(
            id = "bin_lab_1",
            campusId = "engineering_labs",
            buildingName = "Innovation & Maker Lab",
            floorOrSpot = "Safety Exit Bay",
            acceptedCategories = listOf(WasteCategory.DRY, WasteCategory.RECYCLABLE, WasteCategory.HAZARDOUS),
            latitude = 31.2570,
            longitude = 75.7039,
            note = "Marked collection point for e-waste, batteries, and lab sharps"
        )
    )

    val wasteGuideItems = listOf(
        WasteGuideEntity(
            id = "guide_cup",
            name = "Disposable Coffee / Tea Cup",
            category = WasteCategory.DRY,
            keywords = listOf("cup", "coffee", "tea", "paper cup", "lined cup", "lid"),
            generalGuidance = "Check its material and campus bin label. Plastic-lined or food-soiled cups cannot be paper-recycled.",
            campusRule = "Empty remaining liquid, remove plastic lid (Recyclable if clean), and place the lined cup in the Dry Waste bin.",
            whyThisCategory = "Most disposable hot-drink cups have a thin polyethylene lining that contaminates paper recycling pulp.",
            isPopularQuestion = true,
            popularQuestion = "Can I recycle this cup?"
        ),
        WasteGuideEntity(
            id = "guide_bottle",
            name = "Clean Plastic Bottle",
            category = WasteCategory.RECYCLABLE,
            keywords = listOf("plastic", "bottle", "pet", "water bottle", "soda", "drink"),
            generalGuidance = "Empty any liquid first and keep the cap on if campus recycling accepts PET bottles.",
            campusRule = "Place in the marked Recycling bin if campus rules accept this bottle; otherwise use Dry Waste.",
            whyThisCategory = "Clean PET (#1) plastic bottles retain high material value when kept free of food or liquid residue.",
            isPopularQuestion = true,
            popularQuestion = "Do I need to empty plastic bottles before recycling?"
        ),
        WasteGuideEntity(
            id = "guide_banana",
            name = "Banana Peel & Fruit Scraps",
            category = WasteCategory.WET,
            keywords = listOf("banana", "peel", "fruit", "food", "scraps", "organic", "leftovers"),
            generalGuidance = "Biodegradable food waste breaks down cleanly in campus composting units.",
            campusRule = "Drop directly into the green Wet / Organic bin without plastic bags.",
            whyThisCategory = "Organic scraps contain high moisture and nutrients suitable for aerobic composting.",
            isPopularQuestion = false,
            popularQuestion = null
        ),
        WasteGuideEntity(
            id = "guide_tea_leaves",
            name = "Tea Leaves & Coffee Grounds",
            category = WasteCategory.WET,
            keywords = listOf("tea", "coffee", "grounds", "leaves", "filter", "wet"),
            generalGuidance = "Used tea leaves and coffee grounds belong in compostable wet waste.",
            campusRule = "Remove staple pins from tea bags first; place leaves or unbleached bags in Wet Waste.",
            whyThisCategory = "Nitrogen-rich organic grounds accelerate campus compost piles.",
            isPopularQuestion = false,
            popularQuestion = null
        ),
        WasteGuideEntity(
            id = "guide_wrapper",
            name = "Snack Wrapper / Foil Pouch",
            category = WasteCategory.DRY,
            keywords = listOf("wrapper", "chips", "snack", "foil", "packet", "paper wrapper"),
            generalGuidance = "Multi-layer snack wrappers are not accepted in standard campus recycling.",
            campusRule = "Shake out crumbs into Wet Waste and place the empty wrapper in the Dry Waste bin.",
            whyThisCategory = "Multi-layer laminated film cannot be separated in regular material recovery lines.",
            isPopularQuestion = true,
            popularQuestion = "Where do chip packets and wrappers go?"
        ),
        WasteGuideEntity(
            id = "guide_paper",
            name = "Clean Notebook Paper & Cardboard",
            category = WasteCategory.DRY,
            keywords = listOf("paper", "notebook", "cardboard", "sheet", "box", "printout"),
            generalGuidance = "Keep clean, dry paper flat and free from grease or food stains.",
            campusRule = "Use the Dry Waste or Paper Recycling bin in academic corridors.",
            whyThisCategory = "Dry, uncontaminated cellulose fibers can be pulped or sorted cleanly at collection.",
            isPopularQuestion = false,
            popularQuestion = null
        ),
        WasteGuideEntity(
            id = "guide_can",
            name = "Aluminum Beverage Can",
            category = WasteCategory.RECYCLABLE,
            keywords = listOf("can", "aluminum", "soda can", "tin", "metal"),
            generalGuidance = "Rinse out sugary residue so ants and odor do not build up in campus bins.",
            campusRule = "Place empty aluminum cans into the marked Recycling bin.",
            whyThisCategory = "Aluminum is infinitely recyclable and saves over 90% energy compared to virgin ore.",
            isPopularQuestion = false,
            popularQuestion = null
        ),
        WasteGuideEntity(
            id = "guide_battery",
            name = "Used Battery & Power Bank",
            category = WasteCategory.HAZARDOUS,
            keywords = listOf("battery", "cell", "lithium", "power bank", "aa", "aaa"),
            generalGuidance = "Never crush or throw batteries in wet, dry, or recycling bins due to fire and leak risks.",
            campusRule = "Take to the marked Hazardous collection point at Admin Reception, Hostel Lobby, or Maker Lab.",
            whyThisCategory = "Batteries contain heavy metals and reactive lithium electrolytes that can ignite in compactor trucks.",
            isPopularQuestion = true,
            popularQuestion = "Where can I safely drop old batteries on campus?"
        ),
        WasteGuideEntity(
            id = "guide_ewaste",
            name = "Broken Charger, Earphones & E-Waste",
            category = WasteCategory.HAZARDOUS,
            keywords = listOf("charger", "cable", "earphones", "usb", "ewaste", "electronics", "circuit"),
            generalGuidance = "Small electronics contain solder, copper, and flame retardants that need specialized recovery.",
            campusRule = "Deposit in the marked E-Waste / Hazardous collection point.",
            whyThisCategory = "E-waste should not enter landfill or standard dry waste streams.",
            isPopularQuestion = false,
            popularQuestion = null
        ),
        WasteGuideEntity(
            id = "guide_pizza_box",
            name = "Greasy Pizza Box / Food Container",
            category = WasteCategory.DRY,
            keywords = listOf("pizza", "greasy", "box", "container", "takeout", "food stained"),
            generalGuidance = "Tear off any clean lid for Dry/Recycling; oil-soaked cardboard belongs in Wet/Compost or Dry per campus rule.",
            campusRule = "Scrape food scraps into Wet Waste, then place soiled packaging in Dry Waste (clean lids in Recycling).",
            whyThisCategory = "Cooking oil weakens paper fibers and ruins clean recycling batches.",
            isPopularQuestion = false,
            popularQuestion = null
        )
    )

    fun initialSampleHistory(nowMillis: Long): List<ScanRecordEntity> {
        val oneHour = 3_600_000L
        val oneDay = 86_400_000L
        return listOf(
            ScanRecordEntity(
                itemName = "Plastic bottle",
                category = WasteCategory.RECYCLABLE,
                confidenceScore = 0.91f,
                confidenceLevel = ConfidenceLevel.HIGH,
                recommendedAction = "Empty any liquid first. Place in the marked recycling bin if campus rules accept this bottle.",
                explanation = "Clear rigid PET bottle texture detected with clean surface reflections.",
                campusNote = "Main Academic Campus: Blue recycling bins accept clean bottles & cans.",
                source = ScanSource.CAMERA,
                timestampMillis = nowMillis - (2 * oneHour),
                userConfirmed = true
            ),
            ScanRecordEntity(
                itemName = "Banana peel",
                category = WasteCategory.WET,
                confidenceScore = 0.87f,
                confidenceLevel = ConfidenceLevel.HIGH,
                recommendedAction = "Place directly in the green Compost / Wet waste bin without plastic wrapping.",
                explanation = "Organic warm-yellow/brown peel signature matches biodegradable food waste.",
                campusNote = "Compostable waste is collected daily from courtyard and cafeteria wet bins.",
                source = ScanSource.CAMERA,
                timestampMillis = nowMillis - (4 * oneHour),
                userConfirmed = true
            ),
            ScanRecordEntity(
                itemName = "Paper wrapper",
                category = WasteCategory.DRY,
                confidenceScore = 0.72f,
                confidenceLevel = ConfidenceLevel.MEDIUM,
                recommendedAction = "Shake out food crumbs and place the clean wrapper in the Dry waste bin.",
                explanation = "Light matte packaging color and flat edges indicate dry paper or laminated wrapper.",
                campusNote = "Dry waste bins are located beside every classroom staircase.",
                source = ScanSource.GALLERY,
                timestampMillis = nowMillis - oneDay - oneHour,
                userConfirmed = null
            )
        )
    }
}
