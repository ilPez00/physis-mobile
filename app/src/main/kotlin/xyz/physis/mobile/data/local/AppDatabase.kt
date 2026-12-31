package xyz.physis.mobile.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import android.content.Context
import androidx.room.*
import xyz.physis.mobile.model.Conversation
import xyz.physis.mobile.model.Message
import xyz.physis.mobile.model.Observation

@Dao
interface ObservationDao {
    @Query("SELECT * FROM observations WHERE workspace = 'user' OR workspace IS NULL ORDER BY timestamp DESC")
    suspend fun getAll(): List<Observation>

    @Query("SELECT * FROM observations WHERE (workspace = 'user' OR workspace IS NULL) ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 50): List<Observation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(observation: Observation)

    @Delete
    suspend fun delete(observation: Observation)

    @Query("SELECT * FROM observations WHERE (workspace = 'user' OR workspace IS NULL) AND content LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    suspend fun search(query: String): List<Observation>

    @Query("UPDATE observations SET synced = 1, remoteId = :remoteId WHERE id = :id")
    suspend fun markSynced(id: String, remoteId: String)

    @Query("SELECT COUNT(*) FROM observations")
    suspend fun count(): Int

    @Query("DELETE FROM observations WHERE workspace = 'demo'")
    suspend fun deleteDemo()

    @Query("SELECT COUNT(*) FROM observations WHERE workspace = 'demo'")
    suspend fun countDemo(): Int
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Conversation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(conversation: Conversation)

    @Delete
    suspend fun delete(conversation: Conversation)

    @Query("UPDATE conversations SET updatedAt = :time WHERE id = :id")
    suspend fun touch(id: String, time: Long = System.currentTimeMillis())
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :convId ORDER BY timestamp ASC")
    suspend fun getForConversation(convId: String): List<Message>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(message: Message)

    @Query("DELETE FROM messages WHERE conversationId = :convId")
    suspend fun deleteForConversation(convId: String)
}

@Database(
    entities = [Observation::class, Conversation::class, Message::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun observationDao(): ObservationDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "physis-mobile.db"
                ).addMigrations(MIGRATION_1_2).build().also { INSTANCE = it }
            }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE observations ADD COLUMN workspace TEXT NOT NULL DEFAULT 'user'")
    }
}
