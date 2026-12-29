package com.example.core.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY name COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders")
    suspend fun getAll(): List<FolderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(folder: FolderEntity): Long

    @Update
    suspend fun update(folder: FolderEntity)

    @Delete
    suspend fun delete(folder: FolderEntity)
}

@Dao
interface DocumentDao {
    @Query("SELECT * FROM documents ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents")
    suspend fun getAll(): List<DocumentEntity>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    fun observeById(id: Long): Flow<DocumentEntity?>

    @Query("SELECT * FROM documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DocumentEntity?

    @Query("SELECT * FROM documents WHERE lastOpenedAt IS NOT NULL ORDER BY lastOpenedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 10): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE isFavorite = 1 ORDER BY COALESCE(lastOpenedAt, addedAt) DESC")
    fun observeFavorites(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents ORDER BY addedAt DESC LIMIT :limit")
    fun observeRecentlyImported(limit: Int = 10): Flow<List<DocumentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(doc: DocumentEntity): Long

    @Update
    suspend fun update(doc: DocumentEntity)

    @Query("UPDATE documents SET lastPage = :page, readingProgress = :progress, lastOpenedAt = :timestamp WHERE id = :docId")
    suspend fun updateProgress(docId: Long, page: Int, progress: Float, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE documents SET isFavorite = :favorite WHERE id = :docId")
    suspend fun setFavorite(docId: Long, favorite: Boolean)

    @Query("UPDATE documents SET title = :title WHERE id = :docId")
    suspend fun rename(docId: Long, title: String)

    @Query("UPDATE documents SET folderId = :folderId WHERE id = :docId")
    suspend fun moveToFolder(docId: Long, folderId: Long?)

    @Query("UPDATE documents SET totalReadTimeSeconds = totalReadTimeSeconds + :deltaSeconds WHERE id = :docId")
    suspend fun addReadTime(docId: Long, deltaSeconds: Long)

    @Query("UPDATE documents SET thumbnailPath = :thumbnailPath WHERE id = :docId")
    suspend fun updateThumbnail(docId: Long, thumbnailPath: String)

    @Query("DELETE FROM documents WHERE id = :docId")
    suspend fun deleteById(docId: Long)
}

@Dao
interface BookmarkDao {
    @Query("SELECT * FROM bookmarks WHERE documentId = :docId ORDER BY pageIndex ASC")
    fun observeForDocument(docId: Long): Flow<List<BookmarkEntity>>

    @Query("SELECT * FROM bookmarks")
    suspend fun getAll(): List<BookmarkEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(bookmark: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE documentId = :docId AND pageIndex = :pageIndex")
    suspend fun deleteByPage(docId: Long, pageIndex: Int)

    @Delete
    suspend fun delete(bookmark: BookmarkEntity)
}

@Dao
interface AnnotationDao {
    @Query("SELECT * FROM annotations WHERE documentId = :docId ORDER BY createdAt ASC")
    fun observeForDocument(docId: Long): Flow<List<AnnotationEntity>>

    @Query("SELECT * FROM annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
    suspend fun getForDocument(docId: Long): List<AnnotationEntity>

    @Query("SELECT * FROM annotations")
    suspend fun getAll(): List<AnnotationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(annotation: AnnotationEntity): Long

    @Query("DELETE FROM annotations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM annotations WHERE documentId = :docId")
    suspend fun deleteAllForDocument(docId: Long)
}

@Dao
interface ReadingSessionDao {
    @Query("SELECT COALESCE(SUM(pagesViewed), 0) FROM reading_sessions")
    fun observeTotalPagesRead(): Flow<Int>

    @Query("SELECT COALESCE(SUM(durationSeconds), 0) FROM reading_sessions")
    fun observeTotalDurationSeconds(): Flow<Long>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: ReadingSessionEntity): Long
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages WHERE documentId = :docId ORDER BY timestamp ASC")
    fun observeForDocument(docId: Long): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: AiMessageEntity): Long

    @Query("DELETE FROM ai_messages WHERE documentId = :docId")
    suspend fun clearForDocument(docId: Long)
}

@Dao
interface SignatureDao {
    @Query("SELECT * FROM signatures ORDER BY lastUsedAt DESC, createdAt DESC")
    fun observeAll(): Flow<List<SignatureEntity>>

    @Query("SELECT * FROM signatures WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SignatureEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(signature: SignatureEntity): Long

    @Query("UPDATE signatures SET lastUsedAt = :timestamp WHERE id = :id")
    suspend fun markUsed(id: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE signatures SET label = :label WHERE id = :id")
    suspend fun rename(id: Long, label: String)

    @Delete
    suspend fun delete(signature: SignatureEntity)
}
