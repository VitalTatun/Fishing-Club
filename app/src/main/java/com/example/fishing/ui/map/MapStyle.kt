package com.example.fishing.ui.map

/**
 * MapLibre style URL, source and layer identifiers.
 *
 * All ids live in one place so the screens and the style setup cannot drift
 * apart. The identifiers are also the contract used by click handling: a
 * rendered feature is only actionable if it comes from one of these layers.
 */
internal object MapStyle {
    /**
     * OpenFreeMap Liberty: free, no API key, commercial use allowed. Changing
     * the provider later is a one-line change here.
     */
    const val STYLE_URL = "https://tiles.openfreemap.org/styles/liberty"

    const val SOURCE_PUBLIC = "reports-public"
    const val SOURCE_OWN = "reports-own"
    const val SOURCE_SELECTED = "selected-report"
    const val SOURCE_HIGHLIGHTED_AREA = "highlighted-area"

    const val LAYER_HIGHLIGHTED_FILL = "highlighted-area-fill"
    const val LAYER_HIGHLIGHTED_LINE = "highlighted-area-line"

    const val LAYER_PUBLIC_CLUSTERS = "reports-public-clusters"
    const val LAYER_PUBLIC_CLUSTER_COUNT = "reports-public-cluster-count"
    const val LAYER_PUBLIC_MARKERS = "reports-public-markers"

    const val LAYER_OWN_CLUSTERS = "reports-own-clusters"
    const val LAYER_OWN_CLUSTER_COUNT = "reports-own-cluster-count"
    const val LAYER_OWN_MARKERS = "reports-own-markers"

    const val LAYER_SELECTED_MARKER = "selected-report-marker"

    const val CLUSTER_RADIUS = 60
    const val CLUSTER_MAX_ZOOM = 13

    const val DEFAULT_CENTER_LAT = 53.9
    const val DEFAULT_CENTER_LNG = 27.5667
    const val DEFAULT_ZOOM = 6.0
    const val LOCATION_ZOOM = 15.0
}
