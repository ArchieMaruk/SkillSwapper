package org.setu.skillswapper

import timber.log.Timber

// The logic for the Add/Edit screen. It talks to the Model (AppData.swaps)
// and tells the View (AddEditActivity) what to show.
class AddEditPresenter(private val view: AddEditView) {

    private var editingId: Long? = null
    private var image: String = ""  // "" means no image

    // Public so the activity can open the map at the current pin
    var latitude: Double? = null   // null means no pin
        private set
    var longitude: Double? = null
        private set

    // Called once when the screen opens, id is null when adding a new swap
    fun start(id: Long?) {
        editingId = id
        if (id == null) return

        val swap = AppData.swaps.findOne(id)
        if (swap == null) {
            view.showMessage("Swap not found")
            view.close()
            return
        }

        view.showEditTitle()
        view.showSwap(swap.skillWanted, swap.skillOffered, swap.location)

        if (swap.image.isNotEmpty()) {
            image = swap.image
            view.showImage(image)
        }

        latitude = swap.latitude
        longitude = swap.longitude

        val lat = latitude
        val lon = longitude
        if (lat != null && lon != null) {
            view.showPin(lat, lon)
        }
    }

    // The user picked an image
    fun onImagePicked(newImage: String) {
        image = newImage
        view.showImage(image)
    }

    // The user removed an image
    fun onRemoveImage() {
        image = ""
        view.clearImage()
    }

    // The user picked a spot on the map
    fun onLocationPicked(lat: Double, lon: Double) {
        latitude = lat
        longitude = lon
        view.showLocationText("%.5f, %.5f".format(lat, lon)) // % is how Kotlin rounds a number when turning it to text
        view.showPin(lat, lon)
    }

    // The user pressed Save, so check the input and then create or update the swap
    fun onSave(wanted: String, offered: String, location: String) {
        if (wanted.isEmpty()) {
            view.showWantedError()
            return
        }
        if (offered.isEmpty()) {
            view.showOfferedError()
            return
        }
        if (location.isEmpty()) {
            view.showLocationError()
            return
        }

        val id = editingId
        if (id == null) {
            AppData.swaps.create(
                SkillSwapModel(
                    skillWanted = wanted,
                    skillOffered = offered,
                    location = location,
                    image = image,
                    latitude = latitude,
                    longitude = longitude
                )
            )
            Timber.d("Created swap: $wanted for $offered")
            view.showMessage("Swap created")
        } else {
            AppData.swaps.update(
                SkillSwapModel(
                    id = id,
                    skillWanted = wanted,
                    skillOffered = offered,
                    location = location,
                    image = image,
                    latitude = latitude,
                    longitude = longitude
                )
            )
            Timber.d("Updated swap id=$id")
            view.showMessage("Swap updated")
        }

        view.close()
    }
}