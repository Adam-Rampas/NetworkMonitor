package cz.czu.networkmonitor.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import cz.czu.networkmonitor.monitoring.MonitorStatus
import cz.czu.networkmonitor.monitoring.MonitorTargetType
import cz.czu.networkmonitor.monitoring.NetworkPerimeter

@Entity(tableName = "targets")
data class TargetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val name: String,
    val intervalMinutes: Int = 15,
    val enabled: Boolean = true
)

@Entity(
    tableName = "monitor_checks",
    foreignKeys = [
        ForeignKey(
            entity = TargetEntity::class,
            parentColumns = ["id"],
            childColumns = ["targetId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(value = ["targetId"])
    ]
)
data class MonitorCheckEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val targetId: Long,
    val type: MonitorTargetType,
    val address: String,
    val enabled: Boolean = true
)

@Entity(
    tableName = "measurements",
    foreignKeys = [
        ForeignKey(
            entity = MonitorCheckEntity::class,
            parentColumns = ["id"],
            childColumns = ["monitorCheckId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(value = ["monitorCheckId", "timestamp"])
    ]
)
data class MeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    val monitorCheckId: Long,

    // Kopie údajů kontroly platných při měření; historie tak zůstane srozumitelná po úpravě adresy.
    val type: MonitorTargetType,
    val address: String,

    val status: MonitorStatus,
    val networkPerimeter: NetworkPerimeter,
    val responseTimeMs: Double?,
    val timestamp: Long,
    val errorMessage: String?
)