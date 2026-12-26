package dev.orikami.atoll

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Build

class SourceEntry(val label: String, val icon: Int, val connected: Boolean, val intents: List<Intent>)

object Inputs {
    private const val PHILIPS_TV = "org.droidtv.playtv"
    private val PHILIPS_SOURCES = ComponentName("org.droidtv.channels", "org.droidtv.channels.sources.SourcesDrawerActivity")

    /** Télévision puis les prises HDMI, telles que la télé les déclare. Liste vide si la télé n'en expose pas. */
    fun load(ctx: Context): List<SourceEntry> {
        val tim = ctx.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
        val infos: List<TvInputInfo> = try {
            tim.tvInputList ?: emptyList()
        } catch (e: RuntimeException) {
            emptyList()
        }
        if (infos.isEmpty()) return emptyList()

        val out = ArrayList<SourceEntry>()
        val pm = ctx.packageManager

        if (infos.any { it.type == TvInputInfo.TYPE_TUNER }) {
            val intents = ArrayList<Intent>()
            intents += Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            pm.getLeanbackLaunchIntentForPackage(PHILIPS_TV)?.let { intents += it }
            out += SourceEntry(ctx.getString(R.string.television), R.drawable.ic_tv, true, intents)
        }

        val hdmi = ArrayList<SourceEntry>()
        for (info in infos) {
            if (!info.isPassthroughInput || info.type != TvInputInfo.TYPE_HDMI) continue
            if (Build.VERSION.SDK_INT >= 24 && info.isHidden(ctx)) continue
            val custom = if (Build.VERSION.SDK_INT >= 24) info.loadCustomLabel(ctx) else null
            val label = Labels.source(info.loadLabel(ctx)?.toString(), custom?.toString()) ?: continue
            val connected = try {
                tim.getInputState(info.id) != TvInputManager.INPUT_STATE_DISCONNECTED
            } catch (e: RuntimeException) {
                true
            }
            val view = Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(info.id))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            hdmi += SourceEntry(label, R.drawable.ic_hdmi, connected, listOf(view))
        }
        hdmi.sortBy { it.label.lowercase() }
        out += hdmi

        val all = Intent().setComponent(PHILIPS_SOURCES).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val drawer = pm.resolveActivity(all, 0)?.activityInfo
        if (drawer != null && drawer.exported) {
            out += SourceEntry(ctx.getString(R.string.all_sources), R.drawable.ic_tune, true, listOf(all))
        }
        return out
    }
}
