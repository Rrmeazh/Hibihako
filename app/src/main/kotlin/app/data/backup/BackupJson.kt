package io.hibihako.app.data.backup

import android.util.JsonReader
import android.util.JsonToken
import java.io.InputStream
import java.io.InputStreamReader
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun <T> InputStream.readJson(read: suspend (JsonReader) -> T): T {
    val input = InputStreamReader(this, Charsets.UTF_8.newDecoder()).buffered()
    return JsonReader(input).use {
        val result = read(it)
        if (it.peek() != JsonToken.END_DOCUMENT) throw InvalidBackupException()
        result
    }
}

internal fun JsonReader.readInt(): Int {
    val value = readInteger()
    if (value !in Int.MIN_VALUE.toLong()..Int.MAX_VALUE.toLong()) throw InvalidBackupException()
    return value.toInt()
}

internal suspend inline fun JsonReader.fields(read: (String) -> Unit) {
    val fields = HashSet<String>()
    beginObject()
    while (hasNext()) {
        currentCoroutineContext().ensureActive()
        val name = nextName()
        if (!fields.add(name)) throw InvalidBackupException()
        read(name)
    }
    endObject()
}

internal suspend inline fun <T> JsonReader.readArray(read: () -> T): List<T> = buildList {
    beginArray()
    while (hasNext()) {
        currentCoroutineContext().ensureActive()
        add(read())
    }
    endArray()
}

internal inline fun <T> JsonReader.readOptional(read: () -> T): T? {
    if (peek() != JsonToken.NULL) return read()
    nextNull()
    return null
}

internal fun JsonReader.readText(): String {
    if (peek() != JsonToken.STRING) throw InvalidBackupException()
    return nextString()
}

internal fun JsonReader.readName(): String = readText().also {
    if (it.isBlank()) throw InvalidBackupException()
}

internal fun JsonReader.readInteger(): Long {
    if (peek() != JsonToken.NUMBER) throw InvalidBackupException()
    return nextString().toLongOrNull() ?: throw InvalidBackupException()
}

internal fun JsonReader.readId(): Long = readInteger().also {
    if (it !in 1 until Long.MAX_VALUE) throw InvalidBackupException()
}
