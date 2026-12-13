package com.ferdyhape.nearly.ui.profile

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.core.os.LocaleListCompat
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.DialogButtons
import com.ferdyhape.nearly.ui.components.DialogTitle
import com.ferdyhape.nearly.ui.components.NearlyDialog
import com.ferdyhape.nearly.ui.components.SettingRow
import com.ferdyhape.nearly.ui.theme.Dimens

/** The app's language: follow the phone, or one of the two we ship. Stored by AndroidX per-app locales. */
private enum class AppLanguage(
    val tags: String,
) {
    System(""),
    English("en"),
    Indonesian("in"),
}

private fun currentLanguage(): AppLanguage {
    val tag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    return when {
        tag.isEmpty() -> AppLanguage.System
        tag.startsWith("in") || tag.startsWith("id") -> AppLanguage.Indonesian
        else -> AppLanguage.English
    }
}

@Composable
private fun AppLanguage.label(): String =
    when (this) {
        AppLanguage.System -> stringResource(R.string.language_system)
        AppLanguage.English -> stringResource(R.string.language_english)
        AppLanguage.Indonesian -> stringResource(R.string.language_indonesian)
    }

/** Profile row that opens the language dialog; picking a language recreates the activity. */
@Composable
fun LanguageRow(modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    val current = currentLanguage()
    SettingRow(
        icon = Icons.Default.Language,
        title = stringResource(R.string.language_title),
        subtitle = current.label(),
        modifier =
            modifier.clickable(
                onClickLabel = stringResource(R.string.language_title),
                role = Role.Button,
            ) { open = true },
    )
    if (open) {
        LanguageDialog(current, onDismiss = { open = false })
    }
}

@Composable
private fun LanguageDialog(
    current: AppLanguage,
    onDismiss: () -> Unit,
) {
    NearlyDialog(onDismiss = onDismiss) {
        DialogTitle(stringResource(R.string.language_title))
        AppLanguage.entries.forEach { language ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = Dimens.MinTouch)
                        .semantics { role = Role.RadioButton }
                        .clickable {
                            onDismiss()
                            if (language != current) {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(language.tags),
                                )
                            }
                        }.padding(horizontal = Dimens.GapTight),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RadioButton(selected = language == current, onClick = null)
                Text(
                    language.label(),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = Dimens.GapField),
                )
            }
        }
        DialogButtons {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.pairing_cancel)) }
        }
    }
}
