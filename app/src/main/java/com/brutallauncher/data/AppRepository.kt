package com.brutallauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Locale

class AppRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadInstalledApps(): List<AppInfo> {
        val pm = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                launcherIntent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(launcherIntent, 0)
        }

        val selfPackage = context.packageName
        val seenPackages = HashSet<String>(resolveInfos.size)
        val apps = ArrayList<AppInfo>(resolveInfos.size)

        for (info in resolveInfos) {
            val activityInfo = info.activityInfo ?: continue
            val pkg = activityInfo.packageName ?: continue
            if (pkg == selfPackage || !seenPackages.add(pkg)) continue

            val rawLabel = info.loadLabel(pm)?.toString()?.trim().orEmpty()
            val label = rawLabel.ifEmpty { pkg }
            val firstChar = label.firstOrNull()?.uppercaseChar() ?: '#'
            val section = if (firstChar in 'A'..'Z') firstChar else '#'

            apps.add(
                AppInfo(
                    label = label,
                    packageName = pkg,
                    activityName = activityInfo.name,
                    sectionLetter = section
                )
            )
        }

        return apps.sortedWith(
            compareBy<AppInfo> { it.sectionLetter == '#' }
                .thenBy { it.label.lowercase(Locale.getDefault()) }
        )
    }

    fun getHiddenPackages(): Set<String> {
        return prefs.getStringSet(KEY_HIDDEN_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    fun hidePackage(packageName: String): Set<String> {
        val updated = getHiddenPackages() + packageName
        prefs.edit().putStringSet(KEY_HIDDEN_PACKAGES, updated).apply()
        return updated
    }

    fun unhidePackage(packageName: String): Set<String> {
        val updated = getHiddenPackages() - packageName
        prefs.edit().putStringSet(KEY_HIDDEN_PACKAGES, updated).apply()
        return updated
    }

    private companion object {
        const val PREFS_NAME = "brutal_launcher_prefs"
        const val KEY_HIDDEN_PACKAGES = "hidden_packages"
    }
}
