package com.example.lemon.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.example.lemon.`data`.local.dao.AppConfigDao
import com.example.lemon.`data`.local.dao.AppConfigDao_Impl
import com.example.lemon.`data`.local.dao.AppUsageDao
import com.example.lemon.`data`.local.dao.AppUsageDao_Impl
import com.example.lemon.`data`.local.dao.MonitoredAppDao
import com.example.lemon.`data`.local.dao.MonitoredAppDao_Impl
import com.example.lemon.`data`.local.dao.SessionLogDao
import com.example.lemon.`data`.local.dao.SessionLogDao_Impl
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppDatabase_Impl : AppDatabase() {
  private val _appUsageDao: Lazy<AppUsageDao> = lazy {
    AppUsageDao_Impl(this)
  }

  private val _monitoredAppDao: Lazy<MonitoredAppDao> = lazy {
    MonitoredAppDao_Impl(this)
  }

  private val _appConfigDao: Lazy<AppConfigDao> = lazy {
    AppConfigDao_Impl(this)
  }

  private val _sessionLogDao: Lazy<SessionLogDao> = lazy {
    SessionLogDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(5, "2c790a8918d5527f21f88794f1616fc3", "6e475685587482d5f7ca1feca29d7625") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `app_usage` (`date` TEXT NOT NULL, `packageName` TEXT NOT NULL, `usedSeconds` INTEGER NOT NULL, `lastUpdatedTimestamp` INTEGER NOT NULL, PRIMARY KEY(`date`, `packageName`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `monitored_apps` (`packageName` TEXT NOT NULL, `label` TEXT NOT NULL, `dailyLimitSeconds` INTEGER NOT NULL, `pendingLimitSeconds` INTEGER, `coolingOffEndTime` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, PRIMARY KEY(`packageName`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `app_config` (`configId` INTEGER NOT NULL, `pauseGateDurationSeconds` INTEGER NOT NULL, `freezeGateDurationSeconds` INTEGER NOT NULL, `coolingOffMinutes` INTEGER NOT NULL, `windDownEnabled` INTEGER NOT NULL, `windDownStartTime` TEXT NOT NULL, `windDownEndTime` TEXT NOT NULL, `subFeatureBlockingEnabled` INTEGER NOT NULL, PRIMARY KEY(`configId`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `session_logs` (`sessionId` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `packageName` TEXT NOT NULL, `startTime` INTEGER NOT NULL, `endTime` INTEGER NOT NULL, `durationSeconds` INTEGER NOT NULL, `declaredIntent` TEXT NOT NULL, `blockedReason` TEXT)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '2c790a8918d5527f21f88794f1616fc3')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `app_usage`")
        connection.execSQL("DROP TABLE IF EXISTS `monitored_apps`")
        connection.execSQL("DROP TABLE IF EXISTS `app_config`")
        connection.execSQL("DROP TABLE IF EXISTS `session_logs`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsAppUsage: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAppUsage.put("date", TableInfo.Column("date", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppUsage.put("packageName", TableInfo.Column("packageName", "TEXT", true, 2, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppUsage.put("usedSeconds", TableInfo.Column("usedSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppUsage.put("lastUpdatedTimestamp", TableInfo.Column("lastUpdatedTimestamp", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAppUsage: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAppUsage: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAppUsage: TableInfo = TableInfo("app_usage", _columnsAppUsage, _foreignKeysAppUsage, _indicesAppUsage)
        val _existingAppUsage: TableInfo = read(connection, "app_usage")
        if (!_infoAppUsage.equals(_existingAppUsage)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |app_usage(com.example.lemon.data.local.entity.AppUsageEntity).
              | Expected:
              |""".trimMargin() + _infoAppUsage + """
              |
              | Found:
              |""".trimMargin() + _existingAppUsage)
        }
        val _columnsMonitoredApps: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsMonitoredApps.put("packageName", TableInfo.Column("packageName", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMonitoredApps.put("label", TableInfo.Column("label", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMonitoredApps.put("dailyLimitSeconds", TableInfo.Column("dailyLimitSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMonitoredApps.put("pendingLimitSeconds", TableInfo.Column("pendingLimitSeconds", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMonitoredApps.put("coolingOffEndTime", TableInfo.Column("coolingOffEndTime", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsMonitoredApps.put("addedAt", TableInfo.Column("addedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysMonitoredApps: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesMonitoredApps: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoMonitoredApps: TableInfo = TableInfo("monitored_apps", _columnsMonitoredApps, _foreignKeysMonitoredApps, _indicesMonitoredApps)
        val _existingMonitoredApps: TableInfo = read(connection, "monitored_apps")
        if (!_infoMonitoredApps.equals(_existingMonitoredApps)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |monitored_apps(com.example.lemon.data.local.entity.MonitoredAppEntity).
              | Expected:
              |""".trimMargin() + _infoMonitoredApps + """
              |
              | Found:
              |""".trimMargin() + _existingMonitoredApps)
        }
        val _columnsAppConfig: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAppConfig.put("configId", TableInfo.Column("configId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("pauseGateDurationSeconds", TableInfo.Column("pauseGateDurationSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("freezeGateDurationSeconds", TableInfo.Column("freezeGateDurationSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("coolingOffMinutes", TableInfo.Column("coolingOffMinutes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("windDownEnabled", TableInfo.Column("windDownEnabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("windDownStartTime", TableInfo.Column("windDownStartTime", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("windDownEndTime", TableInfo.Column("windDownEndTime", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppConfig.put("subFeatureBlockingEnabled", TableInfo.Column("subFeatureBlockingEnabled", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAppConfig: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAppConfig: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAppConfig: TableInfo = TableInfo("app_config", _columnsAppConfig, _foreignKeysAppConfig, _indicesAppConfig)
        val _existingAppConfig: TableInfo = read(connection, "app_config")
        if (!_infoAppConfig.equals(_existingAppConfig)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |app_config(com.example.lemon.data.local.entity.AppConfigEntity).
              | Expected:
              |""".trimMargin() + _infoAppConfig + """
              |
              | Found:
              |""".trimMargin() + _existingAppConfig)
        }
        val _columnsSessionLogs: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsSessionLogs.put("sessionId", TableInfo.Column("sessionId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSessionLogs.put("packageName", TableInfo.Column("packageName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSessionLogs.put("startTime", TableInfo.Column("startTime", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSessionLogs.put("endTime", TableInfo.Column("endTime", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSessionLogs.put("durationSeconds", TableInfo.Column("durationSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSessionLogs.put("declaredIntent", TableInfo.Column("declaredIntent", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsSessionLogs.put("blockedReason", TableInfo.Column("blockedReason", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysSessionLogs: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesSessionLogs: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoSessionLogs: TableInfo = TableInfo("session_logs", _columnsSessionLogs, _foreignKeysSessionLogs, _indicesSessionLogs)
        val _existingSessionLogs: TableInfo = read(connection, "session_logs")
        if (!_infoSessionLogs.equals(_existingSessionLogs)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |session_logs(com.example.lemon.data.local.entity.SessionLogEntity).
              | Expected:
              |""".trimMargin() + _infoSessionLogs + """
              |
              | Found:
              |""".trimMargin() + _existingSessionLogs)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "app_usage", "monitored_apps", "app_config", "session_logs")
  }

  public override fun clearAllTables() {
    super.performClear(false, "app_usage", "monitored_apps", "app_config", "session_logs")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(AppUsageDao::class, AppUsageDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(MonitoredAppDao::class, MonitoredAppDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(AppConfigDao::class, AppConfigDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(SessionLogDao::class, SessionLogDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun appUsageDao(): AppUsageDao = _appUsageDao.value

  public override fun monitoredAppDao(): MonitoredAppDao = _monitoredAppDao.value

  public override fun appConfigDao(): AppConfigDao = _appConfigDao.value

  public override fun sessionLogDao(): SessionLogDao = _sessionLogDao.value
}
