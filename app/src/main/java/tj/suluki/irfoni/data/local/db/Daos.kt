package tj.suluki.irfoni.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM lesson_progress WHERE tariqa = :tariqa")
    fun observe(tariqa: String): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress")
    fun observeAll(): Flow<List<LessonProgressEntity>>

    @Query("SELECT * FROM lesson_progress WHERE tariqa = :tariqa")
    suspend fun getAll(tariqa: String): List<LessonProgressEntity>

    @Upsert
    suspend fun upsert(entity: LessonProgressEntity)

    @Query("DELETE FROM lesson_progress WHERE tariqa = :tariqa")
    suspend fun clear(tariqa: String)

    @Query("DELETE FROM lesson_progress")
    suspend fun clearAll()
}

@Dao
interface StatsDao {
    @Query("SELECT * FROM daily_stats WHERE date = :date")
    fun observe(date: String): Flow<DailyStatEntity?>

    @Query("SELECT COALESCE(SUM(zikrCount), 0) FROM daily_stats")
    fun observeTotal(): Flow<Int>

    @Query("SELECT * FROM daily_stats ORDER BY date DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<DailyStatEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(entity: DailyStatEntity)

    @Query("UPDATE daily_stats SET zikrCount = MAX(0, zikrCount + :delta) WHERE date = :date")
    suspend fun add(date: String, delta: Int)
}

@Dao
interface WirdDao {
    @Query("SELECT * FROM custom_wirds ORDER BY sortOrder")
    fun observeCustom(): Flow<List<CustomWirdEntity>>

    @Upsert
    suspend fun upsertCustom(entity: CustomWirdEntity)

    @Query("DELETE FROM custom_wirds WHERE id = :id")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM wird_checks WHERE wirdId = :id")
    suspend fun deleteChecksFor(id: String)

    @Query("SELECT * FROM wird_checks WHERE date = :date")
    fun observeChecks(date: String): Flow<List<WirdCheckEntity>>

    @Query("SELECT * FROM wird_checks WHERE wirdId = :id AND date = :date")
    suspend fun getCheck(id: String, date: String): WirdCheckEntity?

    @Upsert
    suspend fun upsertCheck(entity: WirdCheckEntity)

    @Query("SELECT date, COUNT(*) AS doneCount FROM wird_checks WHERE done = 1 GROUP BY date ORDER BY date DESC LIMIT 400")
    fun observeDoneDays(): Flow<List<DayDone>>
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<JournalEntity>>

    @Query("SELECT * FROM journal WHERE id = :id")
    suspend fun get(id: Long): JournalEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: JournalEntity): Long

    @Query("DELETE FROM journal WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface KhatmDao {
    @Query("SELECT * FROM khatm_progress")
    fun observeAll(): Flow<List<KhatmProgressEntity>>

    @Query("SELECT * FROM khatm_progress WHERE khatmId = :id")
    fun observe(id: String): Flow<KhatmProgressEntity?>

    @Query("SELECT * FROM khatm_progress WHERE khatmId = :id")
    suspend fun get(id: String): KhatmProgressEntity?

    @Upsert
    suspend fun upsert(entity: KhatmProgressEntity)

    @Query("DELETE FROM khatm_progress WHERE khatmId = :id")
    suspend fun delete(id: String)
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FavoriteEntity>>

    @Query("SELECT id FROM favorites")
    fun observeIds(): Flow<List<String>>

    @Upsert
    suspend fun upsert(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String)
}
