    package cz.czu.networkmonitor.monitoring

    import android.os.SystemClock
    import kotlinx.coroutines.CancellationException
    import kotlinx.coroutines.Dispatchers
    import kotlinx.coroutines.withContext
    import java.io.IOException
    import java.net.InetAddress
    import java.net.UnknownHostException


    class DnsChecker : NetworkChecker {
        /**
         * Kontroluje dostupnost DNS záznamu pro zadanou adresu.
         *
         * @param target MonitorTarget obsahující adresu, kterou chceme ověřit.
         * @return MonitorResult s výsledkem kontroly.
         */
        override suspend fun checkNetwork(target: MonitorTarget): MonitorResult = withContext(Dispatchers.IO){

            val address = target.address.trim() //ziskame adresu a odstranime mezery

            //funkce pro zjednoduseni a vytvoreni vysledku
            fun result(status: MonitorStatus, responseTimeMs: Double? = null, error: String? = null) =
                MonitorResult(
                    targetId = target.id,
                    target = address,
                    status = status,
                    networkPerimeter = NetworkPerimeter.UNKNOWN,
                    responseTimeMs = responseTimeMs,
                    timeStamp = System.currentTimeMillis(),
                    errorMessage = error
                )

            //kontrola platnosti adresy, pokud je adresa prazdna nebo null, vratime chybu
            if(address.isBlank() || address.startsWith("-") || address.any{it.isWhitespace() || it.isISOControl()}){
                return@withContext result(
                    status = MonitorStatus.ERROR,
                    error = "Neplatná adresa: '$address'"
                )
            }
            try {
                val startTime = SystemClock.elapsedRealtimeNanos() //ziskame cas pred DNS dotazem
                val inetAdresses = InetAddress.getAllByName(address) //ziskame adresy pro dany hostname
                val endTime = SystemClock.elapsedRealtimeNanos() //ziskame cas po DNS
                val responseTimeMs = (endTime - startTime) / 1_000_000.0 // převod na milisekundy

                //pokud se podarilo ziskat adresy, vratime vysledek s uspesnym statusem
                if(inetAdresses.isNotEmpty()){
                    return@withContext result(
                        status =  MonitorStatus.AVAILABLE,
                        responseTimeMs = responseTimeMs
                    )
                }
                else {
                    //pokud se nepodarilo ziskat zadne adresy, vratime chybu
                    return@withContext result(
                        status = MonitorStatus.UNAVAILABLE,
                        responseTimeMs = responseTimeMs,
                        error = "DNS záznam nenalezen"
                    )
                }
            }
            //vratime chyby pri vyjimkach
            catch (e: UnknownHostException){
                result(
                    status = MonitorStatus.UNAVAILABLE,
                    error = "DNS záznam nenalezen: ${e.message}"
                )
            }
            catch (e: CancellationException) {
                throw e
            }
            catch (e: Exception){
                result(
                    status = MonitorStatus.ERROR,
                    error = "Chyba při DNS dotazu: ${e.message}"
                )
            }
        }
    }