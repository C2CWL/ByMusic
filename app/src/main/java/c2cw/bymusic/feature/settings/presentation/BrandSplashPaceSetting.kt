package c2cw.bymusic.feature.settings.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import io.github.suqi8.coui.kmp.basic.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.presentation.preferences.rememberBrandSplashCustomMs
import c2cw.bymusic.core.presentation.preferences.rememberBrandSplashPace
import c2cw.bymusic.feature.splash.BrandSplashPace
import com.sosauce.chocola.feature.settings.presentation.components.SelectableTile
import com.sosauce.chocola.feature.settings.presentation.components.SettingsPicker
import kotlin.math.roundToInt

@Composable
internal fun BrandSplashPaceSetting() {
    var storedPace by rememberBrandSplashPace()
    val active = BrandSplashPace.fromKey(storedPace)
    var storedMs by rememberBrandSplashCustomMs()
    val title = stringResource(R.string.splash_pace)
    SettingsPicker(title = title) {
        items(BrandSplashPace.entries, key = { it.key }) { pace ->
            val label = when (pace) {
                BrandSplashPace.Off -> R.string.splash_pace_off
                BrandSplashPace.Fast -> R.string.splash_pace_fast
                BrandSplashPace.Standard -> R.string.splash_pace_standard
                BrandSplashPace.Slow -> R.string.splash_pace_slow
                BrandSplashPace.Custom -> R.string.splash_pace_custom
            }
            SelectableTile(
                selected = active == pace,
                onClick = { storedPace = pace.key },
                label = stringResource(label),
            ) {
                val durationMs = pace.timing(storedMs)?.totalMs ?: 0
                Text(stringResource(R.string.splash_pace_seconds, durationMs / 1_000f))
            }
        }
    }

    Text(
        text = stringResource(R.string.splash_pace_duration_note),
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (active == BrandSplashPace.Custom) {
        val min = BrandSplashPace.MIN_MS / BrandSplashPace.STEP_MS
        val max = BrandSplashPace.MAX_MS / BrandSplashPace.STEP_MS
        var draft by rememberSaveable(storedMs) {
            mutableIntStateOf((storedMs.toFloat() / BrandSplashPace.STEP_MS).roundToInt().coerceIn(min, max))
        }
        val value = stringResource(R.string.splash_pace_seconds, draft * BrandSplashPace.STEP_MS / 1_000f)
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Slider(
                value = draft.toFloat(),
                onValueChange = { draft = it.roundToInt() },
                onValueChangeFinished = { storedMs = draft * BrandSplashPace.STEP_MS },
                valueRange = min.toFloat()..max.toFloat(),
                steps = max - min - 1,
                showKeyPoints = false,
                material = false,
                modifier = Modifier.semantics {
                    contentDescription = title
                    stateDescription = value
                },
            )
        }
    }
}
