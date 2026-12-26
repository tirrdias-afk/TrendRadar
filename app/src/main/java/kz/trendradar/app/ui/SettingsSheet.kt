package kz.trendradar.app.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.R
import kz.trendradar.app.data.Settings
import kz.trendradar.app.data.ThemeMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(settings: Settings, onDismiss: () -> Unit) {
    val theme by settings.theme.collectAsStateWithLifecycle()
    val isRussian = LocalConfiguration.current.locales[0].language == "ru"
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Group(stringResource(R.string.language)) {
                Option("Қазақша", !isRussian) { setLanguage("kk") }
                Option("Русский", isRussian) { setLanguage("ru") }
            }
            Group(stringResource(R.string.theme)) {
                Option(stringResource(R.string.theme_system), theme == ThemeMode.SYSTEM) { settings.setTheme(ThemeMode.SYSTEM) }
                Option(stringResource(R.string.theme_light), theme == ThemeMode.LIGHT) { settings.setTheme(ThemeMode.LIGHT) }
                Option(stringResource(R.string.theme_dark), theme == ThemeMode.DARK) { settings.setTheme(ThemeMode.DARK) }
            }
        }
    }
}

private fun setLanguage(tag: String) =
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
    Column(Modifier.selectableGroup().padding(bottom = 12.dp)) { content() }
}

@Composable
private fun Option(text: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        RadioButton(selected, onClick = null)
    }
}
