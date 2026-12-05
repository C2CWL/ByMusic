package c2cw.bymusic.feature.library.presentation.album.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import c2cw.bymusic.R
import c2cw.bymusic.core.designsystem.components.FavoriteArtwork
import c2cw.bymusic.core.designsystem.components.FavoriteItem
import c2cw.bymusic.core.domain.model.Album

@Composable
fun FavoriteAlbumItem(
    modifier: Modifier = Modifier,
    album: Album,
    isSelected: Boolean,
    isInSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onUnfavorite: () -> Unit
) {
    FavoriteItem(
        modifier = modifier,
        title = album.name,
        subtitle = album.artist,
        isSelected = isSelected,
        isInSelectionMode = isInSelectionMode,
        onClick = onClick,
        onLongClick = onLongClick,
        onUnfavorite = onUnfavorite
    ) {
        FavoriteArtwork(
            model = album.art,
            placeholderIcon = R.drawable.album_filled
        )
    }
}
