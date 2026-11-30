package cz.czu.networkmonitor.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters


/**
 * Databáze pro ukládání cílů, kontrol a měření
 */
@Database(
    entities = [
        TargetEntity::class,
        MonitorCheckEntity::class,
        MeasurementEntity::class
    ],
    version = 1,
    exportSchema = false
)
/**
 * Třída reprezentující databázi pro monitorování sítě.
 * Obsahuje entity pro cíle, kontroly a měření.
 */
@TypeConverters(MonitoringConverters::class)
abstract class MonitoringDatabase : RoomDatabase() {

    abstract fun monitoringDao(): MonitoringDao

    companion object {
        @Volatile
        private var instance: MonitoringDatabase? = null

        fun getInstance(context: Context): MonitoringDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonitoringDatabase::class.java,
                    "network-monitor.db"
                ).build().also { instance = it }
            }
    }
}