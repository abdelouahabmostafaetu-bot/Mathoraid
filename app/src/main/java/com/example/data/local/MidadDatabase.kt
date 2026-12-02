package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ProviderProfileEntity::class,
        ConversationEntity::class,
        MessageEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MidadDatabase : RoomDatabase() {
    abstract fun providerProfileDao(): ProviderProfileDao
    abstract fun conversationDao(): ConversationDao
    abstract fun messageDao(): MessageDao

    companion object {
        @Volatile
        private var INSTANCE: MidadDatabase? = null

        fun getInstance(context: Context): MidadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MidadDatabase::class.java,
                    "midad_studio.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
