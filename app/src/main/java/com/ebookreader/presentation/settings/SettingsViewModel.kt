package com.ebookreader.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ebookreader.domain.model.FileAvailability
import com.ebookreader.domain.model.GlobalPreferences
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.domain.model.SortField
import com.ebookreader.domain.model.ThemeChoice
import com.ebookreader.domain.repository.BookRepository
import com.ebookreader.domain.repository.PreferencesRepository
import com.ebookreader.domain.usecase.ManageBookUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val preferences: GlobalPreferences = GlobalPreferences(),
    val bookCount: Int = 0,
    val unavailableCount: Int = 0,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val preferences: PreferencesRepository,
    bookRepository: BookRepository,
    private val manageBook: ManageBookUseCase,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = combine(
        preferences.preferences, bookRepository.observeBooks(),
    ) { prefs, books ->
        SettingsUiState(
            preferences = prefs,
            bookCount = books.size,
            unavailableCount = books.count { it.availability == FileAvailability.Unavailable },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(value: ThemeChoice) { viewModelScope.launch { preferences.setTheme(value) } }
    fun setReduceAnimations(value: Boolean) { viewModelScope.launch { preferences.setReduceAnimations(value) } }
    fun setLibraryView(value: LibraryViewMode) { viewModelScope.launch { preferences.setLibraryView(value) } }
    fun setSort(field: SortField, ascending: Boolean) { viewModelScope.launch { preferences.setSort(field, ascending) } }
    fun checkFiles() { viewModelScope.launch { manageBook.refreshAvailability() } }
}
