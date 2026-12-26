package dev.orikami.atoll

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File
import java.io.IOException

/** La vidéo à reprendre, gardée dans deux petits fichiers privés. Elle ne quitte pas la télé. */
object ResumeStore {

    /** Prévenu après chaque changement, sur le fil qui l'a fait. */
    @Volatile
    var onChange: (() -> Unit)? = null

    private fun data(ctx: Context) = File(ctx.filesDir, "reprise.json")
    private fun image(ctx: Context) = File(ctx.filesDir, "reprise.jpg")

    fun save(ctx: Context, video: ResumeVideo, jpeg: ByteArray?): Boolean {
        val saved = synchronized(this) {
            try {
                // L'ancienne image part d'abord : jamais la vignette d'une vidéo sous le titre d'une autre.
                image(ctx).delete()
                data(ctx).writeText(video.toJson())
                if (jpeg != null && jpeg.size <= ResumeVideo.MAX_IMAGE) image(ctx).writeBytes(jpeg)
                true
            } catch (e: IOException) {
                false
            }
        }
        onChange?.invoke()
        return saved
    }

    fun clear(ctx: Context) {
        val had = synchronized(this) {
            image(ctx).delete()
            data(ctx).delete()
        }
        if (had) onChange?.invoke()
    }

    /** Lit la vidéo et sa vignette. À appeler hors du fil de l'écran. */
    fun load(ctx: Context): ResumeVideo? = synchronized(this) {
        val json = try {
            data(ctx).takeIf { it.exists() }?.readText()
        } catch (e: IOException) {
            null
        } ?: return null
        ResumeVideo.fromJson(json, System.currentTimeMillis())?.copy(art = picture(image(ctx)))
    }

    /** La vignette, réduite si elle est plus grande que prévu. */
    private fun picture(file: File): Bitmap? {
        if (!file.exists()) return null
        val size = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, size)
        if (size.outWidth <= 0 || size.outHeight <= 0) return null
        var step = 1
        while (size.outWidth / step > 640 || size.outHeight / step > 640) step *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = step })
    }
}
