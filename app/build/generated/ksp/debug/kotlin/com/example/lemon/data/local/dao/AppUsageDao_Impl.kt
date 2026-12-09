package com.example.lemon.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.example.lemon.`data`.local.entity.AppUsageEntity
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
public class AppUsageDao_Impl(
  __db: RoomDatabase,
) : AppUsageDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAppUsageEntity: EntityInsertAdapter<AppUsageEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfAppUsageEntity = object : EntityInsertAdapter<AppUsageEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `app_usage` (`date`,`packageName`,`usedSeconds`,`lastUpdatedTimestamp`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AppUsageEntity) {
        statement.bindText(1, entity.date)
        statement.bindText(2, entity.packageName)
        statement.bindLong(3, entity.usedSeconds.toLong())
        statement.bindLong(4, entity.lastUpdatedTimestamp)
      }
    }
  }

  public override suspend fun ensureRow(row: AppUsageEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAppUsageEntity.insert(_connection, row)
  }

  public override fun getForDateFlow(date: String): Flow<List<AppUsageEntity>> {
    val _sql: String = "SELECT * FROM app_usage WHERE date = ?"
    return createFlow(__db, false, arrayOf("app_usage")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, date)
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfUsedSeconds: Int = getColumnIndexOrThrow(_stmt, "usedSeconds")
        val _columnIndexOfLastUpdatedTimestamp: Int = getColumnIndexOrThrow(_stmt, "lastUpdatedTimestamp")
        val _result: MutableList<AppUsageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AppUsageEntity
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpUsedSeconds: Int
          _tmpUsedSeconds = _stmt.getLong(_columnIndexOfUsedSeconds).toInt()
          val _tmpLastUpdatedTimestamp: Long
          _tmpLastUpdatedTimestamp = _stmt.getLong(_columnIndexOfLastUpdatedTimestamp)
          _item = AppUsageEntity(_tmpDate,_tmpPackageName,_tmpUsedSeconds,_tmpLastUpdatedTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getUsed(date: String, pkg: String): Int? {
    val _sql: String = "SELECT usedSeconds FROM app_usage WHERE date = ? AND packageName = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, date)
        _argIndex = 2
        _stmt.bindText(_argIndex, pkg)
        val _result: Int?
        if (_stmt.step()) {
          if (_stmt.isNull(0)) {
            _result = null
          } else {
            _result = _stmt.getLong(0).toInt()
          }
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getSinceFlow(startDate: String): Flow<List<AppUsageEntity>> {
    val _sql: String = "SELECT * FROM app_usage WHERE date >= ? ORDER BY date ASC"
    return createFlow(__db, false, arrayOf("app_usage")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, startDate)
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfUsedSeconds: Int = getColumnIndexOrThrow(_stmt, "usedSeconds")
        val _columnIndexOfLastUpdatedTimestamp: Int = getColumnIndexOrThrow(_stmt, "lastUpdatedTimestamp")
        val _result: MutableList<AppUsageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AppUsageEntity
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpUsedSeconds: Int
          _tmpUsedSeconds = _stmt.getLong(_columnIndexOfUsedSeconds).toInt()
          val _tmpLastUpdatedTimestamp: Long
          _tmpLastUpdatedTimestamp = _stmt.getLong(_columnIndexOfLastUpdatedTimestamp)
          _item = AppUsageEntity(_tmpDate,_tmpPackageName,_tmpUsedSeconds,_tmpLastUpdatedTimestamp)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun addSeconds(
    date: String,
    pkg: String,
    seconds: Int,
    timestamp: Long,
  ) {
    val _sql: String = "UPDATE app_usage SET usedSeconds = usedSeconds + ?, lastUpdatedTimestamp = ? WHERE date = ? AND packageName = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, seconds.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, timestamp)
        _argIndex = 3
        _stmt.bindText(_argIndex, date)
        _argIndex = 4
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
