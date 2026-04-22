package com.prismsoft.watchit.di

import android.content.Context
import androidx.room.Room
import com.prismsoft.watchit.data.local.SessionDao
import com.prismsoft.watchit.data.local.WatchItDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): WatchItDatabase {
        return Room.databaseBuilder(
            context,
            WatchItDatabase::class.java,
            "watchit_db"
        ).build()
    }

    @Provides
    fun provideSessionDao(database: WatchItDatabase): SessionDao {
        return database.sessionDao()
    }
}
