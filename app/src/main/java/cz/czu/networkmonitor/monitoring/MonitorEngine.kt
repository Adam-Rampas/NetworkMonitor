package cz.czu.networkmonitor.monitoring

import android.content.Context

class MonitorEngine(context: Context) {

    private val perimeterDetector = NetworkPerimeterDetector(context)

    suspend fun check(target: MonitorTarget): MonitorResult {

        val perimeter = perimeterDetector.detect()

        val checker: NetworkChecker = when (target.type) {
            MonitorTargetType.PING -> PingChecker()
            MonitorTargetType.HTTP -> HttpChecker()
            MonitorTargetType.DNS -> DnsChecker()
        }

        val result = checker.checkNetwork(target)
        return result.copy(networkPerimeter = perimeter)
    }
}