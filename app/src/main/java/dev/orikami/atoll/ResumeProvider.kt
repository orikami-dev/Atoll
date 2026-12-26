package dev.orikami.atoll

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle

/**
 * La porte par laquelle Cirrus annonce la vidéo quittée en cours de route. Elle ne sert qu'à
 * déposer : rien ne peut y être lu. Seul Cirrus, reconnu à son certificat, est accepté.
 *
 * « video » : id, titre, chaine, position, duree, heure (ms) et image (JPEG, 40 Ko au plus).
 * « effacer » : la vidéo est finie ou l'historique vidé.
 */
class ResumeProvider : ContentProvider() {

    override fun onCreate() = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val ctx = context ?: return answer(false)
        if (!fromCirrus()) throw SecurityException("Réservé à Cirrus")
        return when (method) {
            "video" -> answer(extras != null && Store(ctx).resumeShown && receive(extras))
            "effacer" -> {
                ResumeStore.clear(ctx)
                answer(true)
            }
            else -> answer(false)
        }
    }

    private fun receive(extras: Bundle): Boolean {
        val video = ResumeVideo.of(
            id = extras.getString("id"),
            title = extras.getString("titre"),
            channel = extras.getString("chaine"),
            position = extras.getLong("position"),
            duration = extras.getLong("duree"),
            leftAt = extras.getLong("heure"),
            now = System.currentTimeMillis(),
        ) ?: return false
        return ResumeStore.save(context!!, video, extras.getByteArray("image"))
    }

    /** L'appelant est reconnu par son identité système, pas par le nom qu'il annonce (adb n'en donne aucun). */
    private fun fromCirrus(): Boolean {
        if (Build.VERSION.SDK_INT < 28) return false
        val pm = context!!.packageManager
        val callers = pm.getPackagesForUid(Binder.getCallingUid()) ?: return false
        return PACKAGE in callers && pm.hasSigningCertificate(PACKAGE, CERTIFICATE, PackageManager.CERT_INPUT_SHA256)
    }

    private fun answer(ok: Boolean) = Bundle().apply { putBoolean("ok", ok) }

    override fun query(uri: Uri, projection: Array<String>?, selection: String?, args: Array<String>?, sort: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, args: Array<String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<String>?): Int = 0

    companion object {
        const val PACKAGE = "dev.orikami.cirrus"
        private const val CERTIFICATE_HEX = "7c64b28cb575ffb3c6cb9adc63f902f75f33d511c33fa58d8390c98c5321858f"
        private val CERTIFICATE = CERTIFICATE_HEX.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }
}
