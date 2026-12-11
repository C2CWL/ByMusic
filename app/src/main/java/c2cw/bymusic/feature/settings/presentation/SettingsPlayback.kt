@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.feature.settings.presentation

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalSlider
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.BuildConfig
import com.sosauce.chocola.core.data.audio.AudioOutputMode
import com.sosauce.chocola.core.data.audio.AudioOutputState
import com.sosauce.chocola.core.data.audio.OutputBackend
import com.sosauce.chocola.core.data.audio.OutputFallbackReason
import com.sosauce.chocola.core.data.audio.playbackOutputObservations
import com.sosauce.chocola.core.data.audio.UsbAudioStatus
import c2cw.bymusic.core.presentation.preferences.rememberAudioOutputMode
import com.sosauce.chocola.core.data.audio.OptionalFfmpegDecoder
import c2cw.bymusic.core.presentation.preferences.rememberEnableEqualizer
import c2cw.bymusic.core.presentation.preferences.rememberFfmpegDecoderFallback
import c2cw.bymusic.core.domain.player.ReplayGainMode
import c2cw.bymusic.core.presentation.preferences.rememberKeepAlive
import c2cw.bymusic.core.presentation.preferences.rememberKeepPlaybackScreenOn
import c2cw.bymusic.core.presentation.preferences.rememberReplayGainMode
import c2cw.bymusic.core.presentation.preferences.rememberLocalCrossfade
import c2cw.bymusic.core.presentation.preferences.rememberLocalGaplessPreload
import c2cw.bymusic.core.presentation.preferences.rememberPauseOnMute
import c2cw.bymusic.core.presentation.preferences.rememberOnlineQuality
import c2cw.bymusic.core.presentation.preferences.rememberSeekButtonsDuration
import c2cw.bymusic.core.domain.online.OnlineQualityPreference
import c2cw.bymusic.core.presentation.components.qualityLabelRes
import com.sosauce.chocola.feature.settings.presentation.components.SelectableTile
import com.sosauce.chocola.feature.settings.presentation.components.SettingsRowDivider
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSection
import com.sosauce.chocola.feature.settings.presentation.components.SettingsPicker
import io.github.suqi8.coui.kmp.basic.Slider as CouiSlider
import com.sosauce.chocola.feature.settings.presentation.components.SettingsSwitch

@Composable
fun ColumnScope.SettingsPlayback(
    state: PlaybackSettingsState,
    onHandlePlaybackSettingsActions: (PlaybackSettingsActions) -> Unit
) {
    var pauseOnMute by rememberPauseOnMute()
    var keepAlive by rememberKeepAlive()
    var keepScreenOn by rememberKeepPlaybackScreenOn()
    var localCrossfade by rememberLocalCrossfade()
    var localGaplessPreload by rememberLocalGaplessPreload()
    var seekButtonsDuration by rememberSeekButtonsDuration()
    var enableEqualizer by rememberEnableEqualizer()
    val hasFfmpeg = remember { OptionalFfmpegDecoder.available }

    SettingsSection(title = stringResource(R.string.playback)) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.seek_buttons_duration))
                Text("${seekButtonsDuration}s", color = MaterialTheme.colorScheme.primary)
            }
            CouiSlider(
                value = seekButtonsDuration.toFloat(),
                onValueChange = { seekButtonsDuration = it.toInt() },
                modifier = Modifier.fillMaxWidth(),
                valueRange = 0f..60f,
                showKeyPoints = false,
                material = false,
            )
        }
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.pause_on_mute),
            description = stringResource(R.string.pause_on_mute_desc),
            checked = pauseOnMute,
            onCheckedChange = { pauseOnMute = !pauseOnMute }
        )
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.keep_alive),
            description = stringResource(R.string.keep_alive_desc),
            checked = keepAlive,
            onCheckedChange = { keepAlive = !keepAlive }
        )
        if (hasFfmpeg) {
            var fallback by rememberFfmpegDecoderFallback()
            SettingsRowDivider()
            SettingsSwitch(
                title = stringResource(R.string.ffmpeg_decoder_fallback),
                description = stringResource(R.string.ffmpeg_decoder_fallback_desc),
                checked = fallback,
                onCheckedChange = { fallback = it }
            )
        }
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.local_crossfade),
            description = stringResource(R.string.local_crossfade_description),
            checked = localCrossfade,
            onCheckedChange = { localCrossfade = !localCrossfade },
        )
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.local_gapless_preload),
            description = stringResource(R.string.local_gapless_preload_description),
            checked = localGaplessPreload,
            onCheckedChange = { localGaplessPreload = it },
        )
        SettingsRowDivider()
        SettingsSwitch(
            title = stringResource(R.string.keep_playback_screen_on),
            description = stringResource(R.string.keep_playback_screen_on_description),
            checked = keepScreenOn,
            onCheckedChange = { keepScreenOn = it },
        )
    }

    AudioOutputSettings()
    OnlineQualitySettings()
    ReplayGainSettings()

    SettingsSection(title = stringResource(R.string.equalizer)) {
        SettingsSwitch(
            title = stringResource(R.string.enable_equalizer),
            icon = R.drawable.headphones,
            checked = enableEqualizer,
            onCheckedChange = {
                onHandlePlaybackSettingsActions(PlaybackSettingsActions.ToggleEqualizer(!enableEqualizer))
                enableEqualizer = !enableEqualizer
            }
        )
        AnimatedVisibility(visible = enableEqualizer) {
            Column {
                SettingsRowDivider()
                SettingsPicker(title = stringResource(R.string.settings_eq_presets)) {
                    items(state.eqPresets) { preset ->
                        SelectableTile(
                            selected = false,
                            onClick = {
                                onHandlePlaybackSettingsActions(
                                    PlaybackSettingsActions.UsePreset(
                                        preset.gains
                                    )
                                )
                            },
                            label = preset.name
                        ) {
                            Text(
                                text = preset.emoji,
                                style = MaterialTheme.typography.headlineSmall
                            )
                        }
                    }
                }
                Box(Modifier.fillMaxWidth()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(state.eqBands) { (frequency, gain) ->
                            EqualizerBand(
                                frequency = frequency,
                                gain = gain,
                                onBandGainChanged = { freq, newGain ->
                                    onHandlePlaybackSettingsActions(
                                        PlaybackSettingsActions.SetBandGain(freq, newGain)
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReplayGainSettings() {
    var mode by rememberReplayGainMode()
    SettingsSection(title = stringResource(R.string.replay_gain_title)) {
        Text(
            text = stringResource(R.string.replay_gain_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        SettingsPicker {
            items(ReplayGainMode.entries) { option ->
                val label = when (option) {
                    ReplayGainMode.OFF -> R.string.replay_gain_off
                    ReplayGainMode.TRACK -> R.string.replay_gain_track
                    ReplayGainMode.ALBUM -> R.string.replay_gain_album
                }
                SelectableTile(
                    selected = ReplayGainMode.stored(mode) == option,
                    onClick = { mode = option.name },
                    label = stringResource(label)
                ) {}
            }
        }
    }
}

@Composable
private fun EqualizerBand(
    frequency: Float,
    gain: Float,
    onBandGainChanged: (Float, Float) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val sliderState = rememberSliderState(
        value = gain,
        trackRange = -15f..15f
    )
    val label =
        if (frequency >= 1000) "${frequency.toInt() / 1000}kHz" else "${frequency.toInt()}Hz"

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer
        ) {
            Text(
                text = "${sliderState.value.toInt()}dB",
                style = MaterialTheme.typography.labelMediumEmphasized,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }

        VerticalSlider(
            state = sliderState,
            topToBottom = false,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = { onBandGainChanged(frequency, sliderState.value) },
            modifier = Modifier
                .padding(vertical = 10.dp)
                .height(260.dp),
            thumb = {
                Box(
                    modifier = Modifier.size(width = 26.dp, height = 16.dp)
                        .background(colors.primary, RoundedCornerShape(8.dp))
                )
            },
            track = { state ->
                SliderDefaults.Track(
                    sliderState = state,
                    drawStopIndicator = null,
                    thumbTrackGapSize = 0.dp,
                    trackInsideCornerSize = 0.dp,
                    modifier = Modifier.width(40.dp)
                )
            }
        )

        Text(
            text = label,
            style = MaterialTheme.typography.labelMediumEmphasized,
            color = colors.onSurfaceVariant
        )
    }
}


@Composable
private fun AudioOutputSettings() {
    val hasUsbMixer = Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    var storedMode by rememberAudioOutputMode()
    val status by AudioOutputState.status.collectAsStateWithLifecycle()
    val actual by playbackOutputObservations.current.collectAsStateWithLifecycle()
    val available = buildList {
        add(AudioOutputMode.SYSTEM to R.string.audio_output_system)
        if (hasUsbMixer) add(AudioOutputMode.USB_MIXER to R.string.audio_output_usb_mixer)
        if (BuildConfig.NATIVE_AUDIO_ENABLED) {
            add(AudioOutputMode.OBOE_AUTO to R.string.audio_output_oboe_auto)
            add(AudioOutputMode.OBOE_AAUDIO to R.string.audio_output_oboe_aaudio)
            add(AudioOutputMode.OBOE_OPENSL to R.string.audio_output_oboe_opensl)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(AudioOutputMode.OBOE_USB_EXCLUSIVE to R.string.audio_output_oboe_usb)
            }
        }
    }
    val mode = AudioOutputMode.parse(storedMode).takeIf { candidate -> available.any { it.first == candidate } }
        ?: AudioOutputMode.SYSTEM

    SettingsSection(title = stringResource(R.string.audio_output_title)) {
        if (available.size > 1) SettingsPicker {
            items(available) { (option, label) ->
                SelectableTile(
                    selected = option == mode,
                    onClick = { storedMode = option.storedValue },
                    label = stringResource(label),
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Text(
                        text = stringResource(label),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
        if (available.size > 1) SettingsRowDivider()
        Box(Modifier.fillMaxWidth()) {
            val value = actual
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(stringResource(R.string.audio_output_current), style = MaterialTheme.typography.bodyMedium)
                if (value == null) {
                    OutputNote(stringResource(R.string.audio_output_no_stream))
                } else {
                    val backend = when (value.backend) {
                        OutputBackend.AudioTrack -> R.string.audio_output_backend_audiotrack
                        OutputBackend.AAudio -> R.string.audio_output_oboe_aaudio
                        OutputBackend.OpenSLES -> R.string.audio_output_oboe_opensl
                        OutputBackend.Oboe -> R.string.audio_output_backend_oboe_unknown
                    }
                    OutputNote(stringResource(R.string.audio_output_current_backend, stringResource(backend)))
                    OutputNote(
                        stringResource(
                            R.string.audio_output_current_device,
                            value.routedDevices.joinToString(" / ").ifEmpty { stringResource(R.string.audio_output_unknown) },
                        ),
                    )
                    OutputNote(
                        value.streamSampleRate?.let { stringResource(R.string.audio_output_stream_hz, it) }
                            ?: stringResource(R.string.audio_output_stream_hz_unknown)
                    )
                    OutputNote(
                        value.hardwareSampleRate?.let { stringResource(R.string.audio_output_hardware_hz, it) }
                            ?: stringResource(R.string.audio_output_hardware_hz_unknown)
                    )
                    if (value.exclusiveStream == true) OutputNote(stringResource(R.string.audio_output_reported_exclusive))
                }
            }
        }

        if (mode != AudioOutputMode.SYSTEM) {
            SettingsRowDivider()
            Box(Modifier.fillMaxWidth()) {
                val summary = when (val value = status) {
                    UsbAudioStatus.Idle -> stringResource(R.string.audio_output_pending)
                    UsbAudioStatus.NoUsbRoute -> stringResource(R.string.audio_output_no_usb)
                    UsbAudioStatus.ProcessingEnabled -> stringResource(R.string.audio_output_effects)
                    is UsbAudioStatus.Fallback -> {
                        val reason = when (value.reason) {
                            OutputFallbackReason.StreamFormat -> R.string.audio_output_reason_format
                            OutputFallbackReason.NoMatchingUsbProfile -> R.string.audio_output_reason_usb_profile
                            OutputFallbackReason.AndroidRefused -> R.string.audio_output_reason_system_refused
                            OutputFallbackReason.UnconfirmedPreference -> R.string.audio_output_reason_unconfirmed
                            OutputFallbackReason.NativeLibraryUnavailable -> R.string.audio_output_reason_native_unavailable
                            OutputFallbackReason.NativeOpenRejected -> R.string.audio_output_reason_native_open_failed
                            OutputFallbackReason.NativeDisconnected -> R.string.audio_output_reason_native_lost
                            OutputFallbackReason.AudioTrackInit -> R.string.audio_output_reason_audiotrack_init
                            OutputFallbackReason.ExplicitRoute -> R.string.audio_output_reason_explicit_route
                        }
                        stringResource(R.string.audio_output_fallback_reason, stringResource(reason))
                    }
                    is UsbAudioStatus.PreferenceAccepted ->
                        stringResource(R.string.audio_output_mixer_preference_accepted, value.sampleRate)
                    is UsbAudioStatus.NativeMode -> stringResource(
                        if (value.exclusive) R.string.audio_output_oboe_exclusive_open else R.string.audio_output_oboe_open,
                        value.sampleRate,
                    )
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(summary, style = MaterialTheme.typography.bodyMedium)
                    if (mode == AudioOutputMode.USB_MIXER || mode == AudioOutputMode.OBOE_USB_EXCLUSIVE) {
                        Text(
                            text = stringResource(R.string.audio_output_usb_volume_warning),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 6.dp),
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun OutputNote(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
}

@Composable
private fun OnlineQualitySettings() {
    var stored by rememberOnlineQuality()
    val selected = OnlineQualityPreference.fromKey(stored)
    SettingsSection(title = stringResource(R.string.online_quality_title)) {
        Text(
            text = stringResource(R.string.online_quality_description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        SettingsPicker {
            items(OnlineQualityPreference.visibleEntries) { option ->
                SelectableTile(
                    selected = selected == option,
                    onClick = { stored = option.key },
                    label = stringResource(option.qualityLabelRes())
                ) {}
            }
        }
    }
}
