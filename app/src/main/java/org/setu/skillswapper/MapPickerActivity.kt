package org.setu.skillswapper

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import timber.log.Timber

import android.Manifest  //Lets code name the location permission
import android.content.pm.PackageManager // checks if permission was granted
import android.widget.Toast //The little popup messages
import androidx.activity.result.contract.ActivityResultContracts //asks for the permissions, same way as image picker
import androidx.core.content.ContextCompat //checks permission in a way that works on all android versions
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider //OSMDroids parts that readythe GPS and draw the "you are here" dot
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

class MapPickerActivity : AppCompatActivity() {

    private lateinit var map: MapView
    private var selectedPoint: GeoPoint? = null
    private var marker: Marker? = null

    //Draws the blue "you are here" dot and keeps track of phones location
    private var myLocationOverlay: MyLocationNewOverlay? = null


    // Asks the user for location permission, then runs this code with their answer
    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            if (results.values.any { it }) {
                startTrackingLocation()
            } else {
                Toast.makeText(this, "Location permission denied", Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // OSM needs to know which app is asking for map tiles
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_map_picker)

        map = findViewById(R.id.map)
        map.setTileSource(TileSourceFactory.MAPNIK)  // The standard OpenStreetMap style
        map.setMultiTouchControls(true)   // Pinch to zoom

        // Start where the swap already is, or Waterford if it has no location yet
        val lat = intent.getDoubleExtra("latitude", 52.245954)
        val lon = intent.getDoubleExtra("longitude", -7.139539)

        val start = GeoPoint(lat, lon)

        map.controller.setZoom(16.0)
        map.controller.setCenter(start)
        setSelectedPoint(start)
        showExistingSwaps()




        // Tap or long press the map to move the pin
        val receiver = object : MapEventsReceiver {
            override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                setSelectedPoint(point)
                return true
            }

            override fun longPressHelper(point: GeoPoint): Boolean {
                setSelectedPoint(point)
                return true
            }
        }
        map.overlays.add(MapEventsOverlay(receiver))



        //Start tracking if permission was already given, otherwise ask for it
        if(hasLocationPermission()) {
            startTrackingLocation()
        }
        else{
            locationPermission.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }


        //Move the pin to where the phone is right now
        findViewById<Button>(R.id.myLocationButton).setOnClickListener {
            val here = myLocationOverlay?.myLocation //Asks the dot where you are
            if (here == null) {
                Toast.makeText(this, "Still finding your location...", Toast.LENGTH_SHORT).show()
            }

            else{
                val point = GeoPoint(here.latitude, here.longitude)
                setSelectedPoint(point) //Moves pin there
                map.controller.animateTo(point) //Slides map to that spot
                Timber.d("Moved pin to current location $(point.latitude), $(point.longitude)")
            }


        }






        // Send the chosen spot back to the Add/Edit screen
        findViewById<Button>(R.id.confirmLocationButton).setOnClickListener {
            val point = selectedPoint ?: return@setOnClickListener

            val result = Intent()
                .putExtra("latitude", point.latitude)
                .putExtra("longitude", point.longitude)

            Timber.d("Picked location ${point.latitude}, ${point.longitude}")
            setResult(Activity.RESULT_OK, result)
            finish()
        }
    }

    //True if the user has already allowed precise or approximate location
    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }



    //Turn on "you are here" dot whcih reads the phones GPS / network location

    private fun startTrackingLocation() {
        if(myLocationOverlay != null) return //Already tracking, don't add a second dot

        myLocationOverlay = MyLocationNewOverlay(GpsMyLocationProvider(this), map).apply{
            enableMyLocation()
        }
        map.overlays.add(myLocationOverlay)
        map.invalidate() //Redraw the map so dot shows
    }







    // Move the "selected" pin to a new spot
    private fun setSelectedPoint(point: GeoPoint) {
        selectedPoint = point

        if (marker == null) {
            marker = Marker(map).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            map.overlays.add(marker)
        }

        marker?.position = point
        marker?.title = "Selected location"
        map.invalidate()   // Redraw the map
    }

    // Show every swap that has a pinned location
    private fun showExistingSwaps() {
        AppData.swaps.findAll().forEach { swap ->
            val lat = swap.latitude
            val lon = swap.longitude

            if (lat != null && lon != null) {
                val swapMarker = Marker(map).apply {
                    position = GeoPoint(lat, lon)
                    title = "Wants: ${swap.skillWanted}"
                    snippet = "Offers: ${swap.skillOffered}"
                    setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                }
                map.overlays.add(swapMarker)
            }
        }
        map.invalidate()
    }

    // The map has to be told when the screen pauses and resumes
    override fun onResume() {
        super.onResume()
        map.onResume()
        myLocationOverlay?.enableMyLocation()
    }

    override fun onPause() {
        myLocationOverlay?.disableMyLocation()  //Stops using GPS when screen isnt showing, saves battery
        map.onPause()
        super.onPause()

    }
}