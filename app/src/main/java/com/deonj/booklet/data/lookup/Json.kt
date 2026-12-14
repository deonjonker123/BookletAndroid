package com.deonj.booklet.data.lookup

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

internal val EmptyJson = JSONObject()

internal fun Any?.asObject(): JSONObject = this as? JSONObject ?: EmptyJson

internal fun Any?.asArray(): List<Any?> {
    val array = this as? JSONArray ?: return emptyList()
    return List(array.length()) { array.opt(it) }
}

internal fun JSONObject.text(key: String): String? = opt(key) as? String

internal fun toDouble(value: Any?): Double? = when (value) {
    is Number -> value.toDouble()
    is String -> value.trim().toDoubleOrNull()
    else -> null
}

internal fun toInt(value: Any?): Int? = when (value) {
    is Number -> value.toInt()
    is String -> value.trim().toIntOrNull()
    else -> null
}

internal fun idText(value: Any?): String? = when (value) {
    is Number -> value.toLong().toString()
    is String -> value.ifBlank { null }
    else -> null
}

internal fun jsonish(value: Any?): Any? =
    if (value is String) {
        try {
            JSONTokener(value).nextValue()
        } catch (e: JSONException) {
            null
        }
    } else {
        value
    }

internal fun jsonValueEnd(data: String, start: Int): Int {
    var depth = 0
    var inString = false
    var escaped = false
    var i = start
    while (i < data.length) {
        val c = data[i]
        if (inString) {
            when {
                escaped -> escaped = false
                c == '\\' -> escaped = true
                c == '"' -> inString = false
            }
        } else {
            when (c) {
                '"' -> inString = true
                '{', '[' -> depth++
                '}', ']' -> {
                    depth--
                    if (depth == 0) return i + 1
                }
            }
        }
        i++
    }
    return -1
}

internal fun jsonStringEnd(data: String, openQuote: Int): Int {
    var escaped = false
    var i = openQuote + 1
    while (i < data.length) {
        val c = data[i]
        when {
            escaped -> escaped = false
            c == '\\' -> escaped = true
            c == '"' -> return i + 1
        }
        i++
    }
    return -1
}

internal fun parseJsonAt(data: String, start: Int): Any? {
    val end = jsonValueEnd(data, start)
    if (end < 0) return null
    return try {
        JSONTokener(data.substring(start, end)).nextValue()
    } catch (e: JSONException) {
        null
    }
}