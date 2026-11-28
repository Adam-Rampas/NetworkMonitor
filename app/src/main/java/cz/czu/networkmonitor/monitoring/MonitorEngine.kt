package cz.czu.networkmonitor.monitoring

import android.content.Context

class MonitorEngine(context: Context) {

    private val perimeterDetector = NetworkPerimeterDetector(context)

    suspend fun check(target: MonitorTarget): MonitorResult {

        val checker: NetworkChecker

        checker = when (target.type) {
            MonitorTargetType.PING -> {
                PingChecker()
            }

            MonitorTargetType.HTTP -> {
                HttpChecker()
            }

            MonitorTargetType.DNS -> {
                DnsChecker()
            }
        }

        val result = checker.checkNetwork(target)

        val perimeter = perimeterDetector.detect()

        return result.copy(
            networkPerimeter = perimeter
        )
    }
}