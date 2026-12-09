@file:OptIn(ExperimentalSharedTransitionApi::class, ExperimentalMaterial3Api::class)

package com.sosauce.chocola.feature.quickplay.presentation

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.components.CuteSlider
import c2cw.bymusic.core.designsystem.theme.ChocolaTheme
import c2cw.bymusic.core.domain.player.PlayerActions
import com.sosauce.nekobites.animations.AnimatedDrawable
import com.sosauce.nekobites.animations.AnimatedDrawableFile
import com.sosauce.nekobites.components.Spacer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import java.io.File
import java.io.IOException

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
class QuickPlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val uri = quickPlayUri(intent)
        if (uri == null) {
            finish()
            return
        }
        lifecycleScope.launch {
            val readable = withContext(Dispatchers.IO) { canOpenAudio(uri) }
            if (readable) showPlayer(uri) else finish()
        }
    }

    private fun quickPlayUri(intent: Intent): Uri? = try {
        when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
                ?: intent.clipData?.takeIf { it.itemCount == 1 }?.getItemAt(0)?.uri
            else -> null
        }?.takeIf { it.scheme == "content" || (it.scheme == "file" && intent.action == Intent.ACTION_VIEW) }
    } catch (_: RuntimeException) {
        // An exported activity may receive malformed parcelables.
        null
    }

    private fun canOpenAudio(uri: Uri): Boolean = try {
        val type = if (uri.scheme == "content") contentResolver.getType(uri) else null
        val audioType = type?.takeUnless { it == "application/octet-stream" } ?: intent.type
        val allowed = audioType?.startsWith("audio/", ignoreCase = true) == true && when (uri.scheme) {
            "content" -> uri.authority?.let { it.isNotEmpty() && it != "$packageName.diag.fileprovider" } == true
            // Keep file:// VIEW for external media, never dereference app-private or system paths.
            "file" -> uri.authority.isNullOrEmpty() && uri.path?.let {
                File(it).canonicalPath.startsWith("/storage/")
            } == true
            else -> false
        }
        allowed && contentResolver.openFileDescriptor(uri, "r")?.use { true } == true
    } catch (_: SecurityException) {
        false
    } catch (_: IOException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    private fun showPlayer(uri: Uri) {
        setContent {

            val viewModel = koinViewModel<QuickPlayViewModel>(
                parameters = { parametersOf(uri) }
            )
            val state by viewModel.musicState.collectAsStateWithLifecycle()
            ChocolaTheme {

                // Overlay box
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            onClick = ::finish,
                            indication = null,
                            interactionSource = null
                        )
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f)),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth(0.95f)
                    ) {
                        Column(
                            modifier = Modifier.padding(15.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.music_note),
                                        contentDescription = null
                                    )
                                    AsyncImage(
                                        model = state.track.artUri,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                    )
                                }
                                Spacer(10.dp)
                                Column(
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        text = state.track.title,
                                        style = MaterialTheme.typography.bodyMediumEmphasized,
                                        modifier = Modifier.basicMarquee()
                                    )
                                    Text(
                                        text = state.track.artist,
                                        style = MaterialTheme.typography.bodySmallEmphasized.copy(
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.basicMarquee()
                                    )
                                }
                                Spacer(5.dp)
                                ToggleButton(
                                    checked = state.showPauseButton,
                                    onCheckedChange = { viewModel.handlePlayerAction(PlayerActions.PlayOrPause) },
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                ) {
                                    AnimatedDrawable(
                                        drawable = AnimatedDrawableFile.PLAY,
                                        atEnd = state.showPauseButton
                                    )
                                }
                            }
                            Spacer(10.dp)
                            CuteSlider(
                                musicState = state,
                                onHandlePlayerActions = viewModel::handlePlayerAction
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {

                                ToggleButton(
                                    checked = state.repeatMode != Player.REPEAT_MODE_OFF,
                                    onCheckedChange = { viewModel.handlePlayerAction(PlayerActions.ChangeRepeatMode) },
                                    modifier = Modifier.size(
                                        IconButtonDefaults.smallContainerSize(
                                            IconButtonDefaults.IconButtonWidthOption.Wide
                                        )
                                    ),
                                    colors = ToggleButtonDefaults.colors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    )
                                ) {
                                    val icon =
                                        if (state.repeatMode != Player.REPEAT_MODE_OFF) R.drawable.repeat_one else R.drawable.repeat
                                    Icon(
                                        painter = painterResource(icon),
                                        contentDescription = null
                                    )
                                }
                                IconButton(
                                    onClick = ::finish,
                                    shapes = IconButtonDefaults.shapes(),
                                    colors = IconButtonDefaults.iconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        contentColor = contentColorFor(MaterialTheme.colorScheme.surfaceContainerHigh)
                                    ),
                                    modifier = Modifier.size(
                                        IconButtonDefaults.smallContainerSize(
                                            IconButtonDefaults.IconButtonWidthOption.Wide
                                        )
                                    )
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.close),
                                        contentDescription = null
                                    )
                                }
                            }
                        }

                    }
                }


//                AlertDialog(
//                    onDismissRequest = ::finishAndRemoveTask,
//                    confirmButton = {},
//                    text = {
//                        Row(
//                            verticalAlignment = Alignment.CenterVertically,
//                            horizontalArrangement = Arrangement.Start
//                        ) {
//                            Box(
//                                modifier = Modifier
//                                    .size(80.dp)
//                                    .background(
//                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
//                                        shape = RoundedCornerShape(24.dp)
//                                    ),
//                                contentAlignment = Alignment.Center
//                            ) {
//                                Icon(
//                                    painter = painterResource(R.drawable.music_note),
//                                    contentDescription = null
//                                )
//                            }
//                            TitleAndArtist(
//                                musicState = state
//                            )
//
//                        }
//
//                    }
//                )
            }


//            ChocolaTheme {
//                LoadingBox(
//                    isLoading = !viewModel.isSongLoaded
//                ) {
//                    NowPlaying(
//                        musicState = state,
//                        onHandlePlayerActions = {},
//                        onNavigate = {}
//                    )
//                }
//            }
        }
    }
}