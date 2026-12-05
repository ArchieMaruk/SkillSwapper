package org.setu.skillswapper

import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.File
import java.util.concurrent.atomic.AtomicLong
import timber.log.Timber

// Holds every swap and saves them to a JSON file, so they survive the app closing - the store is given the file to save to
class SkillSwapMemStore(private val file: File) {

    private val swaps = ArrayList<SkillSwapModel>()
    private val lastId = AtomicLong(0L)

    // Gson turns the swap list into JSON text and back
    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    // Runs when the store is created: load any saved swaps as soon as store is created
    init {
        load()
    }

    fun findAll(): List<SkillSwapModel> {
        return swaps
    }

    fun create(swap: SkillSwapModel) {
        swap.id = lastId.incrementAndGet()
        swaps.add(swap)
        save()
        Timber.d("Store: created swap id=${swap.id}")
    }

    fun update(swap: SkillSwapModel): Boolean {
        val foundSwap = findOne(swap.id)
        return if (foundSwap != null) {
            foundSwap.skillWanted = swap.skillWanted
            foundSwap.skillOffered = swap.skillOffered
            foundSwap.location = swap.location
            foundSwap.image = swap.image
            foundSwap.latitude = swap.latitude
            foundSwap.longitude = swap.longitude
            save()
            Timber.d("Store: updated swap id=${swap.id}")
            true
        } else {
            false
        }
    }

    fun delete(id: Long): Boolean {
        val foundSwap = findOne(id)
        return if (foundSwap != null) {
            swaps.remove(foundSwap)
            save()
            Timber.d("Store: deleted swap id=$id")
            true
        } else {
            false
        }
    }

    fun findOne(id: Long): SkillSwapModel? {
        return swaps.find { s -> s.id == id }
    }

    // Read JSON file and fill the list
    private fun load() {
        if (!file.exists()) return

        val type = object : TypeToken<ArrayList<SkillSwapModel>>() {}.type
        val loaded: ArrayList<SkillSwapModel> =
            gson.fromJson(file.readText(), type) ?: arrayListOf()

        swaps.clear()
        swaps.addAll(loaded)

        // Carry on numbering from the highest saved id
        lastId.set(swaps.maxOfOrNull { it.id } ?: 0L)
        Timber.d("Store: loaded ${swaps.size} swaps")
    }

    // Write the whole list to the JSON file
    private fun save() {
        file.parentFile?.mkdirs()
        file.writeText(gson.toJson(swaps))
    }
}
