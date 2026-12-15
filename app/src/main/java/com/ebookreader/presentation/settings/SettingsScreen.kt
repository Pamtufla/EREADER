package com.ebookreader.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ebookreader.domain.model.LibraryViewMode
import com.ebookreader.domain.model.SortField
import com.ebookreader.presentation.common.toChoice
import com.ebookreader.presentation.common.toThemeMode
import com.ebookreader.ui.components.AppDivider
import com.ebookreader.ui.components.AppSwitch
import com.ebookreader.ui.components.AppTab
import com.ebookreader.ui.components.AppTextAction
import com.ebookreader.ui.components.ThemeSelector
import com.ebookreader.ui.components.topAndSideInsets
import com.ebookreader.ui.theme.AppTheme
import com.ebookreader.ui.theme.Spacing

@Composable
fun SettingsScreen(viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs = state.preferences
    val colors = AppTheme.colors

    Column(Modifier.fillMaxSize().background(colors.background).topAndSideInsets()) {
        Column(Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.md)) {
            Text("Ajustes", style = AppTheme.typography.display, color = colors.textPrimary)
        }
        AppDivider()

        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg, vertical = Spacing.md),
        ) {
            Section("Apariencia")
            Text("Tema", style = AppTheme.typography.body, color = colors.textPrimary)
            ThemeSelector(prefs.theme.toThemeMode()) { viewModel.setTheme(it.toChoice()) }
            Spacer(Modifier.height(Spacing.sm))
            SwitchRow(
                title = "Reducir animaciones",
                subtitle = "Además del ajuste de accesibilidad de Android, que la app ya respeta.",
                checked = prefs.reduceAnimations,
                onChange = viewModel::setReduceAnimations,
            )

            Section("Biblioteca")
            Text("Vista", style = AppTheme.typography.body, color = colors.textPrimary)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                LibraryViewMode.entries.forEach { mode ->
                    AppTab(mode.label, mode == prefs.libraryView, { viewModel.setLibraryView(mode) })
                }
            }
            Spacer(Modifier.height(Spacing.sm))
            Text("Orden", style = AppTheme.typography.body, color = colors.textPrimary)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                SortField.entries.forEach { field ->
                    AppTab(field.label, field == prefs.sortField, { viewModel.setSort(field, prefs.sortAscending) })
                }
            }
            SwitchRow(
                title = "Orden ascendente",
                subtitle = null,
                checked = prefs.sortAscending,
                onChange = { viewModel.setSort(prefs.sortField, it) },
            )

            Section("Almacenamiento")
            Text(
                text = "Tus libros se leen directamente desde donde están guardados. La app no los copia ni los modifica.",
                style = AppTheme.typography.body,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(Spacing.sm))
            InfoRow("Libros en la biblioteca", "${state.bookCount}")
            InfoRow("Archivos no disponibles", "${state.unavailableCount}")
            AppTextAction("Comprobar archivos", { viewModel.checkFiles() })

            Section("Privacidad")
            Text(
                text = "Esta app funciona sin conexión: no tiene permiso de Internet, no usa cuentas ni envía ningún dato.",
                style = AppTheme.typography.body,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(Spacing.xl))
        }
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(Spacing.lg))
    Text(title, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
    Spacer(Modifier.height(Spacing.xs))
    AppDivider()
    Spacer(Modifier.height(Spacing.sm))
}

@Composable
private fun SwitchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = AppTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = AppTheme.typography.body, color = colors.textPrimary)
            if (subtitle != null) {
                Text(subtitle, style = AppTheme.typography.caption, color = colors.textSecondary)
            }
        }
        AppSwitch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = AppTheme.colors
    Row(Modifier.fillMaxWidth().padding(vertical = Spacing.xs)) {
        Text(label, modifier = Modifier.weight(1f), style = AppTheme.typography.body, color = colors.textPrimary)
        Text(value, style = AppTheme.typography.body, color = colors.textSecondary)
    }
}
