package io.hibihako.app.ui.components.controls

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import io.hibihako.app.platform.shortcut.AppShortcut
import io.hibihako.app.platform.shortcut.ShortcutState
import io.hibihako.app.ui.layout.appIconBitmapSizePx
import io.hibihako.app.ui.layout.appIconCornerPercent

internal val LocalAppIcon = staticCompositionLocalOf<Bitmap?> { null }

@Composable
internal fun AppIcon(modifier: Modifier = Modifier, custom: Bitmap? = LocalAppIcon.current) {
    val context = LocalContext.current
    val icon = remember(context, custom) {
        val bitmap = custom ?: context.applicationInfo.loadIcon(context.packageManager)
            .toBitmap(appIconBitmapSizePx, appIconBitmapSizePx)
        bitmap.asImageBitmap()
    }
    Image(icon, contentDescription = null, modifier = modifier.clip(RoundedCornerShape(appIconCornerPercent)))
}

@Composable
internal fun rememberShortcutState(): ShortcutState {
    val context = LocalContext.current
    val shortcut = remember(context) { AppShortcut(context) }
    var status by remember(shortcut) { mutableStateOf(shortcut.state()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { status = shortcut.state() }
    return status
}
