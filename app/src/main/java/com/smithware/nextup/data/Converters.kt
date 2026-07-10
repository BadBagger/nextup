package com.smithware.nextup.data

import androidx.room.TypeConverter

class Converters {
    @TypeConverter
    fun mediaTypeToString(value: MediaType): String = value.name

    @TypeConverter
    fun mediaTypeFromString(value: String): MediaType = enumValueOf(value)

    @TypeConverter
    fun statusToString(value: ItemStatus): String = value.name

    @TypeConverter
    fun statusFromString(value: String): ItemStatus = enumValueOf(value)

    @TypeConverter
    fun priorityToString(value: Priority): String = value.name

    @TypeConverter
    fun priorityFromString(value: String): Priority = enumValueOf(value)

    @TypeConverter
    fun progressTypeToString(value: ProgressType): String = value.name

    @TypeConverter
    fun progressTypeFromString(value: String): ProgressType = enumValueOf(value)

    @TypeConverter
    fun recommendationSourceTypeToString(value: RecommendationSourceType): String = value.name

    @TypeConverter
    fun recommendationSourceTypeFromString(value: String): RecommendationSourceType = enumValueOf(value)

    @TypeConverter
    fun noteTypeToString(value: NoteType): String = value.name

    @TypeConverter
    fun noteTypeFromString(value: String): NoteType = enumValueOf(value)

    @TypeConverter
    fun listToString(value: List<String>): String = value.joinToString("|") { it.trim() }

    @TypeConverter
    fun listFromString(value: String): List<String> =
        value.split("|").map { it.trim() }.filter { it.isNotEmpty() }
}
