package com.ishtahsoft.groovelab.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.ishtahsoft.groovelab.dance.DanceStyle

/**
 * AI-generated photos of each country's teacher (invented people, not real persons), bundled in
 * assets/teachers/<region>.jpg. A country can have a second teacher for the classical styles
 * (<region>-classical.jpg). Videos follow the same split: assets/moves/<region>-classical/.
 */
object TeacherPhotos {
    val CLASSICAL = setOf(DanceStyle.BHARATANATYAM, DanceStyle.KUCHIPUDI, DanceStyle.KATHAK)
    private val cache = mutableMapOf<String, Bitmap?>()

    /** Asset folders to search for this style's teacher, most specific first. */
    fun regions(style: DanceStyle?): List<String> {
        val r = Coach.persona.region
        return if (style in CLASSICAL) listOf("$r-classical", r) else listOf(r)
    }

    /** The teacher's photo for a move's key pose: assets/poses/<region>/<moveId>.jpg. */
    fun pose(context: Context, moveId: String, style: DanceStyle?): Bitmap? {
        for (r in regions(style)) {
            val path = "poses/$r/$moveId.jpg"
            val bmp = cache.getOrPut(path) {
                runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull()
            }
            if (bmp != null) return bmp
        }
        return null
    }

    /**
     * Flipbook frames for a move: assets/poses/<region>/<moveId>@<k>.jpg shows key pose k. Missing
     * frames use the move's main photo. Null when the move has no extra frames at all.
     */
    fun frames(context: Context, moveId: String, style: DanceStyle?, count: Int): List<Bitmap?>? {
        val base = pose(context, moveId, style)
        var any = false
        val list = (0 until count).map { k ->
            var found: Bitmap? = null
            for (r in regions(style)) {
                val path = "poses/$r/$moveId@$k.jpg"
                found = cache.getOrPut(path) {
                    runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull()
                }
                if (found != null) break
            }
            if (found != null) any = true
            found ?: base
        }
        return if (any) list else null
    }

    fun photo(context: Context, style: DanceStyle?): Bitmap? {
        for (r in regions(style)) {
            val path = "teachers/$r.jpg"
            val bmp = cache.getOrPut(path) {
                runCatching { context.assets.open(path).use { BitmapFactory.decodeStream(it) } }.getOrNull()
            }
            if (bmp != null) return bmp
        }
        return null
    }
}
