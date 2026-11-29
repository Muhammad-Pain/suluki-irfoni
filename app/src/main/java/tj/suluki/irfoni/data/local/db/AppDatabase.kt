package tj.suluki.irfoni.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LessonProgressEntity::class,
        DailyStatEntity::class,
        CustomWirdEntity::class,
        WirdCheckEntity::class,
        JournalEntity::class,
        KhatmProgressEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao
    abstract fun statsDao(): StatsDao
    abstract fun wirdDao(): WirdDao
    abstract fun journalDao(): JournalDao
    abstract fun khatmDao(): KhatmDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "suluk.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
