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
import kotlin.Long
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
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `app_config` (`configId`,`dailyLimitSeconds`,`pauseGateDurationSeconds`,`freezeGateDurationSeconds`,`coolingOffMinutes`,`windDownStartTime`,`windDownEndTime`,`subFeatureBlockingEnabled`,`monitorInstagram`,`monitorSnapchat`,`monitorYoutube`,`pendingDailyLimitSeconds`,`coolingOffEndTime`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AppConfigEntity) {
        statement.bindLong(1, entity.configId.toLong())
        statement.bindLong(2, entity.dailyLimitSeconds.toLong())
        statement.bindLong(3, entity.pauseGateDurationSeconds.toLong())
        statement.bindLong(4, entity.freezeGateDurationSeconds.toLong())
        statement.bindLong(5, entity.coolingOffMinutes.toLong())
        statement.bindText(6, entity.windDownStartTime)
        statement.bindText(7, entity.windDownEndTime)
        val _tmp: Int = if (entity.subFeatureBlockingEnabled) 1 else 0
        statement.bindLong(8, _tmp.toLong())
        val _tmp_1: Int = if (entity.monitorInstagram) 1 else 0
        statement.bindLong(9, _tmp_1.toLong())
        val _tmp_2: Int = if (entity.monitorSnapchat) 1 else 0
        statement.bindLong(10, _tmp_2.toLong())
        val _tmp_3: Int = if (entity.monitorYoutube) 1 else 0
        statement.bindLong(11, _tmp_3.toLong())
        val _tmpPendingDailyLimitSeconds: Int? = entity.pendingDailyLimitSeconds
        if (_tmpPendingDailyLimitSeconds == null) {
          statement.bindNull(12)
        } else {
          statement.bindLong(12, _tmpPendingDailyLimitSeconds.toLong())
        }
        statement.bindLong(13, entity.coolingOffEndTime)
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
        val _columnIndexOfDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "dailyLimitSeconds")
        val _columnIndexOfPauseGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "pauseGateDurationSeconds")
        val _columnIndexOfFreezeGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "freezeGateDurationSeconds")
        val _columnIndexOfCoolingOffMinutes: Int = getColumnIndexOrThrow(_stmt, "coolingOffMinutes")
        val _columnIndexOfWindDownStartTime: Int = getColumnIndexOrThrow(_stmt, "windDownStartTime")
        val _columnIndexOfWindDownEndTime: Int = getColumnIndexOrThrow(_stmt, "windDownEndTime")
        val _columnIndexOfSubFeatureBlockingEnabled: Int = getColumnIndexOrThrow(_stmt, "subFeatureBlockingEnabled")
        val _columnIndexOfMonitorInstagram: Int = getColumnIndexOrThrow(_stmt, "monitorInstagram")
        val _columnIndexOfMonitorSnapchat: Int = getColumnIndexOrThrow(_stmt, "monitorSnapchat")
        val _columnIndexOfMonitorYoutube: Int = getColumnIndexOrThrow(_stmt, "monitorYoutube")
        val _columnIndexOfPendingDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "pendingDailyLimitSeconds")
        val _columnIndexOfCoolingOffEndTime: Int = getColumnIndexOrThrow(_stmt, "coolingOffEndTime")
        val _result: AppConfigEntity?
        if (_stmt.step()) {
          val _tmpConfigId: Int
          _tmpConfigId = _stmt.getLong(_columnIndexOfConfigId).toInt()
          val _tmpDailyLimitSeconds: Int
          _tmpDailyLimitSeconds = _stmt.getLong(_columnIndexOfDailyLimitSeconds).toInt()
          val _tmpPauseGateDurationSeconds: Int
          _tmpPauseGateDurationSeconds = _stmt.getLong(_columnIndexOfPauseGateDurationSeconds).toInt()
          val _tmpFreezeGateDurationSeconds: Int
          _tmpFreezeGateDurationSeconds = _stmt.getLong(_columnIndexOfFreezeGateDurationSeconds).toInt()
          val _tmpCoolingOffMinutes: Int
          _tmpCoolingOffMinutes = _stmt.getLong(_columnIndexOfCoolingOffMinutes).toInt()
          val _tmpWindDownStartTime: String
          _tmpWindDownStartTime = _stmt.getText(_columnIndexOfWindDownStartTime)
          val _tmpWindDownEndTime: String
          _tmpWindDownEndTime = _stmt.getText(_columnIndexOfWindDownEndTime)
          val _tmpSubFeatureBlockingEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSubFeatureBlockingEnabled).toInt()
          _tmpSubFeatureBlockingEnabled = _tmp != 0
          val _tmpMonitorInstagram: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfMonitorInstagram).toInt()
          _tmpMonitorInstagram = _tmp_1 != 0
          val _tmpMonitorSnapchat: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfMonitorSnapchat).toInt()
          _tmpMonitorSnapchat = _tmp_2 != 0
          val _tmpMonitorYoutube: Boolean
          val _tmp_3: Int
          _tmp_3 = _stmt.getLong(_columnIndexOfMonitorYoutube).toInt()
          _tmpMonitorYoutube = _tmp_3 != 0
          val _tmpPendingDailyLimitSeconds: Int?
          if (_stmt.isNull(_columnIndexOfPendingDailyLimitSeconds)) {
            _tmpPendingDailyLimitSeconds = null
          } else {
            _tmpPendingDailyLimitSeconds = _stmt.getLong(_columnIndexOfPendingDailyLimitSeconds).toInt()
          }
          val _tmpCoolingOffEndTime: Long
          _tmpCoolingOffEndTime = _stmt.getLong(_columnIndexOfCoolingOffEndTime)
          _result = AppConfigEntity(_tmpConfigId,_tmpDailyLimitSeconds,_tmpPauseGateDurationSeconds,_tmpFreezeGateDurationSeconds,_tmpCoolingOffMinutes,_tmpWindDownStartTime,_tmpWindDownEndTime,_tmpSubFeatureBlockingEnabled,_tmpMonitorInstagram,_tmpMonitorSnapchat,_tmpMonitorYoutube,_tmpPendingDailyLimitSeconds,_tmpCoolingOffEndTime)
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
        val _columnIndexOfDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "dailyLimitSeconds")
        val _columnIndexOfPauseGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "pauseGateDurationSeconds")
        val _columnIndexOfFreezeGateDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "freezeGateDurationSeconds")
        val _columnIndexOfCoolingOffMinutes: Int = getColumnIndexOrThrow(_stmt, "coolingOffMinutes")
        val _columnIndexOfWindDownStartTime: Int = getColumnIndexOrThrow(_stmt, "windDownStartTime")
        val _columnIndexOfWindDownEndTime: Int = getColumnIndexOrThrow(_stmt, "windDownEndTime")
        val _columnIndexOfSubFeatureBlockingEnabled: Int = getColumnIndexOrThrow(_stmt, "subFeatureBlockingEnabled")
        val _columnIndexOfMonitorInstagram: Int = getColumnIndexOrThrow(_stmt, "monitorInstagram")
        val _columnIndexOfMonitorSnapchat: Int = getColumnIndexOrThrow(_stmt, "monitorSnapchat")
        val _columnIndexOfMonitorYoutube: Int = getColumnIndexOrThrow(_stmt, "monitorYoutube")
        val _columnIndexOfPendingDailyLimitSeconds: Int = getColumnIndexOrThrow(_stmt, "pendingDailyLimitSeconds")
        val _columnIndexOfCoolingOffEndTime: Int = getColumnIndexOrThrow(_stmt, "coolingOffEndTime")
        val _result: AppConfigEntity?
        if (_stmt.step()) {
          val _tmpConfigId: Int
          _tmpConfigId = _stmt.getLong(_columnIndexOfConfigId).toInt()
          val _tmpDailyLimitSeconds: Int
          _tmpDailyLimitSeconds = _stmt.getLong(_columnIndexOfDailyLimitSeconds).toInt()
          val _tmpPauseGateDurationSeconds: Int
          _tmpPauseGateDurationSeconds = _stmt.getLong(_columnIndexOfPauseGateDurationSeconds).toInt()
          val _tmpFreezeGateDurationSeconds: Int
          _tmpFreezeGateDurationSeconds = _stmt.getLong(_columnIndexOfFreezeGateDurationSeconds).toInt()
          val _tmpCoolingOffMinutes: Int
          _tmpCoolingOffMinutes = _stmt.getLong(_columnIndexOfCoolingOffMinutes).toInt()
          val _tmpWindDownStartTime: String
          _tmpWindDownStartTime = _stmt.getText(_columnIndexOfWindDownStartTime)
          val _tmpWindDownEndTime: String
          _tmpWindDownEndTime = _stmt.getText(_columnIndexOfWindDownEndTime)
          val _tmpSubFeatureBlockingEnabled: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfSubFeatureBlockingEnabled).toInt()
          _tmpSubFeatureBlockingEnabled = _tmp != 0
          val _tmpMonitorInstagram: Boolean
          val _tmp_1: Int
          _tmp_1 = _stmt.getLong(_columnIndexOfMonitorInstagram).toInt()
          _tmpMonitorInstagram = _tmp_1 != 0
          val _tmpMonitorSnapchat: Boolean
          val _tmp_2: Int
          _tmp_2 = _stmt.getLong(_columnIndexOfMonitorSnapchat).toInt()
          _tmpMonitorSnapchat = _tmp_2 != 0
          val _tmpMonitorYoutube: Boolean
          val _tmp_3: Int
          _tmp_3 = _stmt.getLong(_columnIndexOfMonitorYoutube).toInt()
          _tmpMonitorYoutube = _tmp_3 != 0
          val _tmpPendingDailyLimitSeconds: Int?
          if (_stmt.isNull(_columnIndexOfPendingDailyLimitSeconds)) {
            _tmpPendingDailyLimitSeconds = null
          } else {
            _tmpPendingDailyLimitSeconds = _stmt.getLong(_columnIndexOfPendingDailyLimitSeconds).toInt()
          }
          val _tmpCoolingOffEndTime: Long
          _tmpCoolingOffEndTime = _stmt.getLong(_columnIndexOfCoolingOffEndTime)
          _result = AppConfigEntity(_tmpConfigId,_tmpDailyLimitSeconds,_tmpPauseGateDurationSeconds,_tmpFreezeGateDurationSeconds,_tmpCoolingOffMinutes,_tmpWindDownStartTime,_tmpWindDownEndTime,_tmpSubFeatureBlockingEnabled,_tmpMonitorInstagram,_tmpMonitorSnapchat,_tmpMonitorYoutube,_tmpPendingDailyLimitSeconds,_tmpCoolingOffEndTime)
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
