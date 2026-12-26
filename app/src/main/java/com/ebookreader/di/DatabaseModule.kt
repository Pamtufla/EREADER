package com.ebookreader.di

import com.ebookreader.data.local.db.HighlightDao
import com.ebookreader.data.local.db.AnnotationDao

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.Room
import com.ebookreader.data.local.db.AppDatabase
import com.ebookreader.data.local.db.BookDao
import com.ebookreader.data.local.db.BookmarkDao
import com.ebookreader.data.local.db.ReadingPreferencesDao
import com.ebookreader.data.local.db.ProgressDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.globalDataStore: DataStore<Preferences> by preferencesDataStore(name = "global_preferences")

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // Sin fallbackToDestructiveMigration: nunca se borran datos del usuario; los cambios de esquema exigen migración.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, "ebook_reader.db").build()

    @Provides
    fun provideBookDao(db: AppDatabase): BookDao = db.bookDao()

    @Provides
    fun provideProgressDao(db: AppDatabase): ProgressDao = db.progressDao()

    @Provides
    fun provideBookmarkDao(db: AppDatabase): BookmarkDao = db.bookmarkDao()

    @Provides
    fun provideHighlightDao(db: AppDatabase): HighlightDao = db.highlightDao()

    @Provides
    fun provideAnnotationDao(db: AppDatabase): AnnotationDao = db.annotationDao()

    @Provides
    fun provideReadingPreferencesDao(db: AppDatabase): ReadingPreferencesDao = db.readingPreferencesDao()

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> = context.globalDataStore
}
