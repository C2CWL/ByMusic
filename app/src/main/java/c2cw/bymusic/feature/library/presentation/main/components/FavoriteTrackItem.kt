package c2cw.bymusic.feature.library.presentation.main.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.components.FavoriteArtwork
import c2cw.bymusic.core.designsystem.components.FavoriteItem
import c2cw.bymusic.core.domain.model.CuteTrack

@Composable
fun FavoriteTrackItem(
    modifier: Modifier = Modifier,
    track: CuteTrack,
    isSelected: Boolean,
    isInSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUnfavorite: () -> Unit
) {
    FavoriteItem(
        modifier = modifier,
        title = track.title,
        subtitle = track.artist,
        isSelected = isSelected,
        isInSelectionMode = isInSelectionMode,
        onClick = onClick,
        onLongClick = onLongClick,
        onUnfavorite = onUnfavorite
    ) {
        FavoriteArtwork(
            model = track.artUri,
            placeholderIcon = R.drawable.music_note
        )
    }
}
