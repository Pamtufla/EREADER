package com.ebookreader.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookEntity::class,
        ReadingProgressEntity::class,
        BookmarkEntity::class,
        HighlightEntity::class,
        AnnotationEntity::class,
        CollectionEntity::class,
        CollectionBookEntity::class,
        ReadingPreferencesEntity::class,
        ReadingSessionEntity::class,
        ReadingGoalEntity::class,
        CustomFontEntity::class,
        OcrDocumentEntity::class,
        OcrPageEntity::class,
        BackupRecordEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun progressDao(): ProgressDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun highlightDao(): HighlightDao
    abstract fun annotationDao(): AnnotationDao
    abstract fun readingPreferencesDao(): ReadingPreferencesDao
}
