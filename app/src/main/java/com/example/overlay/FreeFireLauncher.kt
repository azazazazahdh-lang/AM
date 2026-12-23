package com.example.overlay

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.example.data.FreeFireEdition

data class InstalledFreeFireGames(
    val hasFreeFire: Boolean = false,
    val hasFreeFireMax: Boolean = false,
) {
    fun isInstalled(edition: FreeFireEdition): Boolean = when (edition) {
        FreeFireEdition.FREE_FIRE -> hasFreeFire
        FreeFireEdition.FREE_FIRE_MAX -> hasFreeFireMax
    }

    val hasAny: Boolean get() = hasFreeFire || hasFreeFireMax
}

object FreeFireLauncher {

    fun isInstalled(context: Context, edition: FreeFireEdition): Boolean {
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(edition.packageName) != null
        }.getOrDefault(false)
    }

    fun detectInstalled(context: Context): InstalledFreeFireGames = InstalledFreeFireGames(
        hasFreeFire = isInstalled(context, FreeFireEdition.FREE_FIRE),
        hasFreeFireMax = isInstalled(context, FreeFireEdition.FREE_FIRE_MAX),
    )

    /**
     * Picks the user's preferred edition when installed; otherwise falls back to whichever
     * Free Fire edition is installed on the device. Returns null if neither is installed.
     */
    fun resolveLaunchTarget(
        preferred: FreeFireEdition,
        installed: InstalledFreeFireGames,
    ): FreeFireEdition? {
        if (installed.isInstalled(preferred)) return preferred
        return FreeFireEdition.entries.firstOrNull { installed.isInstalled(it) }
    }

    fun launch(context: Context, edition: FreeFireEdition): Boolean {
        val intent = runCatching {
            context.packageManager.getLaunchIntentForPackage(edition.packageName)
                ?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
        }.getOrNull() ?: return false

        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}
