package io.hibihako.app.data.backup

import android.util.JsonReader
import android.util.JsonWriter
import io.hibihako.app.data.history.HistoryLanguage
import io.hibihako.app.data.history.HistorySource
import io.hibihako.app.data.preferences.ArrowDirection
import io.hibihako.app.data.preferences.EventOrder
import io.hibihako.app.data.preferences.FontPreset
import io.hibihako.app.data.preferences.HomeView
import io.hibihako.app.data.preferences.SavedFonts
import io.hibihako.app.data.preferences.SavedSettings
import io.hibihako.app.data.preferences.ThemeColorSource
import io.hibihako.app.data.preferences.ThemeMode
import io.hibihako.app.data.preferences.exportResolutions
import io.hibihako.app.data.storage.FontFile
import io.hibihako.app.data.storage.FontSelection
import io.hibihako.app.data.storage.fontFileName

internal data class BackupManifest(val sections: Set<BackupSection>, val customIcon: Boolean)

internal suspend fun BackupManifest.writeTo(archive: BackupArchive) = archive.json(manifestEntry) { writer ->
    writer.name("format").value(backupFormat)
    writer.name("version").value(backupVersion)
    writer.name("sections").beginArray()
    sections.forEach { writer.value(it.key) }
    writer.endArray()
    if (BackupSection.Icon in sections) writer.name("customIcon").value(customIcon)
}

internal suspend fun readManifest(reader: JsonReader): BackupManifest {
    var format: String? = null
    var version: Int? = null
    var customIcon: Boolean? = null
    val sections = mutableSetOf<BackupSection>()
    reader.fields { key ->
        when (key) {
            "format" -> format = reader.readText()
            "version" -> version = reader.readInt()
            "customIcon" -> customIcon = reader.nextBoolean()
            "sections" -> reader.readArray {
                val name = reader.readText()
                val section = BackupSection.entries.find { it.key == name } ?: throw InvalidBackupException()
                if (!sections.add(section)) throw InvalidBackupException()
            }
            else -> reader.skipValue()
        }
    }
    if (format != backupFormat || version != backupVersion || sections.isEmpty() ||
        (BackupSection.Icon in sections) != (customIcon != null)
    ) throw InvalidBackupException()
    return BackupManifest(sections, customIcon == true)
}

internal suspend fun SavedSettings.writeTo(archive: BackupArchive) = archive.json(settingsEntry) { writer ->
    writer.name("themeMode").value(appearance.mode.name)
    writer.name("themeColor").value(appearance.colorSource.name)
    writer.name("customColor").value(appearance.customColor)
    writer.name("homeTitle").value(appearance.homeTitle)
    writer.name("futureArrow").value(appearance.futureArrow.name)
    writer.name("convertChinese").value(appearance.convertChinese)
    writer.name("homeView").value(view.name)
    writer.name("eventOrder").value(order.name)
    writer.name("roundedCountdown").value(style.roundedCountdown)
    writer.name("showTag").value(style.showTag)
    writer.name("showBrand").value(style.showBrand)
    writer.name("exportResolution").value(resolution)
    writer.name("historySources").beginObject()
    history.forEach { (language, source) -> writer.name(language.code).value(source.storageKey) }
    writer.endObject()
}

internal suspend fun readSettings(reader: JsonReader): SavedSettings {
    var settings = SavedSettings()
    var appearance = settings.appearance
    var style = settings.style
    val history = mutableMapOf<HistoryLanguage, HistorySource>()
    reader.fields { key ->
        when (key) {
            "themeMode" -> appearance = appearance.copy(mode = ThemeMode.valueOf(reader.readText()))
            "themeColor" -> appearance = appearance.copy(colorSource = ThemeColorSource.valueOf(reader.readText()))
            "customColor" -> appearance = appearance.copy(customColor = reader.readInt())
            "homeTitle" -> appearance = appearance.copy(homeTitle = reader.readOptional { reader.readName() })
            "futureArrow" -> appearance = appearance.copy(futureArrow = ArrowDirection.valueOf(reader.readText()))
            "convertChinese" -> appearance = appearance.copy(convertChinese = reader.nextBoolean())
            "homeView" -> settings = settings.copy(view = HomeView.valueOf(reader.readText()))
            "eventOrder" -> settings = settings.copy(order = EventOrder.valueOf(reader.readText()))
            "roundedCountdown" -> style = style.copy(roundedCountdown = reader.nextBoolean())
            "showTag" -> style = style.copy(showTag = reader.nextBoolean())
            "showBrand" -> style = style.copy(showBrand = reader.nextBoolean())
            "exportResolution" -> settings = settings.copy(resolution = reader.readInt())
            "historySources" -> reader.fields { code ->
                val language = HistoryLanguage.entries.find { it.code == code }
                if (language == null) reader.skipValue() else {
                    val source = reader.readText()
                    history[language] = language.sources.find { it.storageKey == source } ?: throw InvalidBackupException()
                }
            }
            else -> reader.skipValue()
        }
    }
    if (settings.resolution !in exportResolutions) throw InvalidBackupException()
    return settings.copy(appearance = appearance, style = style, history = history)
}

internal suspend fun SavedFonts.writeTo(archive: BackupArchive) = archive.json(fontsEntry) { writer ->
    writer.name("current").writeSelection(current)
    writer.name("presets").beginArray()
    presets.forEach { preset ->
        writer.beginObject()
        writer.name("id").value(preset.id)
        writer.name("name").value(preset.name)
        writer.name("selection").writeSelection(preset.selection)
        writer.endObject()
    }
    writer.endArray()
}

private fun JsonWriter.writeSelection(selection: FontSelection) {
    fun font(key: String, ref: FontFile?) {
        if (ref == null) return
        name(key).beginObject()
        name("id").value(ref.id)
        name("name").value(ref.name)
        endObject()
    }
    beginObject()
    font("primary", selection.primary)
    font("fallback", selection.fallback)
    name("bold").value(selection.bold)
    endObject()
}

internal suspend fun readFonts(reader: JsonReader): SavedFonts {
    var current: FontSelection? = null
    var presets: List<FontPreset>? = null
    reader.fields { key ->
        when (key) {
            "current" -> current = reader.readSelection()
            "presets" -> presets = reader.readArray { reader.readPreset() }
            else -> reader.skipValue()
        }
    }
    val list = presets ?: throw InvalidBackupException()
    if (list.distinctBy { it.id }.size != list.size || list.distinctBy { it.name }.size != list.size) {
        throw InvalidBackupException()
    }
    return SavedFonts(current ?: throw InvalidBackupException(), list)
}

private suspend fun JsonReader.readPreset(): FontPreset {
    var id: String? = null
    var name: String? = null
    var selection: FontSelection? = null
    fields {
        when (it) {
            "id" -> id = readName()
            "name" -> name = readName()
            "selection" -> selection = readSelection()
            else -> skipValue()
        }
    }
    return FontPreset(
        id ?: throw InvalidBackupException(),
        name ?: throw InvalidBackupException(),
        selection ?: throw InvalidBackupException(),
    )
}

private suspend fun JsonReader.readSelection(): FontSelection {
    var selection = FontSelection()
    fields {
        when (it) {
            "primary" -> selection = selection.copy(primary = readFont())
            "fallback" -> selection = selection.copy(fallback = readFont())
            "bold" -> selection = selection.copy(bold = nextBoolean())
            else -> skipValue()
        }
    }
    if (selection.primary == null && selection.fallback != null) throw InvalidBackupException()
    return selection
}

private suspend fun JsonReader.readFont(): FontFile {
    var id: String? = null
    var name: String? = null
    fields {
        when (it) {
            "id" -> id = readName()
            "name" -> name = readName()
            else -> skipValue()
        }
    }
    return FontFile(id?.takeIf(fontFileName::matches) ?: throw InvalidBackupException(), name ?: throw InvalidBackupException())
}
