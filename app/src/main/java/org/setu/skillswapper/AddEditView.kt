package org.setu.skillswapper

// Everything the Add/Edit screen can be told to show.
// The presenter calls these; AddEditActivity decides how they look.
interface AddEditView {
    fun showEditTitle()
    fun showSwap(wanted: String, offered: String, location: String)
    fun showImage(image: String)
    fun clearImage()
    fun showLocationText(text: String)
    fun showPin(latitude: Double, longitude: Double)
    fun showWantedError()
    fun showOfferedError()
    fun showLocationError()
    fun showMessage(message: String)
    fun close()
}