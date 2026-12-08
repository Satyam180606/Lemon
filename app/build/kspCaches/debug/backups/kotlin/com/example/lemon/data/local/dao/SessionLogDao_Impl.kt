package com.example.lemon.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.example.lemon.`data`.local.entity.SessionLogEntity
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
public class SessionLogDao_Impl(
  __db: RoomDatabase,
) : SessionLogDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfSessionLogEntity: EntityInsertAdapter<SessionLogEntity>

  private val __updateAdapterOfSessionLogEntity: EntityDeleteOrUpdateAdapter<SessionLogEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfSessionLogEntity = object : EntityInsertAdapter<SessionLogEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `session_logs` (`sessionId`,`packageName`,`startTime`,`endTime`,`durationSeconds`,`declaredIntent`,`blockedReason`) VALUES (nullif(?, 0),?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: SessionLogEntity) {
        statement.bindLong(1, entity.sessionId)
        statement.bindText(2, entity.packageName)
        statement.bindLong(3, entity.startTime)
        statement.bindLong(4, entity.endTime)
        statement.bindLong(5, entity.durationSeconds.toLong())
        statement.bindText(6, entity.declaredIntent)
        val _tmpBlockedReason: String? = entity.blockedReason
        if (_tmpBlockedReason == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpBlockedReason)
        }
      }
    }
    this.__updateAdapterOfSessionLogEntity = object : EntityDeleteOrUpdateAdapter<SessionLogEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `session_logs` SET `sessionId` = ?,`packageName` = ?,`startTime` = ?,`endTime` = ?,`durationSeconds` = ?,`declaredIntent` = ?,`blockedReason` = ? WHERE `sessionId` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: SessionLogEntity) {
        statement.bindLong(1, entity.sessionId)
        statement.bindText(2, entity.packageName)
        statement.bindLong(3, entity.startTime)
        statement.bindLong(4, entity.endTime)
        statement.bindLong(5, entity.durationSeconds.toLong())
        statement.bindText(6, entity.declaredIntent)
        val _tmpBlockedReason: String? = entity.blockedReason
        if (_tmpBlockedReason == null) {
          statement.bindNull(7)
        } else {
          statement.bindText(7, _tmpBlockedReason)
        }
        statement.bindLong(8, entity.sessionId)
      }
    }
  }

  public override suspend fun insertSession(session: SessionLogEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfSessionLogEntity.insertAndReturnId(_connection, session)
    _result
  }

  public override suspend fun updateSession(session: SessionLogEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfSessionLogEntity.handle(_connection, session)
  }

  public override suspend fun getSessionById(id: Long): SessionLogEntity? {
    val _sql: String = "SELECT * FROM session_logs WHERE sessionId = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, id)
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfStartTime: Int = getColumnIndexOrThrow(_stmt, "startTime")
        val _columnIndexOfEndTime: Int = getColumnIndexOrThrow(_stmt, "endTime")
        val _columnIndexOfDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "durationSeconds")
        val _columnIndexOfDeclaredIntent: Int = getColumnIndexOrThrow(_stmt, "declaredIntent")
        val _columnIndexOfBlockedReason: Int = getColumnIndexOrThrow(_stmt, "blockedReason")
        val _result: SessionLogEntity?
        if (_stmt.step()) {
          val _tmpSessionId: Long
          _tmpSessionId = _stmt.getLong(_columnIndexOfSessionId)
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpStartTime: Long
          _tmpStartTime = _stmt.getLong(_columnIndexOfStartTime)
          val _tmpEndTime: Long
          _tmpEndTime = _stmt.getLong(_columnIndexOfEndTime)
          val _tmpDurationSeconds: Int
          _tmpDurationSeconds = _stmt.getLong(_columnIndexOfDurationSeconds).toInt()
          val _tmpDeclaredIntent: String
          _tmpDeclaredIntent = _stmt.getText(_columnIndexOfDeclaredIntent)
          val _tmpBlockedReason: String?
          if (_stmt.isNull(_columnIndexOfBlockedReason)) {
            _tmpBlockedReason = null
          } else {
            _tmpBlockedReason = _stmt.getText(_columnIndexOfBlockedReason)
          }
          _result = SessionLogEntity(_tmpSessionId,_tmpPackageName,_tmpStartTime,_tmpEndTime,_tmpDurationSeconds,_tmpDeclaredIntent,_tmpBlockedReason)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getSessionsSinceFlow(startTime: Long): Flow<List<SessionLogEntity>> {
    val _sql: String = "SELECT * FROM session_logs WHERE startTime >= ? ORDER BY startTime DESC"
    return createFlow(__db, false, arrayOf("session_logs")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, startTime)
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfStartTime: Int = getColumnIndexOrThrow(_stmt, "startTime")
        val _columnIndexOfEndTime: Int = getColumnIndexOrThrow(_stmt, "endTime")
        val _columnIndexOfDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "durationSeconds")
        val _columnIndexOfDeclaredIntent: Int = getColumnIndexOrThrow(_stmt, "declaredIntent")
        val _columnIndexOfBlockedReason: Int = getColumnIndexOrThrow(_stmt, "blockedReason")
        val _result: MutableList<SessionLogEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SessionLogEntity
          val _tmpSessionId: Long
          _tmpSessionId = _stmt.getLong(_columnIndexOfSessionId)
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpStartTime: Long
          _tmpStartTime = _stmt.getLong(_columnIndexOfStartTime)
          val _tmpEndTime: Long
          _tmpEndTime = _stmt.getLong(_columnIndexOfEndTime)
          val _tmpDurationSeconds: Int
          _tmpDurationSeconds = _stmt.getLong(_columnIndexOfDurationSeconds).toInt()
          val _tmpDeclaredIntent: String
          _tmpDeclaredIntent = _stmt.getText(_columnIndexOfDeclaredIntent)
          val _tmpBlockedReason: String?
          if (_stmt.isNull(_columnIndexOfBlockedReason)) {
            _tmpBlockedReason = null
          } else {
            _tmpBlockedReason = _stmt.getText(_columnIndexOfBlockedReason)
          }
          _item = SessionLogEntity(_tmpSessionId,_tmpPackageName,_tmpStartTime,_tmpEndTime,_tmpDurationSeconds,_tmpDeclaredIntent,_tmpBlockedReason)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override fun getRecentSessionsFlow(limit: Int): Flow<List<SessionLogEntity>> {
    val _sql: String = "SELECT * FROM session_logs ORDER BY startTime DESC LIMIT ?"
    return createFlow(__db, false, arrayOf("session_logs")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, limit.toLong())
        val _columnIndexOfSessionId: Int = getColumnIndexOrThrow(_stmt, "sessionId")
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfStartTime: Int = getColumnIndexOrThrow(_stmt, "startTime")
        val _columnIndexOfEndTime: Int = getColumnIndexOrThrow(_stmt, "endTime")
        val _columnIndexOfDurationSeconds: Int = getColumnIndexOrThrow(_stmt, "durationSeconds")
        val _columnIndexOfDeclaredIntent: Int = getColumnIndexOrThrow(_stmt, "declaredIntent")
        val _columnIndexOfBlockedReason: Int = getColumnIndexOrThrow(_stmt, "blockedReason")
        val _result: MutableList<SessionLogEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: SessionLogEntity
          val _tmpSessionId: Long
          _tmpSessionId = _stmt.getLong(_columnIndexOfSessionId)
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpStartTime: Long
          _tmpStartTime = _stmt.getLong(_columnIndexOfStartTime)
          val _tmpEndTime: Long
          _tmpEndTime = _stmt.getLong(_columnIndexOfEndTime)
          val _tmpDurationSeconds: Int
          _tmpDurationSeconds = _stmt.getLong(_columnIndexOfDurationSeconds).toInt()
          val _tmpDeclaredIntent: String
          _tmpDeclaredIntent = _stmt.getText(_columnIndexOfDeclaredIntent)
          val _tmpBlockedReason: String?
          if (_stmt.isNull(_columnIndexOfBlockedReason)) {
            _tmpBlockedReason = null
          } else {
            _tmpBlockedReason = _stmt.getText(_columnIndexOfBlockedReason)
          }
          _item = SessionLogEntity(_tmpSessionId,_tmpPackageName,_tmpStartTime,_tmpEndTime,_tmpDurationSeconds,_tmpDeclaredIntent,_tmpBlockedReason)
          _result.add(_item)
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
