package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.local.dao.AutomationDao
import com.example.data.local.dao.CategoryDao
import com.example.data.local.dao.ConversationDao
import com.example.data.local.dao.MessageDao
import com.example.data.local.dao.NotificationLogDao
import com.example.data.local.dao.ScheduledSmsDao
import com.example.data.local.dao.SpamRuleDao
import com.example.data.local.dao.TemplateDao
import com.example.data.local.dao.ThemeDao
import com.example.data.local.entity.AutomationLogEntity
import com.example.data.local.entity.AutomationRuleEntity
import com.example.data.local.entity.CategoryEntity
import com.example.data.local.entity.ConversationEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.NotificationLogEntity
import com.example.data.local.entity.ScheduledSmsEntity
import com.example.data.local.entity.SpamRuleEntity
import com.example.data.local.entity.TemplateEntity
import com.example.data.local.entity.ThemeEntity
import com.example.domain.category.DefaultCategories
import com.example.domain.theme.BuiltInThemes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        CategoryEntity::class,
        SpamRuleEntity::class,
        AutomationRuleEntity::class,
        AutomationLogEntity::class,
        NotificationLogEntity::class,
        ScheduledSmsEntity::class,
        TemplateEntity::class,
        ThemeEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SonicDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao
    abstract fun categoryDao(): CategoryDao
    abstract fun spamRuleDao(): SpamRuleDao
    abstract fun automationDao(): AutomationDao
    abstract fun notificationLogDao(): NotificationLogDao
    abstract fun scheduledSmsDao(): ScheduledSmsDao
    abstract fun templateDao(): TemplateDao
    abstract fun themeDao(): ThemeDao

    companion object {
        @Volatile
        private var INSTANCE: SonicDatabase? = null

        fun getInstance(context: Context): SonicDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): SonicDatabase {
            return Room.databaseBuilder(
                appContext,
                SonicDatabase::class.java,
                "sonic_sms.db"
            )
                .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                .addCallback(object : Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(getInstance(appContext))
                        }
                    }

                    override fun onOpen(db: SupportSQLiteDatabase) {
                        super.onOpen(db)
                        // Bound SQLite page cache to ~1 MB to minimize native heap footprint on low-RAM devices
                        runCatching { db.execSQL("PRAGMA cache_size = -1000") }
                    }
                })
                .build()
        }

        suspend fun seedInitialData(db: SonicDatabase) {
            if (db.categoryDao().getAllSnapshot().isEmpty()) {
                db.categoryDao().upsertAll(DefaultCategories.all)
                db.themeDao().upsertAll(BuiltInThemes.allEntities())
                db.templateDao().insertAll(
                    listOf(
                        TemplateEntity(title = "On my way", body = "On my way! Be there in 10 minutes.", isQuickReply = true),
                        TemplateEntity(title = "Call back", body = "In a meeting right now. I'll call you back shortly.", isQuickReply = true),
                        TemplateEntity(title = "Thanks!", body = "Got it, thank you!", isQuickReply = true),
                        TemplateEntity(title = "Confirm OTP", body = "I received the verification code and completed login.", isQuickReply = false)
                    )
                )
            }
        }
    }
}
