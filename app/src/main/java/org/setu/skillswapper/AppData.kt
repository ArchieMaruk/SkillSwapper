package org.setu.skillswapper

import android.content.Context
import java.io.File

// Holds the one store so every screen uses the same one
object AppData {

    // Set up in initialize(), because the store needs the app's folder to save into
    lateinit var swaps: SkillSwapMemStore
        private set

    // Create the store with the JSON file it saves to
    fun initialize(context: Context) {
        val file = File(context.filesDir, "swap_list.json")
        swaps = SkillSwapMemStore(file)
    }
}
