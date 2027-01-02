package xyz.physis.mobile.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import android.content.Context
import androidx.room.*
import xyz.physis.mobile.model.Conversation
import xyz.physis.mobile.model.Message
import xyz.physis.mobile.model.Observation
import xyz.physis.mobile.model.CarriedObject
import xyz.physis.mobile.model.Alias
import xyz.physis.mobile.model.Intention
import xyz.physis.mobile.model.SavedView
import xyz.physis.mobile.model.Task

@Dao
interface ObservationDao {
    @Query("SELECT * FROM observations WHERE workspace = 'user' OR workspace IS NULL ORDER BY timestamp DESC")
    suspend fun getAll(): List<Observation>

    @Query("SELECT * FROM observations WHERE (workspace = 'user' OR workspace IS NULL) ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecent(limit: Int = 50): List<Observation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(observation: Observation)

    @Query("UPDATE observations SET kind = 'note' WHERE id = :id AND kind = 'observation' AND workspace = 'user'")
    suspend fun keepCapture(id: String)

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
interface CarryDao {
    @Query("SELECT * FROM carry ORDER BY addedAt DESC")
    suspend fun getAll(): List<CarriedObject>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CarriedObject)

    @Delete
    suspend fun delete(item: CarriedObject)

    @Query("DELETE FROM carry")
    suspend fun clear()
}





@Dao
interface SavedViewDao {
    @Query("SELECT * FROM saved_views ORDER BY createdAt DESC")
    suspend fun getAll(): List<SavedView>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: SavedView)

    @Query("DELETE FROM saved_views WHERE id = :id")
    suspend fun delete(id: String)
}



@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC")
    suspend fun getAll(): List<Task>

    @Query("SELECT * FROM tasks WHERE workspace = :ws ORDER BY updatedAt DESC")
    suspend fun getByWorkspace(ws: String): List<Task>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Task)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE tasks SET status = :status, updatedAt = :now WHERE id = :id")
    suspend fun setStatus(id: String, status: String, now: Long = System.currentTimeMillis())
}

@Dao
interface IntentionDao {
    @Query("SELECT * FROM intentions ORDER BY pausedAt DESC")
    suspend fun getAll(): List<Intention>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: Intention)

    @Delete
    suspend fun delete(item: Intention)

    @Query("DELETE FROM intentions")
    suspend fun clear()
}

@Dao
interface AliasDao {
    @Query("SELECT * FROM aliases ORDER BY createdAt DESC")
    suspend fun getAll(): List<Alias>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(alias: Alias)

    @Query("DELETE FROM aliases WHERE alias = :alias")
    suspend fun delete(alias: String)

    @Query("SELECT * FROM aliases WHERE alias = :alias COLLATE NOCASE LIMIT 1")
    suspend fun find(alias: String): Alias?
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
    entities = [Observation::class, Conversation::class, Message::class, CarriedObject::class, Alias::class, Intention::class, SavedView::class, Task::class],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun observationDao(): ObservationDao
    abstract fun carryDao(): CarryDao
    abstract fun aliasDao(): AliasDao
    abstract fun intentionDao(): IntentionDao
    abstract fun savedViewDao(): SavedViewDao
    abstract fun taskDao(): TaskDao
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
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6).build().also { INSTANCE = it }
            }
    }
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE observations ADD COLUMN workspace TEXT NOT NULL DEFAULT 'user'")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS carry (id TEXT NOT NULL PRIMARY KEY, kind TEXT NOT NULL, label TEXT NOT NULL, payload TEXT NOT NULL, provenance TEXT NOT NULL, addedAt INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS aliases (alias TEXT NOT NULL PRIMARY KEY, objectId TEXT NOT NULL, objectType TEXT NOT NULL, createdAt INTEGER NOT NULL)")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS intentions (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, collectedIds TEXT NOT NULL, pausedAt INTEGER NOT NULL)")
    }
}

val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS saved_views (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, query TEXT NOT NULL, kind TEXT NOT NULL, createdAt INTEGER NOT NULL)")
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS tasks (id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL, description TEXT NOT NULL, status TEXT NOT NULL, priority TEXT NOT NULL, workspace TEXT NOT NULL, linkedSessionId TEXT, blockedReason TEXT, createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL)")
    }
}
