package io.hibihako.app.data.preferences

import io.hibihako.app.data.storage.FontFile
import io.hibihako.app.data.storage.FontSelection
import io.hibihako.app.data.storage.fontFileName
import org.json.JSONArray
import org.json.JSONObject

internal data class FontPreset(val id: String, val name: String, val selection: FontSelection)

internal fun List<FontPreset>.encodeFontPresets(): String {
    fun FontFile.encode() = JSONObject().put("id", id).put("name", name)
    val entries = JSONArray()
    for (preset in this) {
        entries.put(
            JSONObject()
                .put("id", preset.id)
                .put("name", preset.name)
                .put("primary", preset.selection.primary?.encode())
                .put("fallback", preset.selection.fallback?.encode())
                .put("bold", preset.selection.bold),
        )
    }
    return entries.toString()
}

// A partial list could cause cleanup to delete fonts still referenced by a preset.
internal fun decodeFontPresets(value: String?): List<FontPreset> {
    if (value == null) return emptyList()
    fun JSONObject.font(key: String): FontFile? {
        if (!has(key)) return null
        val file = getJSONObject(key)
        val id = file.getString("id")
        require(fontFileName.matches(id))
        return FontFile(id, file.getString("name"))
    }
    val entries = JSONArray(value)
    val ids = mutableSetOf<String>()
    return List(entries.length()) { index ->
        val entry = entries.getJSONObject(index)
        val id = entry.getString("id")
        val name = entry.getString("name")
        require(id.isNotBlank() && ids.add(id) && name.isNotBlank())
        val selection = FontSelection(entry.font("primary"), entry.font("fallback"), entry.getBoolean("bold"))
        require(selection.primary != null || selection.fallback == null)
        FontPreset(id, name, selection)
    }
}
