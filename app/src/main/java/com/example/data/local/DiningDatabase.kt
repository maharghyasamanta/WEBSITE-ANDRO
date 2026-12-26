package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.withTransaction
import com.example.data.FlavorId
import com.example.dining.DeviceDiningState
import com.example.dining.DiningEngine
import com.example.dining.DiningPreferences
import com.example.dining.DiningState
import com.google.gson.Gson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

private val Context.diningDataStore: DataStore<Preferences> by preferencesDataStore(name = "resutoran_dining_prefs")

@Entity(tableName = "dining_state")
data class DiningStateEntity(
    @PrimaryKey val id: Int = 1,
    val stateJson: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "device_dining_state")
data class DeviceDiningEntity(
    @PrimaryKey val id: Int = 1,
    val deviceJson: String,
    val showcaseCartJson: String,
    val updatedAtMillis: Long
)

@Dao
interface DiningDao {
    @Query("SELECT * FROM dining_state WHERE id = 1 LIMIT 1")
    fun observeDiningState(): Flow<DiningStateEntity?>

    @Query("SELECT * FROM dining_state WHERE id = 1 LIMIT 1")
    suspend fun getDiningState(): DiningStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDiningState(entity: DiningStateEntity)

    @Query("SELECT * FROM device_dining_state WHERE id = 1 LIMIT 1")
    fun observeDeviceState(): Flow<DeviceDiningEntity?>

    @Query("SELECT * FROM device_dining_state WHERE id = 1 LIMIT 1")
    suspend fun getDeviceState(): DeviceDiningEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDeviceState(entity: DeviceDiningEntity)
}

@Database(
    entities = [DiningStateEntity::class, DeviceDiningEntity::class],
    version = 1,
    exportSchema = false
)
abstract class DiningDatabase : RoomDatabase() {
    abstract fun diningDao(): DiningDao

    companion object {
        fun build(context: Context): DiningDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                DiningDatabase::class.java,
                "resutoran_dining.db"
            ).build()
    }
}

private data class ShowcaseCartWrapper(
    val items: Map<String, Int> = emptyMap()
)

class DiningRepository(
    private val context: Context,
    private val database: DiningDatabase,
    private val gson: Gson = Gson()
) {
    private val dao = database.diningDao()
    private val stateMutex = Mutex()
    private val soundPrefKey = booleanPreferencesKey("sound_enabled")

    val diningStateFlow: Flow<DiningState> = dao.observeDiningState().map { entity ->
        parseDiningState(entity?.stateJson)
    }

    val deviceStateFlow: Flow<DeviceDiningState> = dao.observeDeviceState().map { entity ->
        parseDeviceState(entity?.deviceJson)
    }

    val showcaseCartFlow: Flow<Map<FlavorId, Int>> = dao.observeDeviceState().map { entity ->
        parseShowcaseCart(entity?.showcaseCartJson)
    }

    val preferencesFlow: Flow<DiningPreferences> = context.diningDataStore.data.map { prefs ->
        DiningPreferences(soundEnabled = prefs[soundPrefKey] ?: false)
    }

    suspend fun ensureInitialized() {
        stateMutex.withLock {
            if (dao.getDiningState() == null) {
                val empty = DiningEngine.createEmptyDiningState()
                dao.upsertDiningState(
                    DiningStateEntity(
                        id = 1,
                        stateJson = gson.toJson(empty),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
            if (dao.getDeviceState() == null) {
                val initialDevice = DeviceDiningState(
                    deviceId = "dev-${UUID.randomUUID().toString().take(8)}"
                )
                dao.upsertDeviceState(
                    DeviceDiningEntity(
                        id = 1,
                        deviceJson = gson.toJson(initialDevice),
                        showcaseCartJson = gson.toJson(ShowcaseCartWrapper()),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun <T> mutateDiningState(block: (DiningState) -> Pair<DiningState, T>): T =
        stateMutex.withLock {
            database.withTransaction {
                val current = parseDiningState(dao.getDiningState()?.stateJson)
                val (next, result) = block(current)
                if (next != current) {
                    dao.upsertDiningState(
                        DiningStateEntity(
                            id = 1,
                            stateJson = gson.toJson(next),
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                }
                result
            }
        }

    suspend fun mutateDeviceState(block: (DeviceDiningState) -> DeviceDiningState) {
        stateMutex.withLock {
            val existing = dao.getDeviceState()
            val current = parseDeviceState(existing?.deviceJson)
            val next = block(current)
            dao.upsertDeviceState(
                DeviceDiningEntity(
                    id = 1,
                    deviceJson = gson.toJson(next),
                    showcaseCartJson = existing?.showcaseCartJson ?: gson.toJson(ShowcaseCartWrapper()),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveShowcaseCart(cart: Map<FlavorId, Int>) {
        stateMutex.withLock {
            val existing = dao.getDeviceState()
            val deviceJson = existing?.deviceJson
                ?: gson.toJson(DeviceDiningState(deviceId = "dev-${UUID.randomUUID().toString().take(8)}"))
            val rawMap = cart.filterValues { it > 0 }.mapKeys { it.key.key }
            dao.upsertDeviceState(
                DeviceDiningEntity(
                    id = 1,
                    deviceJson = deviceJson,
                    showcaseCartJson = gson.toJson(ShowcaseCartWrapper(rawMap)),
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.diningDataStore.edit { prefs ->
            prefs[soundPrefKey] = enabled
        }
    }

    suspend fun currentDeviceState(): DeviceDiningState =
        deviceStateFlow.firstOrNull()
            ?: DeviceDiningState(deviceId = "dev-${UUID.randomUUID().toString().take(8)}")

    private fun parseDiningState(json: String?): DiningState {
        if (json.isNullOrBlank()) return DiningEngine.createEmptyDiningState()
        return runCatching {
            val parsed = gson.fromJson(json, DiningState::class.java)
            if (parsed != null) {
                val mergedIds = DiningEngine.buildInitialActiveTableIds().toMutableMap().apply {
                    putAll(parsed.activeTableIds)
                }
                parsed.copy(activeTableIds = mergedIds)
            } else {
                DiningEngine.createEmptyDiningState()
            }
        }.getOrElse { DiningEngine.createEmptyDiningState() }
    }

    private fun parseDeviceState(json: String?): DeviceDiningState {
        if (json.isNullOrBlank()) {
            return DeviceDiningState(deviceId = "dev-${UUID.randomUUID().toString().take(8)}")
        }
        return runCatching {
            gson.fromJson(json, DeviceDiningState::class.java)
                ?: DeviceDiningState(deviceId = "dev-${UUID.randomUUID().toString().take(8)}")
        }.getOrElse {
            DeviceDiningState(deviceId = "dev-${UUID.randomUUID().toString().take(8)}")
        }
    }

    private fun parseShowcaseCart(json: String?): Map<FlavorId, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return runCatching {
            val wrapper = gson.fromJson(json, ShowcaseCartWrapper::class.java)
            buildMap {
                wrapper?.items?.forEach { (k, v) ->
                    val id = FlavorId.fromKey(k)
                    if (id != null && v > 0) put(id, v)
                }
            }
        }.getOrElse { emptyMap() }
    }
}
