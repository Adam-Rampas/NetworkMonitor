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

data class MeasurementHistoryRecord(
    @Embedded val measurement: MeasurementEntity,
    val targetId: Long,
    val targetName: String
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

    @Query(
        """
        SELECT mc.*, t.name AS targetName, t.intervalMinutes AS intervalMinutes
        FROM monitor_checks AS mc
        INNER JOIN targets AS t ON t.id = mc.targetId
        WHERE mc.enabled = 1
          AND t.enabled = 1
          AND COALESCE(
              (
                  SELECT MAX(m.timestamp)
                  FROM measurements AS m
                  WHERE m.monitorCheckId = mc.id
              ),
              0
          ) <= :currentTimeMillis - t.intervalMinutes * 60000
        ORDER BY t.id, mc.id
        """
    )
    suspend fun getDueEnabledChecks(currentTimeMillis: Long): List<EnabledMonitorCheck>

    @Query(
        """
        SELECT mc.*
        FROM monitor_checks AS mc
        INNER JOIN targets AS t ON t.id = mc.targetId
        WHERE mc.enabled = 1 AND t.enabled = 1 AND t.id = :targetId
        ORDER BY mc.id
        """
    )
    suspend fun getEnabledChecksForTarget(targetId: Long): List<MonitorCheckEntity>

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

    @Query(
        """
        SELECT m.*
        FROM measurements AS m
        INNER JOIN monitor_checks AS mc ON mc.id = m.monitorCheckId
        WHERE mc.targetId = :targetId
          AND NOT EXISTS (
              SELECT 1
              FROM measurements AS newer
              WHERE newer.monitorCheckId = m.monitorCheckId
                AND (
                    newer.timestamp > m.timestamp
                    OR (newer.timestamp = m.timestamp AND newer.id > m.id)
                )
          )
        ORDER BY m.monitorCheckId
        """
    )
    fun observeLatestMeasurementsForTarget(targetId: Long): Flow<List<MeasurementEntity>>

    @Query(
        """
        SELECT m.*, mc.targetId AS targetId, t.name AS targetName
        FROM measurements AS m
        INNER JOIN monitor_checks AS mc ON mc.id = m.monitorCheckId
        INNER JOIN targets AS t ON t.id = mc.targetId
        WHERE mc.targetId = :targetId
          AND m.timestamp >= :fromTimestamp
        ORDER BY m.timestamp, m.id
        """
    )
    fun observeMeasurementHistoryForTargetSince(
        targetId: Long,
        fromTimestamp: Long
    ): Flow<List<MeasurementHistoryRecord>>
}