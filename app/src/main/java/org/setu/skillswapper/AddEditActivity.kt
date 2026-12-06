package org.setu.skillswapper

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import timber.log.Timber
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

class AddEditActivity : AppCompatActivity(), AddEditView {

    private lateinit var wantedInput: EditText
    private lateinit var offeredInput: EditText
    private lateinit var locationInput: EditText
    private lateinit var imagePreview: ImageView
    private lateinit var miniMap: MapView
    private var miniMarker: Marker? = null


    //Does the thinking for this page: loading, checking and saving
    private lateinit var presenter: AddEditPresenter

    // Opens the phone's file picker and gets back the chosen image
    private val imagePicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                try {
                    contentResolver.takePersistableUriPermission(
                        uri, Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: SecurityException) {
                    // Some image sources don't allow this, which is fine
                }

                presenter.onImagePicked(uri.toString())
            }
        }

    // Opens the map screen and puts the chosen coordinates in the location box
    private val mapPicker =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data ?: return@registerForActivityResult
                val lat = data.getDoubleExtra("latitude", 0.0)
                val lon = data.getDoubleExtra("longitude", 0.0)

                presenter.onLocationPicked(lat,lon)
            }

        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().userAgentValue = packageName
        setContentView(R.layout.activity_add_edit)

        wantedInput = findViewById(R.id.wantedInput)
        offeredInput = findViewById(R.id.offeredInput)
        locationInput = findViewById(R.id.locationInput)

        // Must be found before presenter.start() runs, or editing a swap crashes
        imagePreview = findViewById(R.id.imagePreview)
        
        // Small preview map: shows the pin, but can't be dragged
        miniMap = findViewById(R.id.miniMap)
        miniMap.setTileSource(TileSourceFactory.MAPNIK)
        miniMap.setMultiTouchControls(false)
        miniMap.setOnTouchListener { _, _ -> true }   // Swallows touches so it can't be moved
        miniMap.controller.setZoom(16.0)

        // Create the presenter and give it this page, then let it load the swap (if editing)
        presenter = AddEditPresenter(this)
        val id = intent.getLongExtra("id", -1L).takeIf { it != -1L }
        presenter.start(id)

        // Open the map, starting at the current pin if there is one
        findViewById<Button>(R.id.pickLocationButton).setOnClickListener {
            val intent = Intent(this, MapPickerActivity::class.java)
            val lat = presenter.latitude
            val lon = presenter.longitude
            if (lat != null && lon != null) {
                intent.putExtra("latitude", lat)
                intent.putExtra("longitude", lon)
            }
            mapPicker.launch(intent)
        }

        // Open the picker, showing only images
        findViewById<Button>(R.id.pickImageButton).setOnClickListener {
            imagePicker.launch(arrayOf("image/*"))
        }

        // Clear the image, then Save to remove it from the swap
        findViewById<Button>(R.id.removeImageButton).setOnClickListener {
            presenter.onRemoveImage()
        }

        findViewById<Button>(R.id.saveButton).setOnClickListener {
            presenter.onSave(
                wantedInput.text.toString().trim(),
                offeredInput.text.toString().trim(),
                locationInput.text.toString().trim()
            )
        }
        findViewById<Button>(R.id.cancelButton).setOnClickListener { finish() }
    }


    override fun onResume() {
        super.onResume()
        miniMap.onResume()
    }

    override fun onPause() {
        miniMap.onPause()
        super.onPause()
    }


    // ---------- AddEditView: how this screen shows what the presenter tells it ---------

    override fun showEditTitle(){
            findViewById<TextView>(R.id.formTitle).text = "Edit Swap"
    }

    override fun showSwap(wanted: String, offered: String, location: String){
        wantedInput.setText(wanted)
        offeredInput.setText(offered)
        locationInput.setText(location)
    }


    override fun showImage(image: String){
        imagePreview.setImageURI(Uri.parse(image))
    }

    override fun clearImage(){
        imagePreview.setImageDrawable(null)
    }

    override fun showLocationText(text: String) {
        locationInput.setText(text)
    }

    // Show the mini map with a pin at this spot
    override fun showPin(latitude: Double, longitude: Double) {
        val point = GeoPoint(latitude, longitude)
        miniMap.visibility = android.view.View.VISIBLE
        miniMap.controller.setCenter(point)

        if (miniMarker == null) {
            miniMarker = Marker(miniMap).apply {
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            }
            miniMap.overlays.add(miniMarker)
        }
        miniMarker?.position = point
        miniMap.invalidate()
    }

    override fun showWantedError() {
        wantedInput.error = "Required"
    }

    override fun showOfferedError() {
        offeredInput.error = "Required"
    }

    override fun showLocationError() {
        locationInput.error = "Required"
    }

    override fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun close() {
        finish()
    }

}