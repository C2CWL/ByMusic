package c2cw.bymusic.feature.settings.presentation

import android.content.ActivityNotFoundException
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import c2cw.bymusic.R
import c2cw.bymusic.core.data.fonts.FontImportResult
import c2cw.bymusic.core.data.fonts.FontSlot
import c2cw.bymusic.core.data.fonts.ImportedFonts
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import kotlinx.coroutines.launch

@Composable
internal fun FontFileSettings(
    slot: FontSlot,
    onReset: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selectedFonts by ImportedFonts.selection.collectAsStateWithLifecycle()
    val selected = selectedFonts[slot]
    var busy by remember(slot) { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !busy) {
            busy = true
            scope.launch {
                try {
                    val error = when (ImportedFonts.importFont(context.applicationContext, slot, uri)) {
                        FontImportResult.Applied -> null
                        FontImportResult.Invalid -> R.string.custom_font_invalid
                        FontImportResult.TooLarge -> R.string.custom_font_too_large
                        FontImportResult.Unreadable -> R.string.custom_font_read_error
                    }
                    error?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                } finally {
                    busy = false
                }
            }
        }
    }
    SettingsClickable(
        title = stringResource(
            if (slot == FontSlot.App) R.string.custom_font_import_app else R.string.custom_font_import_lyrics
        ),
        description = stringResource(
            when {
                busy -> R.string.custom_font_busy
                selected != null -> R.string.custom_font_active
                else -> R.string.custom_font_format
            }
        ),
        icon = R.drawable.match_case,
        onClick = {
            if (!busy) {
                try {
                    // Some system file providers report valid font files as generic binary data.
                    picker.launch(arrayOf("*/*"))
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, R.string.custom_font_read_error, Toast.LENGTH_SHORT).show()
                }
            }
        }
    )
    if (selected != null) {
        Text(
            text = stringResource(R.string.custom_font_preview),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            style = MaterialTheme.typography.titleMedium,
            fontFamily = selected,
        )
        SettingsClickable(
            title = stringResource(
                if (slot == FontSlot.App) R.string.custom_font_reset_app else R.string.custom_font_reset_lyrics
            ),
            onClick = {
                if (!busy) {
                    busy = true
                    scope.launch {
                        try {
                            if (ImportedFonts.reset(context.applicationContext, slot)) onReset()
                            else Toast.makeText(context, R.string.custom_font_read_error, Toast.LENGTH_SHORT).show()
                        } finally {
                            busy = false
                        }
                    }
                }
            }
        )
    }
}
