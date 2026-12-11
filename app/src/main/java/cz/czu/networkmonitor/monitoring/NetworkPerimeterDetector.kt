package cz.czu.networkmonitor.monitoring

import android.content.Context
import android.net.ConnectivityManager
import java.net.InetAddress

class NetworkPerimeterDetector(context: Context) {
    private val connectivityManager = context.applicationContext
        .getSystemService((Context.CONNECTIVITY_SERVICE)) as ConnectivityManager

    /**
     * Detekuje, zda je zařízení připojeno k interní nebo externí síti.
     * @return NetworkPerimeter.INTERNAL pokud je zařízení připojeno k interní síti,
     *         NetworkPerimeter.EXTERNAL pokud je zařízení připojeno k externí síti,
     *         NetworkPerimeter.UNKNOWN pokud nelze určit.
     */
    fun detect() : NetworkPerimeter{
        val activeNetwork = connectivityManager.activeNetwork
            ?: return NetworkPerimeter.UNKNOWN // Pokud není aktivní síť, vrátíme UNKNOWN

        val linkProperties = connectivityManager.getLinkProperties(activeNetwork)
            ?: return NetworkPerimeter.UNKNOWN // Pokud nejsou k dispozici vlastnosti sítě, vrátíme UNKNOWN

        val addresses = linkProperties.linkAddresses.map { it.address }
            .filterNot { it.isLoopbackAddress || it.isLinkLocalAddress }

        //pokud neni adresa, vratime UNKNOWN
        if(addresses.isEmpty()){
            return NetworkPerimeter.UNKNOWN
        }

        //pokud je alespon jedna adresa z interni site, vratime INTERNAL
        if(addresses.any { isInZCUPerimeter(it) }) {
            return NetworkPerimeter.INTERNAL
        }

        // Absence známé interní adresy sama o sobě nepotvrzuje externí připojení.
        return NetworkPerimeter.UNKNOWN
    }

    /**
     * Kontroluje, zda je zadaná adresa v interní síti ZČU.
     * @param address InetAddress, kterou chceme ověřit.
     * @return true pokud je adresa v interní síti ZČU, jinak false.
     */
    private fun isInZCUPerimeter(address: InetAddress): Boolean {
        val ipAddress = address.hostAddress?.lowercase() ?: return false

        // Kontrola, zda je adresa v rozsahu interni site ZCU
        if(ipAddress.startsWith("147.228.")) {
            return true
        }
        //kontrola pro IPv6 adresy ZCU
        if(ipAddress.startsWith("2001:718:1801:")){
            return true
        }
        return false
    }
}