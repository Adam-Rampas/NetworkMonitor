package cz.czu.networkmonitor.monitoring

import cz.czu.networkmonitor.data.local.MonitoringDao
import cz.czu.networkmonitor.data.local.MonitoringRepository
import cz.czu.networkmonitor.data.local.MonitorCheckEntity
import kotlinx.coroutines.CancellationException

/**
 * třída, která spouští všechny povolené kontroly a ukládá výsledky do databáze
 */
class MonitoringRunner(
    private val dao: MonitoringDao,
    private val repository: MonitoringRepository,
    private val engine: MonitorEngine
) {

    /**
     * spustí všechny povolené kontroly a uloží výsledky do databáze
     */
    suspend fun runEnabledChecks(): List<MonitorResult> =
        runChecks(dao.getEnabledChecks().map { it.check })

    /**
     * Spustí kontroly, kterým podle posledního měření uplynul interval cíle.
     */
    suspend fun runDueChecks(currentTimeMillis: Long = System.currentTimeMillis()): List<MonitorResult> =
        runChecks(dao.getDueEnabledChecks(currentTimeMillis).map { it.check })

    /**
     * Spustí povolené kontroly jednoho cíle bez čekání na jeho interval.
     */
    suspend fun runChecksForTarget(targetId: Long): List<MonitorResult> =
        runChecks(dao.getEnabledChecksForTarget(targetId))

    private suspend fun runChecks(checks: List<MonitorCheckEntity>): List<MonitorResult> {
        //postupně uložit výsledky
        val results = mutableListOf<MonitorResult>()

        //projdeme aktivní kontroly
        for (check in checks) {
            //z výsledku kontroly vytvoříme objekt
            val result = try {
                engine.check(
                    MonitorTarget(
                        id = check.id,
                        address = check.address,
                        type = check.type
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                MonitorResult(
                    targetId = check.id,
                    target = check.address,
                    status = MonitorStatus.ERROR,
                    networkPerimeter = NetworkPerimeter.UNKNOWN,
                    responseTimeMs = null,
                    timeStamp = System.currentTimeMillis(),
                    errorMessage = "Kontrolu se nepodařilo provést: " + (e.message ?: e.javaClass.simpleName)
                )
            }

            //uložíme výsledek do ROM databáze
            repository.addMeasurement(check, result)
            //přidáme výsledek i do seznamu výsledků aktuálního běhu
            results.add(result)
        }

        //vrátíme seznam výsledků
        return results
    }
}