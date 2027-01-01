package io.hibihako.app.platform.shortcut

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.util.Log
import io.hibihako.app.MainActivity
import io.hibihako.app.R

internal data class ShortcutState(val name: String? = null, val supported: Boolean = false)

internal class AppShortcut(private val context: Context) {
    private val manager = context.getSystemService(ShortcutManager::class.java)
    private val id = "hibihako-home"

    fun state(): ShortcutState = try {
        val pinned = manager?.pinnedShortcuts?.firstOrNull { it.id == id }
        ShortcutState(pinned?.shortLabel?.toString(), pinned != null || manager?.isRequestPinShortcutSupported == true)
    } catch (error: RuntimeException) {
        Log.w("Hibihako", "Could not query desktop shortcut", error)
        ShortcutState()
    }

    // A pin request still needs launcher approval. Never issue another request for an existing shortcut.
    fun save(bitmap: Bitmap?, name: String, previousName: String?, iconChanged: Boolean): Boolean {
        val service = manager ?: return false
        return try {
            val existing = service.pinnedShortcuts.firstOrNull { it.id == id }
            if (previousName != null && existing == null) return false
            val builder = ShortcutInfo.Builder(context, id).setShortLabel(name)
            if (existing != null && !iconChanged && previousName != null && previousName != name) {
                return service.updateShortcuts(listOf(builder.build()))
            }
            val icon = if (bitmap == null) {
                Icon.createWithResource(context, R.mipmap.ic_launcher)
            } else {
                val size = minOf(bitmap.width, service.iconMaxWidth, service.iconMaxHeight).coerceAtLeast(1)
                Icon.createWithBitmap(Bitmap.createScaledBitmap(bitmap, size, size, true))
            }
            val shortcut = builder.setIcon(icon).setIntent(
                Intent.makeMainActivity(ComponentName(context, MainActivity::class.java)),
            ).build()
            if (existing != null) service.updateShortcuts(listOf(shortcut))
            else service.requestPinShortcut(shortcut, null)
        } catch (error: RuntimeException) {
            Log.w("Hibihako", "Could not create or update desktop shortcut", error)
            false
        }
    }
}
