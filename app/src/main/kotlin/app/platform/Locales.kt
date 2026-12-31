package io.hibihako.app.platform

import java.util.Locale

internal val Locale.usesTraditionalChinese: Boolean
    get() = language == "zh" && (script == "Hant" || (script.isEmpty() && country in setOf("TW", "HK", "MO")))
