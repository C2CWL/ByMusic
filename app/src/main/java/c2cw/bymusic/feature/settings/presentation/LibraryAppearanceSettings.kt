package c2cw.bymusic.feature.settings.presentation

import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import c2cw.bymusic.R
import c2cw.bymusic.core.presentation.preferences.rememberLibraryBackground
import c2cw.bymusic.core.presentation.preferences.rememberLibraryBackgroundEnabled
import c2cw.bymusic.core.presentation.preferences.rememberLibraryWallpaperOpacity
import c2cw.bymusic.core.presentation.preferences.rememberLightweightGlass
import io.github.suqi8.coui.kmp.basic.Slider
import kotlin.math.roundToInt
import com.sosauce.chocola.feature.settings.presentation.components.SettingsClickable
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch

@Composable
fun LibraryAppearanceSettings() {
    val context = LocalContext.current
    var background by rememberLibraryBackground()
    var backgroundEnabled by rememberLibraryBackgroundEnabled()
    var wallpaperOpacity by rememberLibraryWallpaperOpacity()
    var glass by rememberLightweightGlass()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                val previous = background
                background = uri.toString()
                backgroundEnabled = true
                if (previous.isNotEmpty() && previous != uri.toString()) {
                    runCatching {
                        context.contentResolver.releasePersistableUriPermission(previous.toUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                }
            } catch (_: SecurityException) {
                Toast.makeText(context, R.string.library_background_error, Toast.LENGTH_SHORT).show()
            }
        }
    }
    SettingsClickable(
        title = stringResource(R.string.library_background),
        onClick = { picker.launch(arrayOf("image/*")) }
    )
    if (background.isNotEmpty()) {
        SettingsSwitch(
            title = stringResource(R.string.library_background_enabled),
            checked = backgroundEnabled,
            onCheckedChange = { backgroundEnabled = it }
        )
        if (backgroundEnabled) {
            WallpaperTransparencySlider(complementWallpaperPercent(wallpaperOpacity)) {
                wallpaperOpacity = complementWallpaperPercent(it)
            }
        }
        SettingsClickable(
            title = stringResource(R.string.library_background_reset),
            onClick = {
                val previous = background
                backgroundEnabled = false
                background = ""
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(previous.toUri(), Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
            }
        )
    }
    SettingsSwitch(
        title = stringResource(R.string.lightweight_glass),
        description = stringResource(R.string.lightweight_glass_desc),
        checked = glass,
        onCheckedChange = { glass = it }
    )
}

@Composable
private fun WallpaperTransparencySlider(transparency: Int, onChange: (Int) -> Unit) {
    var draft by rememberSaveable(transparency) { mutableIntStateOf(transparency) }
    val title = stringResource(R.string.library_wallpaper_transparency)
    val percent = stringResource(R.string.library_wallpaper_transparency_percent, draft)
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title)
            Text(percent, color = MaterialTheme.colorScheme.primary)
        }
        Slider(
            value = draft.toFloat(),
            onValueChange = { draft = it.roundToInt() },
            onValueChangeFinished = { onChange(draft) },
            valueRange = 0f..100f,
            showKeyPoints = false,
            material = false,
            modifier = Modifier.semantics {
                contentDescription = title
                stateDescription = percent
            },
        )
    }
}
