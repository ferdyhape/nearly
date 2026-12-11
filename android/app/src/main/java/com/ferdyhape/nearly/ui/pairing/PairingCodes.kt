package com.ferdyhape.nearly.ui.pairing

import android.content.ClipData
import android.os.PersistableBundle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.ferdyhape.nearly.R
import com.ferdyhape.nearly.ui.components.ChipKind
import com.ferdyhape.nearly.ui.components.ToastViewModel
import com.ferdyhape.nearly.ui.theme.CodeTextStyle
import com.ferdyhape.nearly.ui.theme.Dimens
import com.ferdyhape.nearly.ui.theme.RecoveryKeyTextStyle
import kotlinx.coroutines.launch

private const val LOW_SECONDS = 60L
private const val IS_SENSITIVE_EXTRA = "android.content.extra.IS_SENSITIVE"
private const val KEY_GROUP_SIZE = 4
private const val KEY_GROUPS_PER_LINE = 4

/** Four groups of four per line (display only; copy keeps the raw key). */
private fun String.groupedForReading(): String =
    chunked(KEY_GROUP_SIZE).chunked(KEY_GROUPS_PER_LINE).joinToString("\n") { it.joinToString(" ") }

/** The mockup's `.keybox`: the recovery key on a soft panel, in groups. */
@Composable
fun RecoveryKeyBox(
    key: String,
    modifier: Modifier = Modifier,
) {
    SelectionContainer {
        Text(
            key.groupedForReading(),
            style = RecoveryKeyTextStyle,
            textAlign = TextAlign.Center,
            modifier =
                modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.medium)
                    .padding(Dimens.CardPadding),
        )
    }
}

/** Returns an action that copies [code] and shows the "Copied" toast; a key is marked sensitive. */
@Composable
fun rememberCopier(
    code: String,
    sensitive: Boolean,
): () -> Unit {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val toaster = hiltViewModel<ToastViewModel>().toaster
    return {
        scope.launch {
            val clip = ClipData.newPlainText("code", code)
            if (sensitive) {
                clip.description.extras = PersistableBundle().apply { putBoolean(IS_SENSITIVE_EXTRA, true) }
            }
            clipboard.setClipEntry(ClipEntry(clip))
            toaster.show(R.string.pairing_copied)
        }
    }
}

/** The mockup's `.btn.soft` with a copy glyph: white pill with a hairline ring. */
@Composable
fun CopyButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = onClick,
        modifier = Modifier.heightIn(min = Dimens.MinTouch),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = scheme.surface, contentColor = scheme.onSurface),
        border = BorderStroke(Dimens.Hairline, scheme.outlineVariant),
    ) {
        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(Dimens.Icon20))
        Text(
            stringResource(R.string.pairing_copy),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(start = Dimens.GapTight),
        )
    }
}

/** The mockup's `.sq.flat`: a 48 dp round white button with a hairline ring. */
@Composable
private fun CopyIconButton(onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = scheme.surface,
        contentColor = scheme.onSurface,
        border = BorderStroke(Dimens.Hairline, scheme.outlineVariant),
        modifier = Modifier.size(Dimens.MinTouch),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                Icons.Default.ContentCopy,
                contentDescription = stringResource(R.string.pairing_copy),
                modifier = Modifier.size(Dimens.Icon20),
            )
        }
    }
}

/** The mockup's `.codebox`: caption, the code with its copy button, then a chip (or the expired note). */
@Composable
fun CodeBox(
    code: String,
    secondsLeft: Long?,
    expired: Boolean,
) {
    val copy = rememberCopier(code, sensitive = false)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        shadowElevation = Dimens.ElevationCard,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier =
                Modifier.fillMaxWidth().padding(vertical = Dimens.CardPadding, horizontal = Dimens.ScreenPadding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.GapTight),
        ) {
            Text(
                stringResource(R.string.pairing_link_your_code),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.GapField),
            ) {
                SelectionContainer {
                    Text(
                        code,
                        style = CodeTextStyle,
                        color =
                            if (expired) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        textDecoration = if (expired) TextDecoration.LineThrough else null,
                    )
                }
                if (!expired) CopyIconButton(copy)
            }
            if (expired) {
                CodeChip(stringResource(R.string.pairing_link_expired), ChipKind.Error)
            } else if (secondsLeft != null) {
                CodeChip(
                    stringResource(R.string.pairing_link_expires_in, formatCountdown(secondsLeft)),
                    if (secondsLeft < LOW_SECONDS) ChipKind.Warn else ChipKind.Primary,
                )
            }
        }
    }
}
