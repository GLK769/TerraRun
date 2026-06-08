package com.example.my_app

import android.Manifest
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import android.graphics.Color
import org.osmdroid.tileprovider.tilesource.XYTileSource
import android.os.Bundle
import android.os.Looper
import android.util.Log
import androidx.activity.OnBackPressedCallback
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.location.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polygon
import org.osmdroid.views.overlay.Polyline
import org.json.JSONObject

class GPSrunner : AppCompatActivity() {

    lateinit var map: MapView
    lateinit var locationClient: FusedLocationProviderClient
    lateinit var runner: Marker
    lateinit var path: Polyline

    var loopClosed = false
    var startTime = System.currentTimeMillis()

    lateinit var tvDistance: TextView
    lateinit var tvTime: TextView
    lateinit var tvArea: TextView

    val points = mutableListOf<GeoPoint>()
    var totalDistance: Double = 0.0

    val db = Firebase.firestore
    val auth = FirebaseAuth.getInstance()
    val myUserId = auth.currentUser?.uid ?: "USER_${android.os.Build.ID}"

    private val territoryOverlays = mutableMapOf<String, Polygon>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_gpsrunner)

        tvDistance = findViewById(R.id.tvDistance)
        tvTime = findViewById(R.id.tvTime)
        tvArea = findViewById(R.id.tvArea)

        findViewById<View>(R.id.btnBack).setOnClickListener {
            showExitDialog()
        }

        setupMap()

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            setupLocation()
        } else {
            androidx.core.app.ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), 1
            )
        }

        startListeningTerritories()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showExitDialog()
            }
        })
    }

    private fun setupMap() {
        map = findViewById(R.id.map)
        map.setTileSource(
            XYTileSource("Dark", 1, 20, 256, ".png",
                arrayOf(
                    "https://a.basemaps.cartocdn.com/dark_all/",
                    "https://b.basemaps.cartocdn.com/dark_all/",
                    "https://c.basemaps.cartocdn.com/dark_all/"
                )
            )
        )
        map.setMultiTouchControls(true)
        map.controller.setZoom(18.5)

        runner = Marker(map)
        runner.icon = ContextCompat.getDrawable(this, R.drawable.run)
        runner.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
        map.overlays.add(runner)

        path = Polyline()
        path.outlinePaint.color = Color.parseColor("#00E5FF")
        path.outlinePaint.strokeWidth = 9f
        map.overlays.add(path)
    }

    private fun setupLocation() {
        locationClient = LocationServices.getFusedLocationProviderClient(this)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 3000L).build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                updateRunner(loc.latitude, loc.longitude)
            }
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {
            locationClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }
    }

    private fun startListeningTerritories() {
        db.collection("global_territories")
            .addSnapshotListener { snapshots, _ ->
                if (snapshots == null) return@addSnapshotListener

                for (doc in snapshots) {
                    val ownerId = doc.getString("owner_id") ?: ""
                    val geoJsonStr = doc.getString("geometry_json") ?: continue

                    try {
                        val geoPoints = parseGeoJsonToPoints(geoJsonStr)

                        // ✅ Color Logic: Tera Green, Dusro ka Red
                        val fill = if (ownerId == myUserId) Color.argb(90, 0, 255, 150)
                        else Color.argb(90, 255, 50, 50)
                        val stroke = if (ownerId == myUserId) Color.GREEN else Color.RED

                        updateMapOverlay(doc.id, geoPoints, fill, stroke)
                    } catch (_: Exception) {}
                }
            }
    }

    private fun parseGeoJsonToPoints(geoJsonStr: String): List<GeoPoint> {
        val json = JSONObject(geoJsonStr)
        val coords = json.getJSONArray("coordinates").getJSONArray(0)
        val res = mutableListOf<GeoPoint>()
        for (i in 0 until coords.length()) {
            val p = coords.getJSONArray(i)
            res.add(GeoPoint(p.getDouble(1), p.getDouble(0)))
        }
        return res
    }

    private fun updateMapOverlay(id: String, geoPoints: List<GeoPoint>, fill: Int, stroke: Int) {
        runOnUiThread {
            territoryOverlays[id]?.let { map.overlays.remove(it) }

            val poly = Polygon()
            val closed = geoPoints.toMutableList()
            if (closed.isNotEmpty()) closed.add(geoPoints.first())

            poly.points = closed
            poly.fillPaint.color = fill
            poly.outlinePaint.color = stroke
            poly.outlinePaint.strokeWidth = 4f

            map.overlays.add(poly)
            territoryOverlays[id] = poly
            map.invalidate()
        }
    }

    private fun updateRunner(lat: Double, lng: Double) {
        val point = GeoPoint(lat, lng)
        runner.position = point
        map.controller.animateTo(point)

        db.collection("users").document(myUserId)
            .update(mapOf("lat" to lat, "lng" to lng, "is_running" to true))

        val time = (System.currentTimeMillis() - startTime) / 1000
        tvTime.text = "${time}s"

        if (points.isNotEmpty()) {
            val dist = point.distanceToAsDouble(points.last())
            if (dist > 5) {
                totalDistance += dist
                points.add(point)
                path.addPoint(point)
            }
        } else points.add(point)

        tvDistance.text = if (totalDistance < 1000) "${totalDistance.toInt()} m"
        else "%.2f km".format(totalDistance / 1000)

        for (i in 0 until points.size - 10) {
            val oldPoint = points[i]
            if (point.distanceToAsDouble(oldPoint) < 15) {
                loopClosed = true
                val loopPoints = points.subList(i, points.size).toMutableList()
                loopPoints.add(oldPoint)

                val area = calculateArea(loopPoints)
                tvArea.text = "${area.toInt()} m²"

                // ✅ SAVE WITH UNIQUE ID (Taaki overwrite na ho)
                val runId = "${myUserId}_${System.currentTimeMillis()}"
                val geoJson = convertToGeoJson(loopPoints)
                db.collection("global_territories")
                    .document(runId)
                    .set(mapOf(
                        "geometry_json" to geoJson,
                        "owner_id" to myUserId
                    ))
                break
            }
        }
    }

    private fun convertToGeoJson(points: List<GeoPoint>): String {
        val coords = points.joinToString(",") { "[${it.longitude},${it.latitude}]" }
        return "{\"type\":\"Polygon\",\"coordinates\":[[$coords]]}"
    }

    private fun calculateArea(points: List<GeoPoint>): Double {
        if (points.size < 3) return 0.0
        var area = 0.0
        for (i in points.indices) {
            val p1 = points[i]
            val p2 = points[(i + 1) % points.size]
            area += Math.toRadians(p2.longitude - p1.longitude) *
                    (2 + Math.sin(Math.toRadians(p1.latitude)) +
                            Math.sin(Math.toRadians(p2.latitude)))
        }
        return Math.abs(area * 6378137.0 * 6378137.0 / 2.0)
    }

    override fun onDestroy() {
        super.onDestroy()
        db.collection("users").document(myUserId).update("is_running", false)
    }

    private fun showExitDialog() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Already Tired?")
            .setMessage("Are you sure you want to leave your run?")
            .setPositiveButton("Yes") { _, _ ->
                db.collection("users").document(myUserId).update("is_running", false)
                finish()
            }
            .setNegativeButton("No") { dialog, _ -> dialog.dismiss() }
            .setCancelable(false)
            .show()
    }
}
