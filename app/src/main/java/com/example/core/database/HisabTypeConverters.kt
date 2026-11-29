package com.example.core.database

import androidx.room.TypeConverter
import java.util.Date
import java.util.UUID

/**
 * Room type converters for UUID identifiers and Date timestamps.
 * Financial monetary values remain strict Long minor units (e.g. paisa: 1 PKR = 100 paisa).
 */
class HisabTypeConverters {

    @TypeConverter
    fun fromUuid(uuid: UUID?): String? = uuid?.toString()

    @TypeConverter
    fun toUuid(value: String?): UUID? {
        if (value.isNullOrBlank()) return null
        return UUID.fromString(value)
    }

    @TypeConverter
    fun fromDate(date: Date?): Long? = date?.time

    @TypeConverter
    fun toDate(epochMillis: Long?): Date? {
        return epochMillis?.let { Date(it) }
    }
}
