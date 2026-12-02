package com.serveasy.ops.data.local.converter

import androidx.room.TypeConverter
import com.serveasy.ops.domain.model.BookingStatus

class Converters {

    @TypeConverter
    fun fromBookingStatus(status: BookingStatus): String = status.name

    @TypeConverter
    fun toBookingStatus(value: String): BookingStatus = BookingStatus.valueOf(value)
}
