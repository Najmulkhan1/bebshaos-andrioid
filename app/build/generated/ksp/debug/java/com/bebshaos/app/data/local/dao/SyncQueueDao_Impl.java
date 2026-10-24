package com.bebshaos.app.data.local.dao;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import com.bebshaos.app.data.local.entity.SyncMetadataEntity;
import com.bebshaos.app.data.local.entity.SyncQueueAction;
import com.bebshaos.app.data.local.entity.SyncQueueEntity;
import com.bebshaos.app.data.local.entity.SyncQueueEntityType;
import com.bebshaos.app.data.local.entity.SyncQueueStatus;
import java.lang.Class;
import java.lang.Exception;
import java.lang.IllegalArgumentException;
import java.lang.Integer;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class SyncQueueDao_Impl implements SyncQueueDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<SyncQueueEntity> __insertionAdapterOfSyncQueueEntity;

  private final EntityInsertionAdapter<SyncMetadataEntity> __insertionAdapterOfSyncMetadataEntity;

  private final EntityDeletionOrUpdateAdapter<SyncQueueEntity> __updateAdapterOfSyncQueueEntity;

  private final SharedSQLiteStatement __preparedStmtOfRecoverStaleProcessingOperations;

  private final SharedSQLiteStatement __preparedStmtOfTransitionStatus;

  private final SharedSQLiteStatement __preparedStmtOfMarkFailed;

  private final SharedSQLiteStatement __preparedStmtOfMarkSynced;

  private final SharedSQLiteStatement __preparedStmtOfResetToPending;

  private final SharedSQLiteStatement __preparedStmtOfUpdateCursor;

  public SyncQueueDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfSyncQueueEntity = new EntityInsertionAdapter<SyncQueueEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR ABORT INTO `sync_queue` (`operationId`,`organizationId`,`entityType`,`action`,`clientId`,`serverId`,`idempotencyKey`,`payloadJson`,`status`,`retryCount`,`lastError`,`createdAt`,`updatedAt`) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SyncQueueEntity entity) {
        statement.bindString(1, entity.getOperationId());
        statement.bindString(2, entity.getOrganizationId());
        statement.bindString(3, __SyncQueueEntityType_enumToString(entity.getEntityType()));
        statement.bindString(4, __SyncQueueAction_enumToString(entity.getAction()));
        if (entity.getClientId() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getClientId());
        }
        if (entity.getServerId() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getServerId());
        }
        statement.bindString(7, entity.getIdempotencyKey());
        statement.bindString(8, entity.getPayloadJson());
        statement.bindString(9, __SyncQueueStatus_enumToString(entity.getStatus()));
        statement.bindLong(10, entity.getRetryCount());
        if (entity.getLastError() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getLastError());
        }
        statement.bindLong(12, entity.getCreatedAt());
        statement.bindLong(13, entity.getUpdatedAt());
      }
    };
    this.__insertionAdapterOfSyncMetadataEntity = new EntityInsertionAdapter<SyncMetadataEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `sync_metadata` (`organizationId`,`lastDownloadCursor`,`lastSyncTimestamp`,`lastSyncError`) VALUES (?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SyncMetadataEntity entity) {
        statement.bindString(1, entity.getOrganizationId());
        if (entity.getLastDownloadCursor() == null) {
          statement.bindNull(2);
        } else {
          statement.bindString(2, entity.getLastDownloadCursor());
        }
        statement.bindLong(3, entity.getLastSyncTimestamp());
        if (entity.getLastSyncError() == null) {
          statement.bindNull(4);
        } else {
          statement.bindString(4, entity.getLastSyncError());
        }
      }
    };
    this.__updateAdapterOfSyncQueueEntity = new EntityDeletionOrUpdateAdapter<SyncQueueEntity>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `sync_queue` SET `operationId` = ?,`organizationId` = ?,`entityType` = ?,`action` = ?,`clientId` = ?,`serverId` = ?,`idempotencyKey` = ?,`payloadJson` = ?,`status` = ?,`retryCount` = ?,`lastError` = ?,`createdAt` = ?,`updatedAt` = ? WHERE `operationId` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final SyncQueueEntity entity) {
        statement.bindString(1, entity.getOperationId());
        statement.bindString(2, entity.getOrganizationId());
        statement.bindString(3, __SyncQueueEntityType_enumToString(entity.getEntityType()));
        statement.bindString(4, __SyncQueueAction_enumToString(entity.getAction()));
        if (entity.getClientId() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getClientId());
        }
        if (entity.getServerId() == null) {
          statement.bindNull(6);
        } else {
          statement.bindString(6, entity.getServerId());
        }
        statement.bindString(7, entity.getIdempotencyKey());
        statement.bindString(8, entity.getPayloadJson());
        statement.bindString(9, __SyncQueueStatus_enumToString(entity.getStatus()));
        statement.bindLong(10, entity.getRetryCount());
        if (entity.getLastError() == null) {
          statement.bindNull(11);
        } else {
          statement.bindString(11, entity.getLastError());
        }
        statement.bindLong(12, entity.getCreatedAt());
        statement.bindLong(13, entity.getUpdatedAt());
        statement.bindString(14, entity.getOperationId());
      }
    };
    this.__preparedStmtOfRecoverStaleProcessingOperations = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sync_queue SET status = 'PENDING', updatedAt = ? WHERE organizationId = ? AND status = 'PROCESSING' AND updatedAt < ?";
        return _query;
      }
    };
    this.__preparedStmtOfTransitionStatus = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sync_queue SET status = ?, updatedAt = ? WHERE operationId = ? AND status = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkFailed = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sync_queue SET status = ?, retryCount = retryCount + 1, lastError = ?, updatedAt = ? WHERE operationId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfMarkSynced = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sync_queue SET status = 'SYNCED', serverId = ?, updatedAt = ? WHERE operationId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfResetToPending = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sync_queue SET status = 'PENDING', retryCount = 0, lastError = null, updatedAt = ? WHERE operationId = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateCursor = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE sync_metadata SET lastDownloadCursor = ?, lastSyncTimestamp = ? WHERE organizationId = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertOperation(final SyncQueueEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSyncQueueEntity.insert(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object saveMetadata(final SyncMetadataEntity metadata,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfSyncMetadataEntity.insert(metadata);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateOperation(final SyncQueueEntity entity,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfSyncQueueEntity.handle(entity);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object recoverStaleProcessingOperations(final String orgId, final long staleThreshold,
      final long timestamp, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfRecoverStaleProcessingOperations.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 2;
        _stmt.bindString(_argIndex, orgId);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, staleThreshold);
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfRecoverStaleProcessingOperations.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object transitionStatus(final String operationId,
      final SyncQueueStatus expectedCurrentStatus, final SyncQueueStatus newStatus,
      final long timestamp, final Continuation<? super Integer> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfTransitionStatus.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, __SyncQueueStatus_enumToString(newStatus));
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
        _stmt.bindString(_argIndex, operationId);
        _argIndex = 4;
        _stmt.bindString(_argIndex, __SyncQueueStatus_enumToString(expectedCurrentStatus));
        try {
          __db.beginTransaction();
          try {
            final Integer _result = _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return _result;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfTransitionStatus.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markFailed(final String operationId, final SyncQueueStatus status,
      final String error, final long timestamp, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkFailed.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, __SyncQueueStatus_enumToString(status));
        _argIndex = 2;
        if (error == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, error);
        }
        _argIndex = 3;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 4;
        _stmt.bindString(_argIndex, operationId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkFailed.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object markSynced(final String operationId, final String serverId, final long timestamp,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfMarkSynced.acquire();
        int _argIndex = 1;
        if (serverId == null) {
          _stmt.bindNull(_argIndex);
        } else {
          _stmt.bindString(_argIndex, serverId);
        }
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
        _stmt.bindString(_argIndex, operationId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfMarkSynced.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object resetToPending(final String operationId, final long timestamp,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfResetToPending.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 2;
        _stmt.bindString(_argIndex, operationId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfResetToPending.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateCursor(final String orgId, final String cursor, final long timestamp,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateCursor.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, cursor);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, timestamp);
        _argIndex = 3;
        _stmt.bindString(_argIndex, orgId);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfUpdateCursor.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object getOperationById(final String operationId,
      final Continuation<? super SyncQueueEntity> $completion) {
    final String _sql = "SELECT * FROM sync_queue WHERE operationId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, operationId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<SyncQueueEntity>() {
      @Override
      @Nullable
      public SyncQueueEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfOperationId = CursorUtil.getColumnIndexOrThrow(_cursor, "operationId");
          final int _cursorIndexOfOrganizationId = CursorUtil.getColumnIndexOrThrow(_cursor, "organizationId");
          final int _cursorIndexOfEntityType = CursorUtil.getColumnIndexOrThrow(_cursor, "entityType");
          final int _cursorIndexOfAction = CursorUtil.getColumnIndexOrThrow(_cursor, "action");
          final int _cursorIndexOfClientId = CursorUtil.getColumnIndexOrThrow(_cursor, "clientId");
          final int _cursorIndexOfServerId = CursorUtil.getColumnIndexOrThrow(_cursor, "serverId");
          final int _cursorIndexOfIdempotencyKey = CursorUtil.getColumnIndexOrThrow(_cursor, "idempotencyKey");
          final int _cursorIndexOfPayloadJson = CursorUtil.getColumnIndexOrThrow(_cursor, "payloadJson");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfRetryCount = CursorUtil.getColumnIndexOrThrow(_cursor, "retryCount");
          final int _cursorIndexOfLastError = CursorUtil.getColumnIndexOrThrow(_cursor, "lastError");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final SyncQueueEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpOperationId;
            _tmpOperationId = _cursor.getString(_cursorIndexOfOperationId);
            final String _tmpOrganizationId;
            _tmpOrganizationId = _cursor.getString(_cursorIndexOfOrganizationId);
            final SyncQueueEntityType _tmpEntityType;
            _tmpEntityType = __SyncQueueEntityType_stringToEnum(_cursor.getString(_cursorIndexOfEntityType));
            final SyncQueueAction _tmpAction;
            _tmpAction = __SyncQueueAction_stringToEnum(_cursor.getString(_cursorIndexOfAction));
            final String _tmpClientId;
            if (_cursor.isNull(_cursorIndexOfClientId)) {
              _tmpClientId = null;
            } else {
              _tmpClientId = _cursor.getString(_cursorIndexOfClientId);
            }
            final String _tmpServerId;
            if (_cursor.isNull(_cursorIndexOfServerId)) {
              _tmpServerId = null;
            } else {
              _tmpServerId = _cursor.getString(_cursorIndexOfServerId);
            }
            final String _tmpIdempotencyKey;
            _tmpIdempotencyKey = _cursor.getString(_cursorIndexOfIdempotencyKey);
            final String _tmpPayloadJson;
            _tmpPayloadJson = _cursor.getString(_cursorIndexOfPayloadJson);
            final SyncQueueStatus _tmpStatus;
            _tmpStatus = __SyncQueueStatus_stringToEnum(_cursor.getString(_cursorIndexOfStatus));
            final int _tmpRetryCount;
            _tmpRetryCount = _cursor.getInt(_cursorIndexOfRetryCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new SyncQueueEntity(_tmpOperationId,_tmpOrganizationId,_tmpEntityType,_tmpAction,_tmpClientId,_tmpServerId,_tmpIdempotencyKey,_tmpPayloadJson,_tmpStatus,_tmpRetryCount,_tmpLastError,_tmpCreatedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getOperationByClientId(final String clientId,
      final Continuation<? super SyncQueueEntity> $completion) {
    final String _sql = "SELECT * FROM sync_queue WHERE clientId = ? OR operationId = ? LIMIT 1";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, clientId);
    _argIndex = 2;
    _statement.bindString(_argIndex, clientId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<SyncQueueEntity>() {
      @Override
      @Nullable
      public SyncQueueEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfOperationId = CursorUtil.getColumnIndexOrThrow(_cursor, "operationId");
          final int _cursorIndexOfOrganizationId = CursorUtil.getColumnIndexOrThrow(_cursor, "organizationId");
          final int _cursorIndexOfEntityType = CursorUtil.getColumnIndexOrThrow(_cursor, "entityType");
          final int _cursorIndexOfAction = CursorUtil.getColumnIndexOrThrow(_cursor, "action");
          final int _cursorIndexOfClientId = CursorUtil.getColumnIndexOrThrow(_cursor, "clientId");
          final int _cursorIndexOfServerId = CursorUtil.getColumnIndexOrThrow(_cursor, "serverId");
          final int _cursorIndexOfIdempotencyKey = CursorUtil.getColumnIndexOrThrow(_cursor, "idempotencyKey");
          final int _cursorIndexOfPayloadJson = CursorUtil.getColumnIndexOrThrow(_cursor, "payloadJson");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfRetryCount = CursorUtil.getColumnIndexOrThrow(_cursor, "retryCount");
          final int _cursorIndexOfLastError = CursorUtil.getColumnIndexOrThrow(_cursor, "lastError");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final SyncQueueEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpOperationId;
            _tmpOperationId = _cursor.getString(_cursorIndexOfOperationId);
            final String _tmpOrganizationId;
            _tmpOrganizationId = _cursor.getString(_cursorIndexOfOrganizationId);
            final SyncQueueEntityType _tmpEntityType;
            _tmpEntityType = __SyncQueueEntityType_stringToEnum(_cursor.getString(_cursorIndexOfEntityType));
            final SyncQueueAction _tmpAction;
            _tmpAction = __SyncQueueAction_stringToEnum(_cursor.getString(_cursorIndexOfAction));
            final String _tmpClientId;
            if (_cursor.isNull(_cursorIndexOfClientId)) {
              _tmpClientId = null;
            } else {
              _tmpClientId = _cursor.getString(_cursorIndexOfClientId);
            }
            final String _tmpServerId;
            if (_cursor.isNull(_cursorIndexOfServerId)) {
              _tmpServerId = null;
            } else {
              _tmpServerId = _cursor.getString(_cursorIndexOfServerId);
            }
            final String _tmpIdempotencyKey;
            _tmpIdempotencyKey = _cursor.getString(_cursorIndexOfIdempotencyKey);
            final String _tmpPayloadJson;
            _tmpPayloadJson = _cursor.getString(_cursorIndexOfPayloadJson);
            final SyncQueueStatus _tmpStatus;
            _tmpStatus = __SyncQueueStatus_stringToEnum(_cursor.getString(_cursorIndexOfStatus));
            final int _tmpRetryCount;
            _tmpRetryCount = _cursor.getInt(_cursorIndexOfRetryCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _result = new SyncQueueEntity(_tmpOperationId,_tmpOrganizationId,_tmpEntityType,_tmpAction,_tmpClientId,_tmpServerId,_tmpIdempotencyKey,_tmpPayloadJson,_tmpStatus,_tmpRetryCount,_tmpLastError,_tmpCreatedAt,_tmpUpdatedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getOperationsByStatus(final String orgId, final SyncQueueStatus status,
      final int limit, final Continuation<? super List<SyncQueueEntity>> $completion) {
    final String _sql = "SELECT * FROM sync_queue WHERE organizationId = ? AND status = ? ORDER BY createdAt ASC LIMIT ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 3);
    int _argIndex = 1;
    _statement.bindString(_argIndex, orgId);
    _argIndex = 2;
    _statement.bindString(_argIndex, __SyncQueueStatus_enumToString(status));
    _argIndex = 3;
    _statement.bindLong(_argIndex, limit);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<SyncQueueEntity>>() {
      @Override
      @NonNull
      public List<SyncQueueEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfOperationId = CursorUtil.getColumnIndexOrThrow(_cursor, "operationId");
          final int _cursorIndexOfOrganizationId = CursorUtil.getColumnIndexOrThrow(_cursor, "organizationId");
          final int _cursorIndexOfEntityType = CursorUtil.getColumnIndexOrThrow(_cursor, "entityType");
          final int _cursorIndexOfAction = CursorUtil.getColumnIndexOrThrow(_cursor, "action");
          final int _cursorIndexOfClientId = CursorUtil.getColumnIndexOrThrow(_cursor, "clientId");
          final int _cursorIndexOfServerId = CursorUtil.getColumnIndexOrThrow(_cursor, "serverId");
          final int _cursorIndexOfIdempotencyKey = CursorUtil.getColumnIndexOrThrow(_cursor, "idempotencyKey");
          final int _cursorIndexOfPayloadJson = CursorUtil.getColumnIndexOrThrow(_cursor, "payloadJson");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfRetryCount = CursorUtil.getColumnIndexOrThrow(_cursor, "retryCount");
          final int _cursorIndexOfLastError = CursorUtil.getColumnIndexOrThrow(_cursor, "lastError");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<SyncQueueEntity> _result = new ArrayList<SyncQueueEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SyncQueueEntity _item;
            final String _tmpOperationId;
            _tmpOperationId = _cursor.getString(_cursorIndexOfOperationId);
            final String _tmpOrganizationId;
            _tmpOrganizationId = _cursor.getString(_cursorIndexOfOrganizationId);
            final SyncQueueEntityType _tmpEntityType;
            _tmpEntityType = __SyncQueueEntityType_stringToEnum(_cursor.getString(_cursorIndexOfEntityType));
            final SyncQueueAction _tmpAction;
            _tmpAction = __SyncQueueAction_stringToEnum(_cursor.getString(_cursorIndexOfAction));
            final String _tmpClientId;
            if (_cursor.isNull(_cursorIndexOfClientId)) {
              _tmpClientId = null;
            } else {
              _tmpClientId = _cursor.getString(_cursorIndexOfClientId);
            }
            final String _tmpServerId;
            if (_cursor.isNull(_cursorIndexOfServerId)) {
              _tmpServerId = null;
            } else {
              _tmpServerId = _cursor.getString(_cursorIndexOfServerId);
            }
            final String _tmpIdempotencyKey;
            _tmpIdempotencyKey = _cursor.getString(_cursorIndexOfIdempotencyKey);
            final String _tmpPayloadJson;
            _tmpPayloadJson = _cursor.getString(_cursorIndexOfPayloadJson);
            final SyncQueueStatus _tmpStatus;
            _tmpStatus = __SyncQueueStatus_stringToEnum(_cursor.getString(_cursorIndexOfStatus));
            final int _tmpRetryCount;
            _tmpRetryCount = _cursor.getInt(_cursorIndexOfRetryCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new SyncQueueEntity(_tmpOperationId,_tmpOrganizationId,_tmpEntityType,_tmpAction,_tmpClientId,_tmpServerId,_tmpIdempotencyKey,_tmpPayloadJson,_tmpStatus,_tmpRetryCount,_tmpLastError,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<SyncQueueEntity>> observeAllOperations(final String orgId) {
    final String _sql = "SELECT * FROM sync_queue WHERE organizationId = ? ORDER BY createdAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, orgId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"sync_queue"}, new Callable<List<SyncQueueEntity>>() {
      @Override
      @NonNull
      public List<SyncQueueEntity> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfOperationId = CursorUtil.getColumnIndexOrThrow(_cursor, "operationId");
          final int _cursorIndexOfOrganizationId = CursorUtil.getColumnIndexOrThrow(_cursor, "organizationId");
          final int _cursorIndexOfEntityType = CursorUtil.getColumnIndexOrThrow(_cursor, "entityType");
          final int _cursorIndexOfAction = CursorUtil.getColumnIndexOrThrow(_cursor, "action");
          final int _cursorIndexOfClientId = CursorUtil.getColumnIndexOrThrow(_cursor, "clientId");
          final int _cursorIndexOfServerId = CursorUtil.getColumnIndexOrThrow(_cursor, "serverId");
          final int _cursorIndexOfIdempotencyKey = CursorUtil.getColumnIndexOrThrow(_cursor, "idempotencyKey");
          final int _cursorIndexOfPayloadJson = CursorUtil.getColumnIndexOrThrow(_cursor, "payloadJson");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfRetryCount = CursorUtil.getColumnIndexOrThrow(_cursor, "retryCount");
          final int _cursorIndexOfLastError = CursorUtil.getColumnIndexOrThrow(_cursor, "lastError");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final int _cursorIndexOfUpdatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "updatedAt");
          final List<SyncQueueEntity> _result = new ArrayList<SyncQueueEntity>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final SyncQueueEntity _item;
            final String _tmpOperationId;
            _tmpOperationId = _cursor.getString(_cursorIndexOfOperationId);
            final String _tmpOrganizationId;
            _tmpOrganizationId = _cursor.getString(_cursorIndexOfOrganizationId);
            final SyncQueueEntityType _tmpEntityType;
            _tmpEntityType = __SyncQueueEntityType_stringToEnum(_cursor.getString(_cursorIndexOfEntityType));
            final SyncQueueAction _tmpAction;
            _tmpAction = __SyncQueueAction_stringToEnum(_cursor.getString(_cursorIndexOfAction));
            final String _tmpClientId;
            if (_cursor.isNull(_cursorIndexOfClientId)) {
              _tmpClientId = null;
            } else {
              _tmpClientId = _cursor.getString(_cursorIndexOfClientId);
            }
            final String _tmpServerId;
            if (_cursor.isNull(_cursorIndexOfServerId)) {
              _tmpServerId = null;
            } else {
              _tmpServerId = _cursor.getString(_cursorIndexOfServerId);
            }
            final String _tmpIdempotencyKey;
            _tmpIdempotencyKey = _cursor.getString(_cursorIndexOfIdempotencyKey);
            final String _tmpPayloadJson;
            _tmpPayloadJson = _cursor.getString(_cursorIndexOfPayloadJson);
            final SyncQueueStatus _tmpStatus;
            _tmpStatus = __SyncQueueStatus_stringToEnum(_cursor.getString(_cursorIndexOfStatus));
            final int _tmpRetryCount;
            _tmpRetryCount = _cursor.getInt(_cursorIndexOfRetryCount);
            final String _tmpLastError;
            if (_cursor.isNull(_cursorIndexOfLastError)) {
              _tmpLastError = null;
            } else {
              _tmpLastError = _cursor.getString(_cursorIndexOfLastError);
            }
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            final long _tmpUpdatedAt;
            _tmpUpdatedAt = _cursor.getLong(_cursorIndexOfUpdatedAt);
            _item = new SyncQueueEntity(_tmpOperationId,_tmpOrganizationId,_tmpEntityType,_tmpAction,_tmpClientId,_tmpServerId,_tmpIdempotencyKey,_tmpPayloadJson,_tmpStatus,_tmpRetryCount,_tmpLastError,_tmpCreatedAt,_tmpUpdatedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Flow<Integer> observeCountByStatus(final String orgId, final SyncQueueStatus status) {
    final String _sql = "SELECT COUNT(*) FROM sync_queue WHERE organizationId = ? AND status = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindString(_argIndex, orgId);
    _argIndex = 2;
    _statement.bindString(_argIndex, __SyncQueueStatus_enumToString(status));
    return CoroutinesRoom.createFlow(__db, false, new String[] {"sync_queue"}, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object getPendingCount(final String orgId,
      final Continuation<? super Integer> $completion) {
    final String _sql = "SELECT COUNT(*) FROM sync_queue WHERE organizationId = ? AND status = 'PENDING'";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, orgId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Integer>() {
      @Override
      @NonNull
      public Integer call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final Integer _result;
          if (_cursor.moveToFirst()) {
            final int _tmp;
            _tmp = _cursor.getInt(0);
            _result = _tmp;
          } else {
            _result = 0;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object getMetadata(final String orgId,
      final Continuation<? super SyncMetadataEntity> $completion) {
    final String _sql = "SELECT * FROM sync_metadata WHERE organizationId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, orgId);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<SyncMetadataEntity>() {
      @Override
      @Nullable
      public SyncMetadataEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfOrganizationId = CursorUtil.getColumnIndexOrThrow(_cursor, "organizationId");
          final int _cursorIndexOfLastDownloadCursor = CursorUtil.getColumnIndexOrThrow(_cursor, "lastDownloadCursor");
          final int _cursorIndexOfLastSyncTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncTimestamp");
          final int _cursorIndexOfLastSyncError = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncError");
          final SyncMetadataEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpOrganizationId;
            _tmpOrganizationId = _cursor.getString(_cursorIndexOfOrganizationId);
            final String _tmpLastDownloadCursor;
            if (_cursor.isNull(_cursorIndexOfLastDownloadCursor)) {
              _tmpLastDownloadCursor = null;
            } else {
              _tmpLastDownloadCursor = _cursor.getString(_cursorIndexOfLastDownloadCursor);
            }
            final long _tmpLastSyncTimestamp;
            _tmpLastSyncTimestamp = _cursor.getLong(_cursorIndexOfLastSyncTimestamp);
            final String _tmpLastSyncError;
            if (_cursor.isNull(_cursorIndexOfLastSyncError)) {
              _tmpLastSyncError = null;
            } else {
              _tmpLastSyncError = _cursor.getString(_cursorIndexOfLastSyncError);
            }
            _result = new SyncMetadataEntity(_tmpOrganizationId,_tmpLastDownloadCursor,_tmpLastSyncTimestamp,_tmpLastSyncError);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<SyncMetadataEntity> observeMetadata(final String orgId) {
    final String _sql = "SELECT * FROM sync_metadata WHERE organizationId = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindString(_argIndex, orgId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"sync_metadata"}, new Callable<SyncMetadataEntity>() {
      @Override
      @Nullable
      public SyncMetadataEntity call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfOrganizationId = CursorUtil.getColumnIndexOrThrow(_cursor, "organizationId");
          final int _cursorIndexOfLastDownloadCursor = CursorUtil.getColumnIndexOrThrow(_cursor, "lastDownloadCursor");
          final int _cursorIndexOfLastSyncTimestamp = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncTimestamp");
          final int _cursorIndexOfLastSyncError = CursorUtil.getColumnIndexOrThrow(_cursor, "lastSyncError");
          final SyncMetadataEntity _result;
          if (_cursor.moveToFirst()) {
            final String _tmpOrganizationId;
            _tmpOrganizationId = _cursor.getString(_cursorIndexOfOrganizationId);
            final String _tmpLastDownloadCursor;
            if (_cursor.isNull(_cursorIndexOfLastDownloadCursor)) {
              _tmpLastDownloadCursor = null;
            } else {
              _tmpLastDownloadCursor = _cursor.getString(_cursorIndexOfLastDownloadCursor);
            }
            final long _tmpLastSyncTimestamp;
            _tmpLastSyncTimestamp = _cursor.getLong(_cursorIndexOfLastSyncTimestamp);
            final String _tmpLastSyncError;
            if (_cursor.isNull(_cursorIndexOfLastSyncError)) {
              _tmpLastSyncError = null;
            } else {
              _tmpLastSyncError = _cursor.getString(_cursorIndexOfLastSyncError);
            }
            _result = new SyncMetadataEntity(_tmpOrganizationId,_tmpLastDownloadCursor,_tmpLastSyncTimestamp,_tmpLastSyncError);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }

  private String __SyncQueueEntityType_enumToString(@NonNull final SyncQueueEntityType _value) {
    switch (_value) {
      case CUSTOMER: return "CUSTOMER";
      case CATEGORY: return "CATEGORY";
      case PRODUCT: return "PRODUCT";
      case SALE: return "SALE";
      case PAYMENT: return "PAYMENT";
      case INVENTORY_ADJUSTMENT: return "INVENTORY_ADJUSTMENT";
      default: throw new IllegalArgumentException("Can't convert enum to string, unknown enum value: " + _value);
    }
  }

  private String __SyncQueueAction_enumToString(@NonNull final SyncQueueAction _value) {
    switch (_value) {
      case CREATE: return "CREATE";
      case UPDATE: return "UPDATE";
      case DELETE: return "DELETE";
      default: throw new IllegalArgumentException("Can't convert enum to string, unknown enum value: " + _value);
    }
  }

  private String __SyncQueueStatus_enumToString(@NonNull final SyncQueueStatus _value) {
    switch (_value) {
      case PENDING: return "PENDING";
      case PROCESSING: return "PROCESSING";
      case SYNCED: return "SYNCED";
      case CONFLICT: return "CONFLICT";
      case REJECTED: return "REJECTED";
      default: throw new IllegalArgumentException("Can't convert enum to string, unknown enum value: " + _value);
    }
  }

  private SyncQueueEntityType __SyncQueueEntityType_stringToEnum(@NonNull final String _value) {
    switch (_value) {
      case "CUSTOMER": return SyncQueueEntityType.CUSTOMER;
      case "CATEGORY": return SyncQueueEntityType.CATEGORY;
      case "PRODUCT": return SyncQueueEntityType.PRODUCT;
      case "SALE": return SyncQueueEntityType.SALE;
      case "PAYMENT": return SyncQueueEntityType.PAYMENT;
      case "INVENTORY_ADJUSTMENT": return SyncQueueEntityType.INVENTORY_ADJUSTMENT;
      default: throw new IllegalArgumentException("Can't convert value to enum, unknown value: " + _value);
    }
  }

  private SyncQueueAction __SyncQueueAction_stringToEnum(@NonNull final String _value) {
    switch (_value) {
      case "CREATE": return SyncQueueAction.CREATE;
      case "UPDATE": return SyncQueueAction.UPDATE;
      case "DELETE": return SyncQueueAction.DELETE;
      default: throw new IllegalArgumentException("Can't convert value to enum, unknown value: " + _value);
    }
  }

  private SyncQueueStatus __SyncQueueStatus_stringToEnum(@NonNull final String _value) {
    switch (_value) {
      case "PENDING": return SyncQueueStatus.PENDING;
      case "PROCESSING": return SyncQueueStatus.PROCESSING;
      case "SYNCED": return SyncQueueStatus.SYNCED;
      case "CONFLICT": return SyncQueueStatus.CONFLICT;
      case "REJECTED": return SyncQueueStatus.REJECTED;
      default: throw new IllegalArgumentException("Can't convert value to enum, unknown value: " + _value);
    }
  }
}
