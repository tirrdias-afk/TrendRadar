package kz.trendradar.app.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kz.trendradar.app.R
import kz.trendradar.app.data.Palette
import kz.trendradar.app.data.Settings
import kz.trendradar.app.data.ThemeMode
import kz.trendradar.app.digest.DigestScheduler
import kz.trendradar.app.ui.common.label
import kz.trendradar.app.ui.theme.preview

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(settings: Settings, onDismiss: () -> Unit) {
    val appearance by settings.appearance.collectAsStateWithLifecycle()
    val isRussian = LocalConfiguration.current.locales[0].language == "ru"
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, bottom = 32.dp)) {
            Title(stringResource(R.string.theme))
            Segments(
                options = listOf(R.string.theme_system, R.string.theme_light, R.string.theme_dark).map { stringResource(it) },
                selected = appearance.mode.ordinal,
                onSelect = { settings.setAppearance(appearance.copy(mode = ThemeMode.entries[it])) },
            )

            Title(stringResource(R.string.palette))
            val dark = MaterialTheme.colorScheme.background.red < 0.5f
            FlowRow(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Palette.entries.forEach { palette ->
                    Swatch(palette, palette == appearance.palette, dark) {
                        settings.setAppearance(appearance.copy(palette = palette))
                    }
                }
            }
            SwitchRow(stringResource(R.string.pure_black), stringResource(R.string.pure_black_hint), appearance.pureBlack) {
                settings.setAppearance(appearance.copy(pureBlack = it))
            }

            val showGlobe by settings.showGlobe.collectAsStateWithLifecycle()
            SwitchRow(stringResource(R.string.globe_setting), stringResource(R.string.globe_setting_hint), showGlobe, settings::setShowGlobe)

            Title(stringResource(R.string.language))
            Segments(
                options = listOf("Қазақша", "Русский"),
                selected = if (isRussian) 1 else 0,
                onSelect = { setLanguage(if (it == 1) "ru" else "kk") },
            )

            Title(stringResource(R.string.digest))
            DigestSetting(settings)
        }
    }
}

@Composable
private fun DigestSetting(settings: Settings) {
    val context = LocalContext.current
    val enabled by settings.digest.collectAsStateWithLifecycle()
    var denied by remember { mutableStateOf(false) }
    var afterPermission by remember { mutableStateOf({}) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) afterPermission()
    }
    // Android 13-тен бастап хабарлама үшін пайдаланушының рұқсаты керек.
    val withPermission: (() -> Unit) -> Unit = { action ->
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            afterPermission = action
            launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            denied = false
            action()
        }
    }

    SwitchRow(stringResource(R.string.digest_switch), stringResource(R.string.digest_hint), enabled) { on ->
        if (on) {
            withPermission {
                settings.setDigest(true)
                DigestScheduler.enable(context.applicationContext)
            }
        } else {
            settings.setDigest(false)
            DigestScheduler.disable(context.applicationContext)
        }
    }
    TextButton({ withPermission { DigestScheduler.runNow(context.applicationContext) } }) {
        Text(stringResource(R.string.digest_now))
    }
    if (denied) {
        Text(
            stringResource(R.string.digest_denied),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private fun setLanguage(tag: String) =
    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))

@Composable
private fun Title(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp, bottom = 10.dp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Segments(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, text ->
            SegmentedButton(
                selected = index == selected,
                onClick = { onSelect(index) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
            ) { Text(text, textAlign = TextAlign.Center) }
        }
    }
}

@Composable
private fun Swatch(palette: Palette, selected: Boolean, dark: Boolean, onClick: () -> Unit) {
    val name = stringResource(palette.label)
    Column(
        Modifier.width(60.dp).selectable(selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val ring = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
        Box(
            Modifier.size(48.dp).border(if (selected) 3.dp else 1.dp, ring, CircleShape).padding(6.dp)
                .background(palette.preview(dark), CircleShape)
                .semantics { contentDescription = name },
        )
        Text(name, style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun SwitchRow(title: String, hint: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = null)
    }
}
