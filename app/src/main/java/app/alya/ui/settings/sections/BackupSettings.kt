package app.alya.ui.settings.sections

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.alya.R
import app.alya.ui.settings.SettingsBackupGroup
import app.alya.ui.settings.SettingsScaffold

/** Settings backup (issue #951, PR #972): its own page on the Settings list, above About, where
 *  someone moving to a new phone looks for it. */
@Composable
internal fun BackupSettingsScreen(onBack: () -> Unit) {
    SettingsScaffold(stringResource(R.string.settings_backup_title), onBack) { topRow ->
        Spacer(Modifier.height(4.dp))
        SettingsBackupGroup(topRow)
    }
}
