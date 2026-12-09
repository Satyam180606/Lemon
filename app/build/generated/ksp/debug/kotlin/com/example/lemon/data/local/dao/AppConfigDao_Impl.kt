package com.example.lemon.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.example.lemon.`data`.local.entity.AppConfigEntity
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class AppConfigDao_Impl(
  __db: RoomDatabase,
) : AppConfigDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAppConfigEntity: EntityInsertAdapter<AppConfigEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfAppConfigEntity = object : EntityInsertAdapter<AppConfigEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `app_config` (`configId`,`pauseGateDurationSeconds`,`freezeGateDurationSeconds`,`coolingOffMinutes`,`windDownEnabled`,`windDownStartTime`,`windDownEndTime`,`subFeatureBlockingEnabled`) VALUES (?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AppConfigEntity) {
        statement.bindLong(1, entity.configId.toLong())
        statement.bindLong(2, entity.pauseGateDurationSeconds.toLong())
        statement.bindLong(3, entity.freezeGateDurationSeconds.toLong())
        statement.bindLong(4, entity.coolingOffMinutes.toLong())
        val _tmp: Int = if (entity.windDownEnabled) 1 else 0
        statement.bindLong(5, _tmp.toLong())
        statement.bindText(6, entity.windDownStartTime)
        statement.bindText(7, entity.windDownEndTime)
        val _tmp_1: Int = if (entity.subFeatureBlockingEnabled) 1 else 0
        statement.bindLong(8, _tmp_1.toLong())
      }
    }
  }

  public override suspend fun upsertConfig(config: AppConfigEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAppConfigEntity.insert(_connection, config)
  }

  public override fun getConfigFlow(): Flow<AppConfigEntity?> {
    val _sql: String = "SELECT * FROM app_config WHERE configId = 1 LIMIT 1"
    return createFlow(__db, false, arrayOf("app_config")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfConfigId: Int = getColumnIndexOrThrow(_stmt, "configId")
        val _columnIndexOfPauseGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "pauseGateDurationSeconds")
        val _columnIndexOfFreezeGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "freezeGateDurationSeconds")
        val _columnIndexOfCoolingOffMinutes: Int = getColumnIndexOrThrow(_stmt, "coolingOffMinutes")
        val _columnIndexOfWindDownEnabled: Int = getColumnIndexOrThrow(_stmt, "windDownEnabled")
        val _columnIndexOfWindDownStartTime: Int = getColumnIndexOrThrow(_stmt, "windDownStartTime")
        val _columnIndexOfWindDownEndTime: Int = getColumnIndexOrThrow(_stmt, "windDownEndTime")
        val _columnIndexOfSubFeatureBlockingEnabled: Int = getColumnIndexOrThrow(_stmt, "subFeatureBlockingEnabled")
        val _result: AppConfigEntity?
        if (_stmt.step()) {
          val _tmpConfigId: Int
          _tmpConfigId = _stmt.getLong(_columnIndexOfConfigId).toInt()
          val _tmpPauseGateDurationSeconds: Int
          _tmpPauseGateDurationSeconds = _stmt.getLong(_columnIndexOfPauseGateDurationSeconds).toInt()
          val _tmpFreezeGateDurationSeconds: Int
          _tmpFreezeGateDurationSeconds = _stmt.getLong(_columnIndexOfFreezeGateDurationSeconds).toInt()
          val _tmpCoolingOffMinutes: Int
          _tmpCoolingOffMinutes = _stmt.getLong(_columnIndexOfCoolingOffMinutes).toInt()
          val _tmpWindDownEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfWindDownEnabled).toInt()
          _tmpWindDownEnabled = _tmp != 0
          val _tmpWindDownStartTime: String
          _tmpWindDownStartTime = _stmt.getText(_columnIndexOfWindDownStartTime)
          val _tmpWindDownEndTime: String
          _tmpWindDownEndTime = _stmt.getText(_columnIndexOfWindDownEndTime)
          val _tmpSubFeatureBlockingEnabled: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfSubFeatureBlockingEnabled).toInt()
          _tmpSubFeatureBlockingEnabled = _tmp_1 != 0
          _result = AppConfigEntity(_tmpConfigId,_tmpPauseGateDurationSeconds,_tmpFreezeGateDurationSeconds,_tmpCoolingOffMinutes,_tmpWindDownEnabled,_tmpWindDownStartTime,_tmpWindDownEndTime,_tmpSubFeatureBlockingEnabled)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getConfigDirect(): AppConfigEntity? {
    val _sql: String = "SELECT * FROM app_config WHERE configId = 1 LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfConfigId: Int = getColumnIndexOrThrow(_stmt, "configId")
        val _columnIndexOfPauseGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "pauseGateDurationSeconds")
        val _columnIndexOfFreezeGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "freezeGateDurationSeconds")
        val _columnIndexOfCoolingOffMinutes: Int = getColumnIndexOrThrow(_stmt, "coolingOffMinutes")
        val _columnIndexOfWindDownEnabled: Int = getColumnIndexOrThrow(_stmt, "windDownEnabled")
        val _columnIndexOfWindDownStartTime: Int = getColumnIndexOrThrow(_stmt, "windDownStartTime")
        val _columnIndexOfWindDownEndTime: Int = getColumnIndexOrThrow(_stmt, "windDownEndTime")
        val _columnIndexOfSubFeatureBlockingEnabled: Int = getColumnIndexOrThrow(_stmt, "subFeatureBlockingEnabled")
        val _result: AppConfigEntity?
        if (_stmt.step()) {
          val _tmpConfigId: Int
          _tmpConfigId = _stmt.getLong(_columnIndexOfConfigId).toInt()
          val _tmpPauseGateDurationSeconds: Int
          _tmpPauseGateDurationSeconds = _stmt.getLong(_columnIndexOfPauseGateDurationSeconds).toInt()
          val _tmpFreezeGateDurationSeconds: Int
          _tmpFreezeGateDurationSeconds = _stmt.getLong(_columnIndexOfFreezeGateDurationSeconds).toInt()
          val _tmpCoolingOffMinutes: Int
          _tmpCoolingOffMinutes = _stmt.getLong(_columnIndexOfCoolingOffMinutes).toInt()
          val _tmpWindDownEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfWindDownEnabled).toInt()
          _tmpWindDownEnabled = _tmp != 0
          val _tmpWindDownStartTime: String
          _tmpWindDownStartTime = _stmt.getText(_columnIndexOfWindDownStartTime)
          val _tmpWindDownEndTime: String
          _tmpWindDownEndTime = _stmt.getText(_columnIndexOfWindDownEndTime)
          val _tmpSubFeatureBlockingEnabled: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfSubFeatureBlockingEnabled).toInt()
          _tmpSubFeatureBlockingEnabled = _tmp_1 != 0
          _result = AppConfigEntity(_tmpConfigId,_tmpPauseGateDurationSeconds,_tmpFreezeGateDurationSeconds,_tmpCoolingOffMinutes,_tmpWindDownEnabled,_tmpWindDownStartTime,_tmpWindDownEndTime,_tmpSubFeatureBlockingEnabled)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
