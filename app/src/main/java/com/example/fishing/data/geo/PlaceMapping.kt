package com.example.fishing.data.geo

/** Shared kind/subtitle rules for Photon and Nominatim. */
internal fun photonKind(osmKey: String?, osmValue: String?): PlaceKind = when (osmKey) {
    "place" -> when (osmValue) {
        "city", "town", "village", "hamlet", "isolated_dwelling",
        "suburb", "neighbourhood", "quarter", "borough" -> PlaceKind.SETTLEMENT
        else -> PlaceKind.OTHER
    }
    "natural" -> if (osmValue == "water") PlaceKind.WATER else PlaceKind.OTHER
    "water" -> PlaceKind.WATER
    "waterway" -> PlaceKind.WATER
    "landuse" -> if (osmValue == "reservoir" || osmValue == "basin") PlaceKind.WATER else PlaceKind.OTHER
    "highway", "building" -> PlaceKind.ADDRESS
    "amenity", "shop", "tourism", "leisure", "historic", "office", "man_made" -> PlaceKind.POI
    else -> PlaceKind.OTHER
}

internal fun photonSubtitle(
    kind: PlaceKind,
    osmKey: String?,
    osmValue: String?,
    state: String?,
    county: String?,
    country: String?
): String? {
    val type = when (kind) {
        PlaceKind.SETTLEMENT -> when (osmValue) {
            "city", "town" -> "город"
            "village", "hamlet" -> "деревня"
            "isolated_dwelling" -> "хутор"
            "suburb", "neighbourhood", "quarter", "borough" -> "район"
            else -> "населённый пункт"
        }
        PlaceKind.WATER -> if (osmKey == "waterway") "река" else "водоём"
        PlaceKind.ADDRESS -> "адрес"
        PlaceKind.POI -> "место"
        PlaceKind.OTHER -> null
    }
    val region = state ?: county ?: country
    return listOfNotNull(type, region).distinct().joinToString(" · ").ifBlank { null }
}

internal fun nominatimKind(category: String?, type: String?): PlaceKind = when (category) {
    "place" -> when (type) {
        "city", "town", "village", "hamlet", "isolated_dwelling",
        "suburb", "neighbourhood", "quarter", "borough" -> PlaceKind.SETTLEMENT
        else -> PlaceKind.OTHER
    }
    "natural" -> if (type == "water") PlaceKind.WATER else PlaceKind.OTHER
    "water" -> PlaceKind.WATER
    "waterway" -> PlaceKind.WATER
    "landuse" -> if (type == "reservoir" || type == "basin") PlaceKind.WATER else PlaceKind.OTHER
    "highway", "building", "address" -> PlaceKind.ADDRESS
    "amenity", "shop", "tourism", "leisure", "historic", "office", "man_made" -> PlaceKind.POI
    else -> PlaceKind.OTHER
}

internal fun nominatimSubtitle(
    kind: PlaceKind,
    category: String?,
    type: String?,
    displayName: String
): String? {
    val typeLabel = when (kind) {
        PlaceKind.SETTLEMENT -> when (type) {
            "city", "town" -> "город"
            "village", "hamlet" -> "деревня"
            "isolated_dwelling" -> "хутор"
            else -> "населённый пункт"
        }
        PlaceKind.WATER -> if (category == "waterway") "река" else "водоём"
        PlaceKind.ADDRESS -> "адрес"
        PlaceKind.POI -> "место"
        PlaceKind.OTHER -> null
    }
    val region = displayName.split(',')
        .map { it.trim() }
        .drop(1)
        .lastOrNull { it.isNotBlank() }
    return listOfNotNull(typeLabel, region).distinct().joinToString(" · ").ifBlank { null }
}
