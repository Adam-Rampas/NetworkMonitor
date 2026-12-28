package cz.czu.networkmonitor.data.local

import androidx.room.withTransaction
import cz.czu.networkmonitor.monitoring.MonitorResult
import kotlinx.coroutines.flow.Flow

class MonitoringRepository(
    private val database: MonitoringDatabase
) {
    private val dao = database.monitoringDao()

    fun observeTargetsWithChecks(): Flow<List<TargetWithChecks>> =
        dao.observeTargetsWithChecks()

    fun observeTargets(): Flow<List<TargetEntity>> =
        dao.observeTargets()

    fun observeTargetWithChecks(targetId: Long): Flow<TargetWithChecks?> =
        dao.observeTargetWithChecks(targetId)

    fun observeLatestMeasurementsForTarget(targetId: Long): Flow<List<MeasurementEntity>> =
        dao.observeLatestMeasurementsForTarget(targetId)

    fun observeMeasurementHistoryForTargetSince(
        targetId: Long,
        fromTimestamp: Long
    ): Flow<List<MeasurementHistoryRecord>> =
        dao.observeMeasurementHistoryForTargetSince(targetId, fromTimestamp)

    /**
     * přidá výsledek kontroly do databáze
     */
    suspend fun addTarget(
        target: TargetEntity,
        checks: List<MonitorCheckEntity>
    ): Long {

        //získáme si čisté jméno
        val cleanName = target.name.trim()

        //provedeme kontrolu, zda jméno není prázdné
        require(cleanName.isNotEmpty()) {
            "Název cíle nesmí být prázdný."
        }

        //provedeme kontrolu, zda jméno neobsahuje nepovolené znaky
        require(target.intervalMinutes > 0) {
            "Interval musí být větší než nula."
        }

        //provedeme kontrolu pro cíl
        require(checks.isNotEmpty()) {
            "Cíl musí mít alespoň jednu kontrolu."
        }
        //provedeme kontrolu pro cílovou adresu
        require(checks.all { it.address.isNotBlank() }) {
            "Adresa kontroly nesmí být prázdná."
        }

        //provedeme kontrolu, zda všechny kontroly mají stejný typ
        require(
            checks.map { it.type }.distinct().size == checks.size
        ) {
            "Každý typ kontroly může být použit pouze jednou."
        }

        return database.withTransaction {
            //práce s databází v rámci transakce
            val dao = database.monitoringDao()

            //vytvoříme záznam a získáme jeho ID
            val targetId = dao.insertTarget(
                target.copy(
                    id = 0,
                    name = cleanName
                )
            )

            //přiřadíme ID cíle ke všem kontrolám
            val cleanChecks = checks.map { check ->
                check.copy(
                    id = 0,
                    targetId = targetId,
                    address = check.address.trim()
                )
            }

            //vložíme všechny kontroly do databáze
            dao.insertChecks(cleanChecks)

            targetId
        }
    }

    /**
     * přidá výsledek kontroly do databáze
     */
    suspend fun addMeasurement(check: MonitorCheckEntity, result: MonitorResult): Long{
        require(check.id > 0) {
            "Kontrola musí být již uložena v databázi."
        }

        require(result.targetId == null || result.targetId == check.id) {
            "ID cíle výsledku neodpovídá ID cíle kontroly."
        }

        return database.monitoringDao().insertMeasurement(
            MeasurementEntity(
                monitorCheckId = check.id,
                type = check.type,
                address = result.target,
                status = result.status,
                responseTimeMs = result.responseTimeMs,
                networkPerimeter = result.networkPerimeter,
                timestamp = result.timeStamp,
                errorMessage = result.errorMessage
            )
        )

    }
}