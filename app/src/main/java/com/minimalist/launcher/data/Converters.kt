package com.minimalist.launcher.data

import androidx.room.TypeConverter
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class Converters {
    @TypeConverter
    fun fromString(value: String?): Set<String>? = value?.let { Json.decodeFromString<Set<String>>(it) }

    @TypeConverter
    fun toString(value: Set<String>?): String? = value?.let { Json.encodeToString(it) }

    @TypeConverter
    fun fromStringLong(value: String?): Set<Long>? = value?.let { Json.decodeFromString<Set<Long>>(it) }

    @TypeConverter
    fun toStringLong(value: Set<Long>?): String? = value?.let { Json.encodeToString(it) }
}