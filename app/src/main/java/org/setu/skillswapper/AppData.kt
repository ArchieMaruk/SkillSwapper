package org.setu.skillswapper

import android.content.Context
import java.io.File

// Holds the one store so every screen uses the same one
object AppData {

    // Set up in initialize(), because the store needs the app's folder to save into
    lateinit var swaps: SkillSwapMemStore
        private set

    // Makes the file swap_list.json in the app's private folder and creates the store with it
    fun initialize(context: Context) {
        val file = File(context.filesDir, "swap_list.json")
        swaps = SkillSwapMemStore(file)
    }
}
