package cz.czu.networkmonitor.data.local

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

data class EnabledMonitorCheck(
    @Embedded val check: MonitorCheckEntity,
    val targetName: String,
    @ColumnInfo(name = "intervalMinutes")
    val intervalMinutes: Int
)

@Dao
interface MonitoringDao {
    @Insert
    suspend fun insertTarget(target: TargetEntity): Long

    @Insert
    suspend fun insertChecks(checks: List<MonitorCheckEntity>): List<Long>

    @Insert
    suspend fun insertMeasurement(measurement: MeasurementEntity): Long

    @Query("SELECT * FROM targets ORDER BY name")
    fun observeTargets(): Flow<List<TargetEntity>>

    @Query(
        """
        SELECT mc.*, t.name AS targetName, t.intervalMinutes AS intervalMinutes
        FROM monitor_checks AS mc
        INNER JOIN targets AS t ON t.id = mc.targetId
        WHERE mc.enabled = 1 AND t.enabled = 1
        ORDER BY t.id, mc.id
        """
    )
    suspend fun getEnabledChecks(): List<EnabledMonitorCheck>

    @Transaction
    @Query("SELECT * FROM targets WHERE enabled = 1 ORDER BY name")
    fun observeTargetsWithChecks(): Flow<List<TargetWithChecks>>

    @Transaction
    @Query("SELECT * FROM targets WHERE id = :targetId")
    fun observeTargetWithChecks(targetId: Long): Flow<TargetWithChecks?>

    @Query(
        """
        SELECT * FROM measurements
        WHERE monitorCheckId = :checkId
        ORDER BY timestamp DESC
        LIMIT :limit
        """
    )
    fun observeMeasurements(
        checkId: Long,
        limit: Int
    ): Flow<List<MeasurementEntity>>
}