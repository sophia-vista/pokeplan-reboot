package app.pokeplan.platform

import android.content.Context
import app.pokeplan.app.CameraPrefs

/**
 * A copy of the camera's choices in a small private file of its own (GEAR 5.24A.5), so the camera can start with them without opening the
 * save: over the lock screen the save is never opened. Once the save is open its copy wins and this file is refreshed from it.
 * It holds the camera's switches and the guide the owner last chose, nothing else; no photo, place or name is in it.
 */
object CameraPrefsFile {
    class Saved(val prefs: CameraPrefs, val haptics: Boolean, val reduceMotion: Boolean)

    private const val FILE = "camera_prefs"

    private fun file(context: Context) = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun write(context: Context, prefs: CameraPrefs, haptics: Boolean, reduceMotion: Boolean) {
        file(context).edit()
            .putString("template", prefs.template).putInt("orientation", prefs.orientation)
            .putString("favourites", prefs.favourites.joinToString(","))
            .putString("shape", prefs.shape).putString("flash", prefs.flash)
            .putString("levelLine", prefs.levelLine?.toString() ?: "")
            .putBoolean("suggestZoom", prefs.suggestZoom).putBoolean("feedback", prefs.feedback).putBoolean("shutterSound", prefs.shutterSound)
            .putString("enhance", prefs.enhance).putBoolean("location", prefs.location).putString("scene", prefs.scene)
            .putBoolean("haptics", haptics).putBoolean("reduceMotion", reduceMotion)
            .apply()
    }

    fun read(context: Context): Saved {
        val f = file(context)
        val d = CameraPrefs()
        val prefs = CameraPrefs(
            template = f.getString("template", d.template).orEmpty(), orientation = f.getInt("orientation", d.orientation),
            favourites = f.getString("favourites", "").orEmpty().split(',').filter { it.isNotEmpty() },
            shape = f.getString("shape", d.shape) ?: d.shape, flash = f.getString("flash", d.flash) ?: d.flash,
            levelLine = f.getString("levelLine", "")?.toBooleanStrictOrNull(),
            suggestZoom = f.getBoolean("suggestZoom", d.suggestZoom), feedback = f.getBoolean("feedback", d.feedback),
            shutterSound = f.getBoolean("shutterSound", d.shutterSound), enhance = f.getString("enhance", d.enhance) ?: d.enhance,
            // The place switch is read back too, but a locked camera never uses it.
            location = f.getBoolean("location", d.location), scene = f.getString("scene", d.scene).orEmpty(),
        )
        return Saved(prefs, f.getBoolean("haptics", true), f.getBoolean("reduceMotion", false))
    }
}
