package c2cw.bymusic.feature.kugou.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import c2cw.bymusic.R
import c2cw.bymusic.core.domain.model.CuteTrack
import c2cw.bymusic.feature.kugou.data.KugouCollection
import c2cw.bymusic.feature.kugou.data.KugouShelf
import c2cw.bymusic.core.designsystem.components.ListArtwork

internal val discoveryShelves = listOf(KugouShelf.DAILY, KugouShelf.PERSONAL, KugouShelf.PLAYLISTS,
    KugouShelf.NEW, KugouShelf.CARD_1, KugouShelf.CARD_2, KugouShelf.CARD_3, KugouShelf.CARD_4, KugouShelf.CARD_5, KugouShelf.CARD_6)

internal fun LazyListScope.kugouShelf(
    kind: KugouShelf,
    section: KugouSection?,
    signedIn: Boolean,
    onAccount: () -> Unit,
    onRetry: () -> Unit,
    onOpen: (KugouCollection) -> Unit,
    onPlay: (CuteTrack, List<CuteTrack>) -> Unit,
) {
    item(key = "kugou-shelf-${kind.name}") {
        Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(kind.label), style = MaterialTheme.typography.titleLarge)
            if (kind.needsLogin && !signedIn) {
                if (kind == KugouShelf.DAILY) {
                    Text(stringResource(R.string.kugou_catalog_sign_in))
                    OutlinedButton(onClick = onAccount) { Text(stringResource(R.string.kugou_title)) }
                }
            } else {
                val content = section?.content
                if (content == null || (content.collections.isEmpty() && content.songs.isEmpty())) {
                    KugouSectionStatus(section, onRetry)
                } else LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(content.collections, key = { it.id }) { collection ->
                        KugouCard(collection.title, collection.cover) { onOpen(collection) }
                    }
                    items(content.songs, key = { it.mediaId }) { song ->
                        KugouCard(song.title, song.artUri, song.artist) { onPlay(song, content.songs) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KugouSectionStatus(section: KugouSection?, onRetry: () -> Unit) {
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val error = section?.error
        when {
            error != null -> {
                Text(noticeText(error))
                OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.online_retry)) }
            }
            section?.content != null -> Text(stringResource(R.string.kugou_catalog_empty))
            else -> LinearProgressIndicator(Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun KugouCard(title: String, artwork: String?, artist: String? = null, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.width(146.dp)) {
        if (artwork != null) {
            ListArtwork(artwork, null, Modifier.fillMaxWidth().height(108.dp), 146.dp)
        } else {
            Box(Modifier.fillMaxWidth().height(108.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Icon(painterResource(R.drawable.music_note), null, Modifier.size(32.dp))
            }
        }
        Text(title, Modifier.padding(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
        if (!artist.isNullOrEmpty()) Text(artist, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 9.dp),
            maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
    }
}
