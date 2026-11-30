package cz.czu.networkmonitor.monitoring

import cz.czu.networkmonitor.data.local.MonitoringDao
import cz.czu.networkmonitor.data.local.MonitoringRepository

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
    suspend fun runEnabledChecks(): List<MonitorResult> {
        //postupně uložit výsledky
        val results = mutableListOf<MonitorResult>()

        //načteme všechny aktivní kontroly a projdeme je
        for (entry in dao.getEnabledChecks()) {
            val check = entry.check

            //z výsledku kontroly vytvoříme objekt
            val result = engine.check(
                MonitorTarget(
                    id = check.id,
                    address = check.address,
                    type = check.type
                )
            )

            //uložíme výsledek do ROM databáze
            repository.addMeasurement(check, result)
            //přidáme výsledek i do seznamu výsledků aktuálního běhu
            results.add(result)
        }

        //vrátíme seznam výsledků
        return results
    }
}