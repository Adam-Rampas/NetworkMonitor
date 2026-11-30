package cz.czu.networkmonitor.data.local

import androidx.room.TypeConverter
import cz.czu.networkmonitor.monitoring.MonitorStatus
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import cz.czu.networkmonitor.monitoring.NetworkPerimeter

class MonitoringConverters {
    @TypeConverter
    fun targetTypeFromString(value: String): MonitorTargetType =
        MonitorTargetType.valueOf(value)

    @TypeConverter
    fun targetTypeToString(value: MonitorTargetType): String =
        value.name

    @TypeConverter
    fun statusFromString(value: String): MonitorStatus =
        MonitorStatus.valueOf(value)

    @TypeConverter
    fun statusToString(value: MonitorStatus): String =
        value.name

    @TypeConverter
    fun perimeterFromString(value: String): NetworkPerimeter =
        NetworkPerimeter.valueOf(value)

    @TypeConverter
    fun perimeterToString(value: NetworkPerimeter): String =
        value.name
}