package c2cw.bymusic.feature.kugou.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import c2cw.bymusic.feature.online.EditorialAction
import c2cw.bymusic.feature.online.EditorialIcon
import c2cw.bymusic.feature.online.EditorialText
import c2cw.bymusic.feature.online.LocalEditorialColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
        val palette = LocalEditorialColors.current
        Column(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialText(stringResource(kind.label), 21, Modifier.semantics { heading() }, weight = FontWeight.Bold)
            if (kind.needsLogin && !signedIn) {
                if (kind == KugouShelf.DAILY) {
                    EditorialText(stringResource(R.string.kugou_catalog_sign_in), 13, color = palette.muted)
                    EditorialAction(stringResource(R.string.kugou_title), onClick = onAccount)
                }
            } else {
                val content = section?.content
                when {
                    content == null || (content.collections.isEmpty() && content.songs.isEmpty()) ->
                        KugouSectionStatus(
                            section = section,
                            onAccount = onAccount.takeIf {
                                kind == KugouShelf.PERSONAL &&
                                    section?.error?.resource == R.string.kugou_personal_rejected
                            },
                            onRetry = onRetry,
                        )
                    content.collections.isNotEmpty() -> LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(content.collections, key = { it.id }) { collection ->
                            Column(Modifier.width(132.dp).clickable(role = Role.Button) { onOpen(collection) },
                                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                ShelfArtwork(collection.cover, 132)
                                EditorialText(collection.title, 14, weight = FontWeight.SemiBold, maxLines = 2)
                            }
                        }
                    }
                    else -> {
                        if (kind == KugouShelf.DAILY) {
                            val first = content.songs.first()
                            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(palette.panel)
                                .clickable(role = Role.Button) { onPlay(first, content.songs) }.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                ShelfArtwork(first.artUri, 58)
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    EditorialText(stringResource(R.string.online_editorial_featured), 11,
                                        color = palette.accent, weight = FontWeight.Bold)
                                    EditorialText(first.title, 17, weight = FontWeight.Bold, maxLines = 1)
                                    if (first.artist.isNotBlank()) EditorialText(first.artist, 12, color = palette.muted, maxLines = 1)
                                }
                                EditorialIcon(R.drawable.widget_play, null, tint = palette.accent)
                            }
                        }
                        val pages = remember(content.songs, kind) {
                            (if (kind == KugouShelf.DAILY) content.songs.drop(1) else content.songs).chunked(3)
                        }
                        BoxWithConstraints(Modifier.fillMaxWidth()) {
                            val pageWidth = if (pages.size == 1) maxWidth else (maxWidth - 22.dp).coerceAtLeast(1.dp)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                itemsIndexed(pages, key = { _, songs -> songs.first().mediaId }) { page, songs ->
                                    Column(Modifier.width(pageWidth)) {
                                        songs.forEachIndexed { index, song ->
                                            EditorialSong(song, page * 3 + index + if (kind == KugouShelf.DAILY) 2 else 1) { onPlay(song, content.songs) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KugouSectionStatus(
    section: KugouSection?,
    onAccount: (() -> Unit)? = null,
    onRetry: () -> Unit,
) {
    val palette = LocalEditorialColors.current
    val error = section?.error
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(palette.panel).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        when {
            error != null -> {
                EditorialText(noticeText(error), 13, color = palette.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialAction(stringResource(R.string.online_retry), onClick = onRetry)
                    if (onAccount != null) {
                        EditorialAction(stringResource(R.string.kugou_title), onClick = onAccount)
                    }
                }
            }
            section?.content != null -> EditorialText(stringResource(R.string.kugou_catalog_empty), 13, color = palette.muted)
            else -> EditorialText(stringResource(R.string.online_editorial_loading), 13, color = palette.muted)
        }
    }
}

@Composable
private fun ShelfArtwork(artwork: String?, size: Int) {
    val palette = LocalEditorialColors.current
    Box(Modifier.size(size.dp).clip(RoundedCornerShape(9.dp)).background(palette.panel), contentAlignment = Alignment.Center) {
        if (artwork != null) ListArtwork(artwork, null, Modifier.fillMaxSize(), size.dp)
        else EditorialIcon(R.drawable.music_note, null, tint = palette.muted)
    }
}

@Composable
private fun EditorialSong(song: CuteTrack, rank: Int, onClick: () -> Unit) {
    val palette = LocalEditorialColors.current
    Row(Modifier.fillMaxWidth().heightIn(min = 60.dp).clickable(role = Role.Button, onClick = onClick)
        .padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ShelfArtwork(song.artUri, 46)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            EditorialText(song.title, 14, weight = FontWeight.SemiBold, maxLines = 1)
            if (song.artist.isNotBlank()) EditorialText(song.artist, 12, color = palette.muted, maxLines = 1)
        }
        EditorialText(rank.toString().padStart(2, '0'), 12, color = palette.muted)
    }
}
