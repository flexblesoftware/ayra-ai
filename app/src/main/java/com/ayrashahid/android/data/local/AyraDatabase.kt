package com.ayrashahid.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(
    entities = [
        ConversationEntity::class,
        MessageEntity::class,
        MemoryEntity::class,
        PersonaEntity::class,
        SkillConfigEntity::class,
        ExecutionLogEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AyraDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun memoryDao(): MemoryDao
    abstract fun personaDao(): PersonaDao
    abstract fun skillDao(): SkillDao

    companion object {
        private const val DB_NAME = "ayra_local_memory.db"
        val ALL_MIGRATIONS: Array<Migration> = emptyArray()

        fun build(context: Context): AyraDatabase =
            Room.databaseBuilder(context.applicationContext, AyraDatabase::class.java, DB_NAME)
                .addMigrations(*ALL_MIGRATIONS)
                .build()
    }
}
