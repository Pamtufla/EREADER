package com.ebookreader.data.local.prefs

import androidx.datastore.preferences.core.floatPreferencesKey

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ebookreader.domain.model.GlobalPreferences
import com.ebookreader.data.local.TypographyCodec
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.domain.model.ReaderTypography
import com.ebookreader.domain.model.SortField
import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private object Keys {
    val THEME = stringPreferencesKey("theme")
    val REDUCE_ANIMATIONS = booleanPreferencesKey("reduce_animations")
    val LIBRARY_VIEW = stringPreferencesKey("library_view")
    val SORT_FIELD = stringPreferencesKey("sort_field")
    val SORT_ASCENDING = booleanPreferencesKey("sort_ascending")
    val READER_FONT_SCALE = doublePreferencesKey("reader_font_scale")
    val READER_SCROLL = booleanPreferencesKey("reader_scroll")
    val READER_TYPOGRAPHY = stringPreferencesKey("reader_typography")
    val READER_BRIGHTNESS = floatPreferencesKey("reader_brightness")
}

private inline fun <reified E : Enum<E>> String?.toEnumOr(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
    private val store: DataStore<Preferences>,
) : PreferencesRepository {

    override val preferences: Flow<GlobalPreferences> = store.data
        .catch { error ->
            if (error is IOException) emit(emptyPreferences()) else throw error
        }
        .map { p ->
            GlobalPreferences(
                theme = p[Keys.THEME].toEnumOr(ThemeChoice.System),
                reduceAnimations = p[Keys.REDUCE_ANIMATIONS] ?: false,
                libraryView = p[Keys.LIBRARY_VIEW].toEnumOr(LibraryViewMode.Grid),
                sortField = p[Keys.SORT_FIELD].toEnumOr(SortField.AddedAt),
                sortAscending = p[Keys.SORT_ASCENDING] ?: false,
                // Si aún no hay tipografía guardada, se aprovechan los ajustes sencillos de la versión anterior.
                readerTypography = TypographyCodec.decode(p[Keys.READER_TYPOGRAPHY]) ?: ReaderTypography(
                    fontScale = p[Keys.READER_FONT_SCALE] ?: 1.0,
                    scroll = p[Keys.READER_SCROLL] ?: false,
                ),
                readerBrightness = p[Keys.READER_BRIGHTNESS] ?: -1f,
            )
        }

    override suspend fun setTheme(value: ThemeChoice) {
        store.edit { it[Keys.THEME] = value.name }
    }

    override suspend fun setReduceAnimations(value: Boolean) {
        store.edit { it[Keys.REDUCE_ANIMATIONS] = value }
    }

    override suspend fun setLibraryView(value: LibraryViewMode) {
        store.edit { it[Keys.LIBRARY_VIEW] = value.name }
    }

    override suspend fun setSort(field: SortField, ascending: Boolean) {
        store.edit {
            it[Keys.SORT_FIELD] = field.name
            it[Keys.SORT_ASCENDING] = ascending
        }
    }

    override suspend fun setReaderTypography(value: ReaderTypography) {
        store.edit { it[Keys.READER_TYPOGRAPHY] = TypographyCodec.encode(value) }
    }

    override suspend fun setReaderBrightness(value: Float) {
        store.edit { it[Keys.READER_BRIGHTNESS] = value }
    }
}
