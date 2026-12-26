package dev.orikami.atoll

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable

class AppEntry(
    val pkg: String,
    val label: String,
    val system: Boolean,
    val banner: Drawable?,
    val icon: Drawable?,
    private val component: ComponentName,
    private val category: String,
) {
    fun launchIntent(): Intent = Intent(Intent.ACTION_MAIN)
        .addCategory(category)
        .setComponent(component)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
}

object Apps {
    /** Applis lançables : d'abord celles prévues pour la télé, puis les autres. Une entrée par paquet. */
    fun load(ctx: Context): List<AppEntry> {
        val pm = ctx.packageManager
        val out = LinkedHashMap<String, AppEntry>()
        val categories = listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER)
        for ((pass, category) in categories.withIndex()) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(category)
            val found: List<ResolveInfo> = try {
                pm.queryIntentActivities(query, 0)
            } catch (e: RuntimeException) {
                emptyList()
            }
            for (ri in found) {
                val ai = ri.activityInfo ?: continue
                val pkg = ai.packageName
                if (pkg == ctx.packageName || out.containsKey(pkg)) continue
                val app = ai.applicationInfo
                val system = (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                // Second passage : applis de téléphone installées à la main. Les composants système
                // sans entrée « télé » ne sont pas faits pour être affichés.
                if (pass > 0 && system) continue
                val activityLabel = try {
                    ri.loadLabel(pm)?.toString()
                } catch (e: RuntimeException) {
                    null
                }
                val appLabel = try {
                    app.loadLabel(pm)?.toString()
                } catch (e: RuntimeException) {
                    null
                }
                val banner = try {
                    ai.loadBanner(pm) ?: app.loadBanner(pm)
                } catch (e: RuntimeException) {
                    null
                }
                val icon = if (banner != null) null else try {
                    ri.loadIcon(pm)
                } catch (e: RuntimeException) {
                    null
                }
                out[pkg] = AppEntry(
                    pkg = pkg,
                    label = Labels.app(activityLabel, appLabel, pkg, ai.name),
                    system = system,
                    banner = banner,
                    icon = icon,
                    component = ComponentName(pkg, ai.name),
                    category = category,
                )
            }
        }
        return out.values.toList()
    }
}
