package com.example.fishing.ui.map

import android.graphics.Color
import com.example.fishing.data.geo.GeoPolygon
import com.example.fishing.data.geo.PlaceGeometry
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
 * Highlighted area from the location search: polygons with holes for lakes and
 * reservoirs, lines for rivers. Each polygon is a separate feature so a
 * MultiPolygon does not turn its second part into a hole.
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

    fun update(style: Style, geometry: PlaceGeometry?) {
        val source = style.getSourceAs<GeoJsonSource>(MapStyle.SOURCE_HIGHLIGHTED_AREA) ?: return
        source.setGeoJson(FeatureCollection.fromFeatures(features(geometry)))
    }

    internal fun features(geometry: PlaceGeometry?): List<Feature> {
        if (geometry == null) return emptyList()
        return buildList {
            geometry.polygons.forEach { polygon ->
                toFeature(polygon)?.let(::add)
            }
            geometry.lines.forEach { line ->
                val points = line.toPoints()
                if (points.size >= 2) {
                    add(Feature.fromGeometry(LineString.fromLngLats(points.toMutableList())))
                }
            }
        }
    }

    private fun toFeature(polygon: GeoPolygon): Feature? {
        val outer = polygon.outer.toPoints()
        if (outer.size < 3) return null
        val holes = polygon.holes
            .map { it.toPoints() }
            .filter { it.size >= 3 }
        return Feature.fromGeometry(
            Polygon.fromOuterInner(
                LineString.fromLngLats(outer.toMutableList()),
                holes.map { LineString.fromLngLats(it.toMutableList()) }
            )
        )
    }

    private fun List<GeoPoint>.toPoints(): List<Point> = map { point ->
        Point.fromLngLat(point.longitude, point.latitude)
    }

    /** Kept for callers that want the highlighted extent without the geometry. */
    fun bounds(geometry: PlaceGeometry): MapBounds? {
        val points = geometry.polygons.flatMap { polygon ->
            polygon.outer + polygon.holes.flatten()
        } + geometry.lines.flatten()
        if (points.isEmpty()) return null
        return MapBounds(
            south = points.minOf { it.latitude },
            north = points.maxOf { it.latitude },
            west = points.minOf { it.longitude },
            east = points.maxOf { it.longitude }
        )
    }
}
