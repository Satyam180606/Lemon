package com.example.lemon.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.example.lemon.`data`.local.entity.DailyUsageEntity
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
public class DailyUsageDao_Impl(
  __db: RoomDatabase,
) : DailyUsageDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfDailyUsageEntity: EntityInsertAdapter<DailyUsageEntity>

  private val __insertAdapterOfDailyUsageEntity_1: EntityInsertAdapter<DailyUsageEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfDailyUsageEntity = object : EntityInsertAdapter<DailyUsageEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `daily_usage` (`date`,`totalUsedSeconds`,`instagramSeconds`,`snapchatSeconds`,`youtubeSeconds`,`lastUpdatedTimestamp`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DailyUsageEntity) {
        statement.bindText(1, entity.date)
        statement.bindLong(2, entity.totalUsedSeconds.toLong())
        statement.bindLong(3, entity.instagramSeconds.toLong())
        statement.bindLong(4, entity.snapchatSeconds.toLong())
        statement.bindLong(5, entity.youtubeSeconds.toLong())
        statement.bindLong(6, entity.lastUpdatedTimestamp)
      }
    }
    this.__insertAdapterOfDailyUsageEntity_1 = object : EntityInsertAdapter<DailyUsageEntity>() {
      protected override fun createQuery(): String = "INSERT OR IGNORE INTO `daily_usage` (`date`,`totalUsedSeconds`,`instagramSeconds`,`snapchatSeconds`,`youtubeSeconds`,`lastUpdatedTimestamp`) VALUES (?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: DailyUsageEntity) {
        statement.bindText(1, entity.date)
        statement.bindLong(2, entity.totalUsedSeconds.toLong())
        statement.bindLong(3, entity.instagramSeconds.toLong())
        statement.bindLong(4, entity.snapchatSeconds.toLong())
        statement.bindLong(5, entity.youtubeSeconds.toLong())
        statement.bindLong(6, entity.lastUpdatedTimestamp)
      }
    }
  }

  public override suspend fun upsert(dailyUsage: DailyUsageEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDailyUsageEntity.insert(_connection, dailyUsage)
  }

  public override suspend fun ensureRow(row: DailyUsageEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfDailyUsageEntity_1.insert(_connection, row)
  }

  public override fun getByDateFlow(date: String): Flow<DailyUsageEntity?> {
    val _sql: String = "SELECT * FROM daily_usage WHERE date = ?"
    return createFlow(__db, false, arrayOf("daily_usage")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, date)
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfTotalUsedSeconds: Int = getColumnIndexOrThrow(_stmt, "totalUsedSeconds")
        val _columnIndexOfInstagramSeconds: Int = getColumnIndexOrThrow(_stmt, "instagramSeconds")
        val _columnIndexOfSnapchatSeconds: Int = getColumnIndexOrThrow(_stmt, "snapchatSeconds")
        val _columnIndexOfYoutubeSeconds: Int = getColumnIndexOrThrow(_stmt, "youtubeSeconds")
        val _columnIndexOfLastUpdatedTimestamp: Int = getColumnIndexOrThrow(_stmt, "lastUpdatedTimestamp")
        val _result: DailyUsageEntity?
        if (_stmt.step()) {
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpTotalUsedSeconds: Int
          _tmpTotalUsedSeconds = _stmt.getLong(_columnIndexOfTotalUsedSeconds).toInt()
          val _tmpInstagramSeconds: Int
          _tmpInstagramSeconds = _stmt.getLong(_columnIndexOfInstagramSeconds).toInt()
          val _tmpSnapchatSeconds: Int
          _tmpSnapchatSeconds = _stmt.getLong(_columnIndexOfSnapchatSeconds).toInt()
          val _tmpYoutubeSeconds: Int
          _tmpYoutubeSeconds = _stmt.getLong(_columnIndexOfYoutubeSeconds).toInt()
          val _tmpLastUpdatedTimestamp: Long
          _tmpLastUpdatedTimestamp = _stmt.getLong(_columnIndexOfLastUpdatedTimestamp)
          _result = DailyUsageEntity(_tmpDate,_tmpTotalUsedSeconds,_tmpInstagramSeconds,_tmpSnapchatSeconds,_tmpYoutubeSeconds,_tmpLastUpdatedTimestamp)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getByDate(date: String): DailyUsageEntity? {
    val _sql: String = "SELECT * FROM daily_usage WHERE date = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, date)
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfTotalUsedSeconds: Int = getColumnIndexOrThrow(_stmt, "totalUsedSeconds")
        val _columnIndexOfInstagramSeconds: Int = getColumnIndexOrThrow(_stmt, "instagramSeconds")
        val _columnIndexOfSnapchatSeconds: Int = getColumnIndexOrThrow(_stmt, "snapchatSeconds")
        val _columnIndexOfYoutubeSeconds: Int = getColumnIndexOrThrow(_stmt, "youtubeSeconds")
        val _columnIndexOfLastUpdatedTimestamp: Int = getColumnIndexOrThrow(_stmt, "lastUpdatedTimestamp")
        val _result: DailyUsageEntity?
        if (_stmt.step()) {
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpTotalUsedSeconds: Int
          _tmpTotalUsedSeconds = _stmt.getLong(_columnIndexOfTotalUsedSeconds).toInt()
          val _tmpInstagramSeconds: Int
          _tmpInstagramSeconds = _stmt.getLong(_columnIndexOfInstagramSeconds).toInt()
          val _tmpSnapchatSeconds: Int
          _tmpSnapchatSeconds = _stmt.getLong(_columnIndexOfSnapchatSeconds).toInt()
          val _tmpYoutubeSeconds: Int
          _tmpYoutubeSeconds = _stmt.getLong(_columnIndexOfYoutubeSeconds).toInt()
          val _tmpLastUpdatedTimestamp: Long
          _tmpLastUpdatedTimestamp = _stmt.getLong(_columnIndexOfLastUpdatedTimestamp)
          _result = DailyUsageEntity(_tmpDate,_tmpTotalUsedSeconds,_tmpInstagramSeconds,_tmpSnapchatSeconds,_tmpYoutubeSeconds,_tmpLastUpdatedTimestamp)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun get7DayHistoryFlow(startDate: String): Flow<List<DailyUsageEntity>> {
    val _sql: String = "SELECT * FROM daily_usage WHERE date >= ? ORDER BY date ASC"
    return createFlow(__db, false, arrayOf("daily_usage")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, startDate)
        val _columnIndexOfDate: Int = getColumnIndexOrThrow(_stmt, "date")
        val _columnIndexOfTotalUsedSeconds: Int = getColumnIndexOrThrow(_stmt, "totalUsedSeconds")
        val _columnIndexOfInstagramSeconds: Int = getColumnIndexOrThrow(_stmt, "instagramSeconds")
        val _columnIndexOfSnapchatSeconds: Int = getColumnIndexOrThrow(_stmt, "snapchatSeconds")
        val _columnIndexOfYoutubeSeconds: Int = getColumnIndexOrThrow(_stmt, "youtubeSeconds")
        val _columnIndexOfLastUpdatedTimestamp: Int = getColumnIndexOrThrow(_stmt, "lastUpdatedTimestamp")
        val _result: MutableList<DailyUsageEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: DailyUsageEntity
          val _tmpDate: String
          _tmpDate = _stmt.getText(_columnIndexOfDate)
          val _tmpTotalUsedSeconds: Int
          _tmpTotalUsedSeconds = _stmt.getLong(_columnIndexOfTotalUsedSeconds).toInt()
          val _tmpInstagramSeconds: Int
          _tmpInstagramSeconds = _stmt.getLong(_columnIndexOfInstagramSeconds).toInt()
          val _tmpSnapchatSeconds: Int
          _tmpSnapchatSeconds = _stmt.getLong(_columnIndexOfSnapchatSeconds).toInt()
          val _tmpYoutubeSeconds: Int
          _tmpYoutubeSeconds = _stmt.getLong(_columnIndexOfYoutubeSeconds).toInt()
          val _tmpLastUpdatedTimestamp: Long
          _tmpLastUpdatedTimestamp = _stmt.getLong(_columnIndexOfLastUpdatedTimestamp)
          _item = DailyUsageEntity(_tmpDate,_tmpTotalUsedSeconds,_tmpInstagramSeconds,_tmpSnapchatSeconds,_tmpYoutubeSeconds,_tmpLastUpdatedTimestamp)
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
    total: Int,
    instagram: Int,
    snapchat: Int,
    youtube: Int,
    timestamp: Long,
  ) {
    val _sql: String = "UPDATE daily_usage SET totalUsedSeconds = totalUsedSeconds + ?, instagramSeconds = instagramSeconds + ?, snapchatSeconds = snapchatSeconds + ?, youtubeSeconds = youtubeSeconds + ?, lastUpdatedTimestamp = ? WHERE date = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, total.toLong())
        _argIndex = 2
        _stmt.bindLong(_argIndex, instagram.toLong())
        _argIndex = 3
        _stmt.bindLong(_argIndex, snapchat.toLong())
        _argIndex = 4
        _stmt.bindLong(_argIndex, youtube.toLong())
        _argIndex = 5
        _stmt.bindLong(_argIndex, timestamp)
        _argIndex = 6
        _stmt.bindText(_argIndex, date)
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
