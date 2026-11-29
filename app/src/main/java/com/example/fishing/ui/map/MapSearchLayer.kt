package com.example.fishing.ui.map

import android.graphics.Color
import com.example.fishing.model.GeoPoint
import com.example.fishing.model.MapBounds
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.fillColor
import org.maplibre.android.style.layers.PropertyFactory.fillOutlineColor
import org.maplibre.android.style.layers.PropertyFactory.lineColor
import org.maplibre.android.style.layers.PropertyFactory.lineWidth
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

/**
 * Highlighted area from the location search: a filled polygon for a water
 * body, or a line for a river. Only the selected object is shown here; search
 * results themselves stay in the list for the first version.
 */
internal object MapSearchLayer {

    private const val HIGHLIGHT_FILL = 0x4B0000FF
    private const val HIGHLIGHT_LINE = 0xFFFF0000.toInt()

    fun ensure(style: Style) {
        if (style.getSource(MapStyle.SOURCE_HIGHLIGHTED_AREA) != null) return
        style.addSource(
            GeoJsonSource(
                MapStyle.SOURCE_HIGHLIGHTED_AREA,
                FeatureCollection.fromFeatures(emptyList())
            )
        )
        style.addLayer(
            FillLayer(MapStyle.LAYER_HIGHLIGHTED_FILL, MapStyle.SOURCE_HIGHLIGHTED_AREA)
                .withProperties(
                    fillColor(HIGHLIGHT_FILL),
                    fillOutlineColor(HIGHLIGHT_LINE)
                )
        )
        style.addLayer(
            LineLayer(MapStyle.LAYER_HIGHLIGHTED_LINE, MapStyle.SOURCE_HIGHLIGHTED_AREA)
                .withProperties(
                    lineColor(HIGHLIGHT_LINE),
                    lineWidth(2f)
                )
        )
    }

    fun update(style: Style, points: List<GeoPoint>?) {
        val source = style.getSourceAs<GeoJsonSource>(MapStyle.SOURCE_HIGHLIGHTED_AREA) ?: return
        val feature = feature(points)
        source.setGeoJson(
            if (feature == null) {
                FeatureCollection.fromFeatures(emptyList())
            } else {
                FeatureCollection.fromFeature(feature)
            }
        )
    }

    fun feature(points: List<GeoPoint>?): Feature? {
        if (points == null || points.size < 2) return null
        val geometry = if (points.size >= 3) {
            val ring = if (points.first() == points.last()) points else points + points.first()
            val ringPoints = ring.map {
                Point.fromLngLat(it.longitude, it.latitude)
            }.toMutableList()
            Polygon.fromLngLats(mutableListOf(ringPoints))
        } else {
            LineString.fromLngLats(
                points.map {
                    Point.fromLngLat(it.longitude, it.latitude)
                }.toMutableList()
            )
        }
        return Feature.fromGeometry(geometry)
    }

    /** Extent of a highlighted area, used for camera fitting in MAP-02e. */
    fun bounds(points: List<GeoPoint>): MapBounds? {
        if (points.isEmpty()) return null
        return MapBounds(
            south = points.minOf { it.latitude },
            north = points.maxOf { it.latitude },
            west = points.minOf { it.longitude },
            east = points.maxOf { it.longitude }
        )
    }
}
