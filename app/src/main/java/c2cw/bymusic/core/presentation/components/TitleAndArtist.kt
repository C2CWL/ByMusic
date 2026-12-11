@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package c2cw.bymusic.core.presentation.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.NowPlayingButton
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.core.domain.online.OnlineFavorites
import c2cw.bymusic.core.domain.online.OnlineQualityPreference
import c2cw.bymusic.core.presentation.preferences.rememberOnlineFavorites
import c2cw.bymusic.core.presentation.preferences.rememberOnlineQuality
import c2cw.bymusic.core.presentation.preferences.rememberCenterTitle
import c2cw.bymusic.core.presentation.preferences.rememberShowAlbumName


@Composable
fun TitleAndArtist(
    titleModifier: Modifier = Modifier,
    title: String,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    artist: String,
    album: String,
    hiddenButtons: Set<NowPlayingButton> = emptySet(),
    showOnlineQuality: Boolean = false,
    onlineTrack: CuteTrack? = null
) {

    val showAlbumName by rememberShowAlbumName()
    val centerTitle by rememberCenterTitle()
    val storedQuality = rememberOnlineQuality().value
    val favoriteValues = rememberOnlineFavorites()
    val textAlignment = if (centerTitle) TextAlign.Center else TextAlign.Start

    TitleAndActionLayout(centerTitle = centerTitle, titleContent = {
        Column(
            modifier = Modifier
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            AnimatedContent(
                modifier = Modifier.fillMaxWidth(),
                targetState = title,
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) {
                Text(
                    text = it,
                    style = MaterialTheme.typography.headlineMediumEmphasized.copy(
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = textAlignment
                    ),
                    modifier = titleModifier
                        .fillMaxWidth()
                        .basicMarquee()
                )
            }
            AnimatedContent(
                modifier = Modifier.fillMaxWidth(),
                targetState = artist to album,
                transitionSpec = { fadeIn() togetherWith fadeOut() }
            ) { (artist, album) ->
                Text(
                    text = buildString {
                        append(artist)
                        if (showAlbumName) {
                            append(" - ")
                            append(album)
                        }
                    },
                    style = MaterialTheme.typography.titleLargeEmphasized.copy(
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = textAlignment
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .basicMarquee()
                )
            }
            AnimatedVisibility(visible = showOnlineQuality) {
                Text(
                    text = stringResource(
                        R.string.online_quality_label,
                        stringResource(OnlineQualityPreference.fromKey(storedQuality).qualityLabelRes())
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = MaterialTheme.colorScheme.secondary,
                        textAlign = textAlignment
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }, actionContent = {
        AnimatedVisibility(
            visible = NowPlayingButton.FAVORITE !in hiddenButtons,
            modifier = Modifier.padding(start = 5.dp),
            enter = fadeIn() + expandHorizontally(),
            exit = fadeOut() + shrinkHorizontally()
        ) {
            val effectiveFavorite = onlineTrack?.let { OnlineFavorites.contains(favoriteValues.value, it.mediaId) } ?: isFavorite
            ToggleButton(
                checked = effectiveFavorite,
                onCheckedChange = {
                    if (onlineTrack != null) {
                        favoriteValues.value = OnlineFavorites.toggle(favoriteValues.value, onlineTrack)
                    } else {
                        onToggleFavorite()
                    }
                },
                colors = ToggleButtonDefaults.colors(
                    checkedContainerColor = MaterialTheme.colorScheme.error,
                    checkedContentColor = contentColorFor(MaterialTheme.colorScheme.error)
                )
            ) {
                Icon(
                    painter = painterResource(if (effectiveFavorite) R.drawable.favorite_filled else R.drawable.favorite),
                    contentDescription = stringResource(if (effectiveFavorite) R.string.remove_favorite else R.string.add_favorite)
                )
            }
        }
    })
}

@Composable
private fun TitleAndActionLayout(
    centerTitle: Boolean,
    titleContent: @Composable () -> Unit,
    actionContent: @Composable () -> Unit,
) {
    Layout(content = {
        Box { titleContent() }
        Box { actionContent() }
    }) { measurables, constraints ->
        val action = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
        // Balance the actual (and possibly animating) action width on both sides.
        // Centering only in the space left over from the button shifts text toward the start.
        val reserved = action.width * if (centerTitle) 2 else 1
        val titleWidth = if (constraints.hasBoundedWidth) {
            (constraints.maxWidth - reserved).coerceAtLeast(0)
        } else constraints.maxWidth
        val title = measurables[0].measure(
            constraints.copy(
                minWidth = if (constraints.hasBoundedWidth) titleWidth else 0,
                maxWidth = titleWidth,
                minHeight = 0,
            )
        )
        val width = constraints.constrainWidth(title.width + reserved)
        val height = constraints.constrainHeight(maxOf(title.height, action.height))
        layout(width, height) {
            title.placeRelative(if (centerTitle) (width - title.width) / 2 else 0, 0)
            action.placeRelative(width - action.width, 0)
        }
    }
}
