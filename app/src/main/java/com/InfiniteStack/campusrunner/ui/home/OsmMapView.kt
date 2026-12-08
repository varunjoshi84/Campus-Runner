package com.InfiniteStack.campusrunner.ui.home

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.hypot
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.InfiniteStack.campusrunner.data.CampusShop
import com.InfiniteStack.campusrunner.data.remote.RunDto
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point

/**
 * OpenStreetMap view powered by MapLibre Native Android.
 * Renders shop pins (orange), nearby runner pins (green), and the user's active run pin (blue).
 */
@Composable
fun OsmMapView(
    shops: List<CampusShop>,
    runs: List<RunDto>,
    myRun: RunDto?,
    centerLat: Double,
    centerLng: Double,
    onShopClick: (CampusShop) -> Unit,
    onRunnerClick: (RunDto) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    MapLibre.getInstance(context)

    // OpenFreeMap vector style (OpenStreetMap data — free, no API key, no tile-policy block)
    val osmStyleUrl = "https://tiles.openfreemap.org/styles/liberty"

    val shopsRef = rememberUpdatedState(shops)
    val runsRef = rememberUpdatedState(runs)
    val myRunRef = rememberUpdatedState(myRun)
    val onShopClickRef = rememberUpdatedState(onShopClick)
    val onRunnerClickRef = rememberUpdatedState(onRunnerClick)

    var mapRef by remember { mutableStateOf<MapLibreMap?>(null) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            MapView(ctx).also { mapView ->
                mapView.onCreate(null)
                mapView.getMapAsync { map: MapLibreMap ->
                    mapRef = map
                    map.setStyle(Style.Builder().fromUri(osmStyleUrl)) { style ->
                        style.addImage("shop-pin", makeDotBitmap(0xFFE05624.toInt()))
                        style.addImage("runner-pin", makeDotBitmap(0xFF4CAF50.toInt()))
                        style.addImage("myrun-pin", makeDotBitmap(0xFF2196F3.toInt()))

                        val source = GeoJsonSource(
                            "campus-markers-source",
                            buildFeatureCollection(shopsRef.value, runsRef.value, myRunRef.value)
                        )
                        style.addSource(source)

                        val symbolLayer = SymbolLayer("campus-markers-layer", "campus-markers-source")
                            .withProperties(
                                PropertyFactory.iconImage(Expression.get("icon")),
                                PropertyFactory.iconSize(1.0f),
                                PropertyFactory.iconAllowOverlap(true),
                                PropertyFactory.iconIgnorePlacement(true),
                                PropertyFactory.textField(Expression.get("label")),
                                PropertyFactory.textSize(11f),
                                PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
                                PropertyFactory.textColor(0xFF1F2937.toInt()),
                                PropertyFactory.textHaloColor(0xFFFFFFFF.toInt()),
                                PropertyFactory.textHaloWidth(1.5f),
                                PropertyFactory.textOptional(true)
                            )
                        style.addLayer(symbolLayer)

                        map.addOnMapClickListener { latLng ->
                            val screenPoint = map.projection.toScreenLocation(latLng)
                            val tapBox = RectF(
                                screenPoint.x - 60f,
                                screenPoint.y - 60f,
                                screenPoint.x + 60f,
                                screenPoint.y + 60f
                            )
                            val hit = map.queryRenderedFeatures(tapBox, "campus-markers-layer")
                                .firstOrNull()
                            if (hit != null) {
                                val kind = hit.getStringProperty("kind")
                                val key = hit.getStringProperty("key")
                                when (kind) {
                                    "shop" -> {
                                        shopsRef.value.find { it.name == key }?.let {
                                            onShopClickRef.value(it)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                    "run" -> {
                                        runsRef.value.find { it.id == key }?.let {
                                            onRunnerClickRef.value(it)
                                            return@addOnMapClickListener true
                                        }
                                    }
                                }
                            }

                            // Screen-space fallback in case vector style layer missed the tap
                            val density = ctx.resources.displayMetrics.density
                            val maxTapPx = 36f * density

                            val nearestRun = runsRef.value
                                .map { run ->
                                    val pt = map.projection.toScreenLocation(LatLng(run.lat, run.lng))
                                    run to hypot(pt.x - screenPoint.x, pt.y - screenPoint.y)
                                }
                                .filter { it.second <= maxTapPx }
                                .minByOrNull { it.second }
                                ?.first

                            if (nearestRun != null) {
                                onRunnerClickRef.value(nearestRun)
                                return@addOnMapClickListener true
                            }

                            val nearestShop = shopsRef.value
                                .map { shop ->
                                    val pt = map.projection.toScreenLocation(LatLng(shop.lat, shop.lng))
                                    shop to hypot(pt.x - screenPoint.x, pt.y - screenPoint.y)
                                }
                                .filter { it.second <= maxTapPx }
                                .minByOrNull { it.second }
                                ?.first

                            if (nearestShop != null) {
                                onShopClickRef.value(nearestShop)
                                return@addOnMapClickListener true
                            }

                            false
                        }
                    }

                    map.cameraPosition = CameraPosition.Builder()
                        .target(LatLng(centerLat, centerLng))
                        .zoom(15.5)
                        .build()
                }
                mapView.onStart()
                mapView.onResume()
            }
        },
        update = { _ ->
            mapRef?.getStyle { style ->
                style.getSourceAs<GeoJsonSource>("campus-markers-source")
                    ?.setGeoJson(buildFeatureCollection(shops, runs, myRun))
            }
        },
        onReset = { mapView ->
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
    )
}

private fun buildFeatureCollection(
    shops: List<CampusShop>,
    runs: List<RunDto>,
    myRun: RunDto?
): FeatureCollection {
    val features = mutableListOf<Feature>()
    shops.forEach { shop ->
        features.add(
            Feature.fromGeometry(Point.fromLngLat(shop.lng, shop.lat)).apply {
                addStringProperty("kind", "shop")
                addStringProperty("icon", "shop-pin")
                addStringProperty("label", shop.name)
                addStringProperty("key", shop.name)
            }
        )
    }
    runs.forEach { run ->
        val isMine = myRun?.id == run.id || myRun?.runnerId == run.runnerId
        features.add(
            Feature.fromGeometry(Point.fromLngLat(run.lng, run.lat)).apply {
                addStringProperty("kind", "run")
                addStringProperty("icon", if (isMine) "myrun-pin" else "runner-pin")
                addStringProperty("label", run.runnerName ?: "Runner")
                addStringProperty("key", run.id)
            }
        )
    }
    return FeatureCollection.fromFeatures(features)
}

private fun makeDotBitmap(colorInt: Int, sizePx: Int = 48): Bitmap {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colorInt }
    val r = sizePx / 2f
    canvas.drawCircle(r, r, r - 2, paint)
    val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }
    canvas.drawCircle(r, r, r - 3, border)
    return bmp
}
