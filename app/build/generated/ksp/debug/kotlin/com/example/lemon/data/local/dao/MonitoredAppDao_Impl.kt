package com.example.lemon.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.example.lemon.`data`.local.entity.MonitoredAppEntity
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class MonitoredAppDao_Impl(
  __db: RoomDatabase,
) : MonitoredAppDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfMonitoredAppEntity: EntityInsertAdapter<MonitoredAppEntity>

  private val __insertAdapterOfMonitoredAppEntity_1: EntityInsertAdapter<MonitoredAppEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfMonitoredAppEntity = object : EntityInsertAdapter<MonitoredAppEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `monitored_apps` (`packageName`,`label`,`dailyLimitSeconds`,`pendingLimitSeconds`,`coolingOffEndTime`,`addedAt`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: MonitoredAppEntity) {
        statement.bindText(1, entity.packageName)
        statement.bindText(2, entity.label)
        statement.bindLong(3, entity.dailyLimitSeconds.toLong())
        val _tmpPendingLimitSeconds: Int? = entity.pendingLimitSeconds
        if (_tmpPendingLimitSeconds == null) {
          statement.bindNull(4)
        } else {
          statement.bindLong(4, _tmpPendingLimitSeconds.toLong())
        }
        statement.bindLong(5, entity.coolingOffEndTime)
        statement.bindLong(6, entity.addedAt)
      }
    }
    this.__insertAdapterOfMonitoredAppEntity_1 = object : EntityInsertAdapter<MonitoredAppEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `monitored_apps` (`packageName`,`label`,`dailyLimitSeconds`,`pendingLimitSeconds`,`coolingOffEndTime`,`addedAt`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: MonitoredAppEntity) {
        statement.bindText(1, entity.packageName)
        statement.bindText(2, entity.label)
        statement.bindLong(3, entity.dailyLimitSeconds.toLong())
        val _tmpPendingLimitSeconds: Int? = entity.pendingLimitSeconds
        if (_tmpPendingLimitSeconds == null) {
          statement.bindNull(4)
        } else {
          statement.bindLong(4, _tmpPendingLimitSeconds.toLong())
        }
        statement.bindLong(5, entity.coolingOffEndTime)
        statement.bindLong(6, entity.addedAt)
      }
    }
  }

  public override suspend fun insertIgnore(app: MonitoredAppEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfMonitoredAppEntity.insert(_connection, app)
  }

  public override suspend fun upsert(app: MonitoredAppEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfMonitoredAppEntity_1.insert(_connection, app)
  }

  public override fun getAllFlow(): Flow<List<MonitoredAppEntity>> {
    val _sql: String = "SELECT * FROM monitored_apps ORDER BY addedAt ASC, label ASC"
    return createFlow(__db, false, arrayOf("monitored_apps")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "dailyLimitSeconds")
        val _columnIndexOfPendingLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "pendingLimitSeconds")
        val _columnIndexOfCoolingOffEndTime: Int = getColumnIndexOrThrow(_stmt, "coolingOffEndTime")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _result: MutableList<MonitoredAppEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MonitoredAppEntity
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpLabel: String
          _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          val _tmpDailyLimitSeconds: Int
          _tmpDailyLimitSeconds = _stmt.getLong(_columnIndexOfDailyLimitSeconds).toInt()
          val _tmpPendingLimitSeconds: Int?
          if (_stmt.isNull(_columnIndexOfPendingLimitSeconds)) {
            _tmpPendingLimitSeconds = null
          } else {
            _tmpPendingLimitSeconds = _stmt.getLong(_columnIndexOfPendingLimitSeconds).toInt()
          }
          val _tmpCoolingOffEndTime: Long
          _tmpCoolingOffEndTime = _stmt.getLong(_columnIndexOfCoolingOffEndTime)
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          _item = MonitoredAppEntity(_tmpPackageName,_tmpLabel,_tmpDailyLimitSeconds,_tmpPendingLimitSeconds,_tmpCoolingOffEndTime,_tmpAddedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getAll(): List<MonitoredAppEntity> {
    val _sql: String = "SELECT * FROM monitored_apps ORDER BY addedAt ASC, label ASC"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "dailyLimitSeconds")
        val _columnIndexOfPendingLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "pendingLimitSeconds")
        val _columnIndexOfCoolingOffEndTime: Int = getColumnIndexOrThrow(_stmt, "coolingOffEndTime")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _result: MutableList<MonitoredAppEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: MonitoredAppEntity
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpLabel: String
          _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          val _tmpDailyLimitSeconds: Int
          _tmpDailyLimitSeconds = _stmt.getLong(_columnIndexOfDailyLimitSeconds).toInt()
          val _tmpPendingLimitSeconds: Int?
          if (_stmt.isNull(_columnIndexOfPendingLimitSeconds)) {
            _tmpPendingLimitSeconds = null
          } else {
            _tmpPendingLimitSeconds = _stmt.getLong(_columnIndexOfPendingLimitSeconds).toInt()
          }
          val _tmpCoolingOffEndTime: Long
          _tmpCoolingOffEndTime = _stmt.getLong(_columnIndexOfCoolingOffEndTime)
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          _item = MonitoredAppEntity(_tmpPackageName,_tmpLabel,_tmpDailyLimitSeconds,_tmpPendingLimitSeconds,_tmpCoolingOffEndTime,_tmpAddedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getByPackage(pkg: String): MonitoredAppEntity? {
    val _sql: String = "SELECT * FROM monitored_apps WHERE packageName = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, pkg)
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfLabel: Int = getColumnIndexOrThrow(_stmt, "label")
        val _columnIndexOfDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "dailyLimitSeconds")
        val _columnIndexOfPendingLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "pendingLimitSeconds")
        val _columnIndexOfCoolingOffEndTime: Int = getColumnIndexOrThrow(_stmt, "coolingOffEndTime")
        val _columnIndexOfAddedAt: Int = getColumnIndexOrThrow(_stmt, "addedAt")
        val _result: MonitoredAppEntity?
        if (_stmt.step()) {
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpLabel: String
          _tmpLabel = _stmt.getText(_columnIndexOfLabel)
          val _tmpDailyLimitSeconds: Int
          _tmpDailyLimitSeconds = _stmt.getLong(_columnIndexOfDailyLimitSeconds).toInt()
          val _tmpPendingLimitSeconds: Int?
          if (_stmt.isNull(_columnIndexOfPendingLimitSeconds)) {
            _tmpPendingLimitSeconds = null
          } else {
            _tmpPendingLimitSeconds = _stmt.getLong(_columnIndexOfPendingLimitSeconds).toInt()
          }
          val _tmpCoolingOffEndTime: Long
          _tmpCoolingOffEndTime = _stmt.getLong(_columnIndexOfCoolingOffEndTime)
          val _tmpAddedAt: Long
          _tmpAddedAt = _stmt.getLong(_columnIndexOfAddedAt)
          _result = MonitoredAppEntity(_tmpPackageName,_tmpLabel,_tmpDailyLimitSeconds,_tmpPendingLimitSeconds,_tmpCoolingOffEndTime,_tmpAddedAt)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun delete(pkg: String) {
    val _sql: String = "DELETE FROM monitored_apps WHERE packageName = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, pkg)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
