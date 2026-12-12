package cz.czu.networkmonitor.data.local

import androidx.room.Embedded
import androidx.room.Relation

data class TargetWithChecks(
    @Embedded val target: TargetEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "targetId"
    )
    val checks: List<MonitorCheckEntity>
)
