@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.sosauce.chocola.feature.playlists.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sosauce.chocola.R
import com.sosauce.chocola.core.designsystem.components.FavoriteItem
import com.sosauce.chocola.feature.playlists.presentation.model.PlaylistUi

@Composable
fun FavoritePlaylistItem(
    modifier: Modifier = Modifier,
    playlist: PlaylistUi,
    isSelected: Boolean,
    isInSelectionMode: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    FavoriteItem(
        modifier = modifier,
        title = playlist.name,
        subtitle = pluralStringResource(
            R.plurals.tracks_plural,
            playlist.tracks.size,
            playlist.tracks.size
        ),
        isSelected = isSelected,
        isInSelectionMode = isInSelectionMode,
        onClick = onClick,
        onLongClick = onLongClick
    ) {
        PlaylistVisual(playlist)
    }
}

@Composable
private fun BoxScope.PlaylistVisual(
    playlist: PlaylistUi
) {
    if (!playlist.emoji.isNullOrBlank()) {
        Text(
            text = playlist.emoji,
            fontSize = 55.sp
        )
        return
    }

    val accent = playlist.color ?: MaterialTheme.colorScheme.surfaceContainerHigh
    Box(
        modifier = Modifier
            .matchParentSize()
            .clip(RoundedCornerShape(9.dp))
            .background(accent)
    )
    Icon(
        painter = painterResource(R.drawable.queue_music_rounded),
        contentDescription = null,
        tint = contentColorFor(accent),
        modifier = Modifier.size(40.dp)
    )
}
