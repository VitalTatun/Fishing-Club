package com.example.fishing.model

/**
 * Normalization shared by "My places", duplicate hints and achievements:
 * trim, lower case, `ё → е`, punctuation to spaces, collapse whitespace.
 */
fun normalizeWaterName(value: String): String = value
    .trim()
    .lowercase()
    .replace('ё', 'е')
    .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()
