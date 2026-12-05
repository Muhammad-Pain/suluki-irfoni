package tj.suluki.irfoni.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lesson_progress", primaryKeys = ["tariqa", "lessonNumber"])
data class LessonProgressEntity(
    val tariqa: String,
    val lessonNumber: Int,
    val count: Int,
    val completed: Boolean,
    val unlocked: Boolean,
    val updatedAt: Long,
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val date: String,
    val zikrCount: Int,
)

@Entity(tableName = "custom_wirds")
data class CustomWirdEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val target: Int,
    val sortOrder: Int,
)

@Entity(tableName = "wird_checks", primaryKeys = ["wirdId", "date"])
data class WirdCheckEntity(
    val wirdId: String,
    val date: String,
    val done: Boolean,
    val count: Int,
)

@Entity(tableName = "journal")
data class JournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long,
    val title: String,
    val body: String,
    val state: String,
    val tariqa: String,
    val lessonNumber: Int,
    val lessonTitle: String,
)

@Entity(tableName = "khatm_progress")
data class KhatmProgressEntity(
    @PrimaryKey val khatmId: String,
    val stepIndex: Int,
    val stepCount: Int,
    val completedTimes: Int,
)

/** Projection: how many wirds were done on a given day. */
data class DayDone(
    val date: String,
    val doneCount: Int,
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val title: String,
    val createdAt: Long,
)
