package c2cw.bymusic.app.di

import androidx.room.Room
import c2cw.bymusic.R
import com.sosauce.chocola.app.App
import com.sosauce.chocola.core.data.audio.EqualizerManager
import c2cw.bymusic.core.data.auto.AndroidAutoHelper
import c2cw.bymusic.core.data.datastore.UserPreferences
import com.sosauce.chocola.core.data.download.DownloadTransfer
import com.sosauce.chocola.core.data.download.OnlineDownloadPipeline
import c2cw.bymusic.core.data.library.AbstractTracksScanner
import c2cw.bymusic.core.data.library.FoldersClassifier
import c2cw.bymusic.core.data.library.FoldersRepository
import c2cw.bymusic.core.data.library.SafManager
import com.sosauce.chocola.core.data.local.FavoritesDatabase
import com.sosauce.chocola.core.data.local.MIGRATION_1_2
import com.sosauce.chocola.core.data.local.MIGRATION_2_3
import com.sosauce.chocola.core.data.local.PlaylistCleanup
import com.sosauce.chocola.core.data.local.PlaylistDatabase
import c2cw.bymusic.core.data.lyrics.LyricsParser
import c2cw.bymusic.core.data.plugin.AssetPluginLibrarySource
import c2cw.bymusic.core.data.plugin.HttpPluginSourceFetcher
import c2cw.bymusic.core.data.plugin.OkHttpPluginHttpClient
import c2cw.bymusic.core.data.plugin.OnlineMusicItemStore
import c2cw.bymusic.core.data.playback.PlaybackCheckpointStore
import c2cw.bymusic.core.data.plugin.PluginHost
import c2cw.bymusic.core.data.plugin.PluginHttpClient
import c2cw.bymusic.core.data.plugin.PluginLogcat
import c2cw.bymusic.core.data.plugin.PluginManager
import c2cw.bymusic.core.data.plugin.PluginMusicService
import c2cw.bymusic.core.data.plugin.PluginOnlineLyricsProvider
import c2cw.bymusic.core.data.plugin.PluginOnlineMediaResolver
import c2cw.bymusic.core.data.plugin.PluginStore
import c2cw.bymusic.core.domain.online.OnlineLyricsProvider
import c2cw.bymusic.core.domain.online.OnlineMediaResolver
import c2cw.bymusic.core.domain.online.ResolveRequest
import c2cw.bymusic.core.data.search.OnlineSearchHistoryStore
import c2cw.bymusic.feature.online.OnlineSearchViewModel
import c2cw.bymusic.feature.plugins.presentation.PluginsViewModel
import c2cw.bymusic.core.data.widgets.WidgetsHelper
import c2cw.bymusic.core.presentation.components.dialogs.DeletionViewModel
import c2cw.bymusic.core.presentation.components.dialogs.tracksDetails.TracksDetailsDialogViewModel
import c2cw.bymusic.core.presentation.player.MusicViewModel
import c2cw.bymusic.feature.library.presentation.album.AlbumDetailsViewModel
import c2cw.bymusic.feature.library.presentation.album.AlbumsViewModel
import c2cw.bymusic.feature.library.presentation.artist.ArtistDetailsViewModel
import c2cw.bymusic.feature.library.presentation.artist.ArtistsViewModel
import c2cw.bymusic.feature.library.presentation.main.MainViewModel
import c2cw.bymusic.feature.lyrics.presentation.LyricsEditorViewModel
import c2cw.bymusic.feature.metadata.presentation.MetadataViewModel
import c2cw.bymusic.feature.playlists.presentation.PlaylistDetailsViewModel
import c2cw.bymusic.feature.playlists.presentation.PlaylistViewModel
import com.sosauce.chocola.feature.quickplay.presentation.QuickPlayViewModel
import c2cw.bymusic.feature.recognition.data.AndroidAudioRecorder
import c2cw.bymusic.feature.recognition.data.RecognitionAudioFiles
import c2cw.bymusic.feature.recognition.data.RecognitionHistoryStore
import c2cw.bymusic.feature.recognition.data.RecognitionSession
import c2cw.bymusic.feature.kugou.data.BuiltInRecognitionRegistry
import c2cw.bymusic.feature.kugou.data.KugouRecognition
import c2cw.bymusic.feature.recognition.domain.RecognitionPluginRegistry
import c2cw.bymusic.feature.recognition.presentation.RecognitionViewModel
import c2cw.bymusic.feature.settings.presentation.BackupViewModel
import c2cw.bymusic.feature.settings.presentation.PlaybackSettingsViewModel
import c2cw.bymusic.feature.settings.presentation.SettingsLibraryViewModel
import c2cw.bymusic.feature.settings.presentation.nowplayingbuttons.NowPlayingButtonsViewModel
import c2cw.bymusic.feature.setup.presentation.SetupViewModel
import c2cw.bymusic.feature.transformer.presentation.TransformerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidApplication
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module
import c2cw.bymusic.feature.kugou.data.KugouAccount
import c2cw.bymusic.feature.kugou.data.KugouApi
import c2cw.bymusic.feature.kugou.data.KugouCatalog
import c2cw.bymusic.feature.kugou.data.KugouOnlineLyricsProvider
import c2cw.bymusic.feature.kugou.data.KUGOU_SOURCE
import c2cw.bymusic.feature.netease.NETEASE_SOURCE
import c2cw.bymusic.feature.netease.NeteaseCatalog
import c2cw.bymusic.feature.netease.NeteaseViewModel
import c2cw.bymusic.feature.kugou.presentation.KugouDiscoveryViewModel
import c2cw.bymusic.feature.kugou.presentation.KugouViewModel
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

val appModule = module {
    single {
        Room.databaseBuilder(
            context = androidApplication(),
            klass = PlaylistDatabase::class.java,
            name = "playlist.db"
        )
            .addMigrations(MIGRATION_1_2)
            .addMigrations(MIGRATION_2_3)
            //.addCallback(DEFAULT_PLAYLISTS_CALLBACK)
            .build()
            .dao
    }

    single {
        Room.databaseBuilder(androidApplication(), FavoritesDatabase::class.java, "favorites.db")
            .build().dao
    }

    single { CoroutineScope(Dispatchers.IO + SupervisorJob()) }
    single { PlaybackCheckpointStore(androidApplication(), get()) }

    // Online playback foundation. Koin singles are created on first use only.
    single {
        val access = (androidApplication() as App).networkAccess
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
        access.createClient(builder)
    }
    // MusicFree-format plugins are imported by the user, separately from built-in sources.
    single<PluginHttpClient> { OkHttpPluginHttpClient(get()) }
    single {
        val app = androidApplication()
        val version = runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull() ?: "0.0.0"
        PluginHost(
            libraries = AssetPluginLibrarySource(app),
            http = get(),
            log = PluginLogcat::log,
            appVersion = version
        )
    }
    single { PluginStore(java.io.File(androidApplication().filesDir, PluginStore.DIR_NAME)) }
    single {
        OnlineMusicItemStore(
            java.io.File(
                java.io.File(androidApplication().filesDir, PluginStore.DIR_NAME),
                OnlineMusicItemStore.FILE_NAME
            )
        )
    }
    single { PluginManager(get(), get(), HttpPluginSourceFetcher(get())) }
    single { PluginMusicService(get(), get()) }
    single { OnlineDownloadPipeline(androidApplication(), get(), DownloadTransfer(get()), get(), get()) }
    // getMediaSource from the track's plugin, highest quality first, one tier down at a time.
    single<OnlineMediaResolver> {
        val plugins = PluginOnlineMediaResolver(get(), androidApplication()::getString)
        val kugou = get<KugouCatalog>()
        val netease = get<NeteaseCatalog>()
        val neteaseUnavailable = androidApplication().getString(R.string.netease_unavailable)
        object : OnlineMediaResolver {
            override suspend fun resolve(request: ResolveRequest) =
                when (request.id.pluginId) {
                    NETEASE_SOURCE -> netease.resolve(request.id, neteaseUnavailable)
                    KUGOU_SOURCE -> {
                        try {
                            kugou.resolve(request.id)
                        } catch (e: c2cw.bymusic.feature.kugou.data.KugouError) {
                            throw c2cw.bymusic.core.domain.online.OnlineResolveException("KuGou rejected the playback request", e)
                        }
                    }
                    else -> plugins.resolve(request)
                }
        }
    }
    single<OnlineLyricsProvider> {
        val plugins = PluginOnlineLyricsProvider(get())
        val kugou = KugouOnlineLyricsProvider(get())
        object : OnlineLyricsProvider {
            override suspend fun lyrics(id: c2cw.bymusic.core.domain.online.OnlineMediaId) =
                if (id.pluginId == KUGOU_SOURCE) kugou.lyrics(id) else plugins.lyrics(id)
        }
    }
    viewModelOf(::PluginsViewModel)
    single { KugouApi(get()) }
    single { KugouAccount(androidApplication(), (androidApplication() as App).networkAccess, get()) }
    viewModelOf(::KugouViewModel)
    single { KugouCatalog(get(), get()) }
    viewModelOf(::KugouDiscoveryViewModel)
    single { NeteaseCatalog(get()) }
    viewModelOf(::NeteaseViewModel)
    single { OnlineSearchHistoryStore(androidApplication(), get()) }
    viewModelOf(::OnlineSearchViewModel)

    singleOf(::AbstractTracksScanner)
    singleOf(::LyricsParser)
    singleOf(::FoldersRepository)
    singleOf(::SafManager)
    singleOf(::UserPreferences)
    singleOf(::EqualizerManager)
    singleOf(::AndroidAutoHelper)
    singleOf(::WidgetsHelper)
    singleOf(::PlaylistCleanup)
    singleOf(::FoldersClassifier)



    viewModelOf(::MusicViewModel)
    viewModelOf(::MetadataViewModel)
    viewModelOf(::PlaylistViewModel)
    viewModelOf(::PlaylistDetailsViewModel)
    viewModelOf(::QuickPlayViewModel)
    viewModelOf(::ArtistsViewModel)
    viewModelOf(::ArtistDetailsViewModel)
    viewModelOf(::AlbumsViewModel)
    viewModelOf(::AlbumDetailsViewModel)
    viewModelOf(::MainViewModel)
    viewModelOf(::PlaybackSettingsViewModel)
    viewModelOf(::NowPlayingButtonsViewModel)
    viewModelOf(::TransformerViewModel)
    viewModelOf(::DeletionViewModel)
    viewModelOf(::LyricsEditorViewModel)
    viewModelOf(::SettingsLibraryViewModel)
    viewModelOf(::SetupViewModel)
    viewModelOf(::TracksDetailsDialogViewModel)
    viewModelOf(::BackupViewModel)

    // Song recognition: plugin-provided only. No plugin runtime yet, so the registry is
    // empty and no entry is shown. No built-in service, no keys.
    single<RecognitionPluginRegistry> { BuiltInRecognitionRegistry(KugouRecognition(get())) }
    single {
        RecognitionHistoryStore(
            java.io.File(androidApplication().filesDir, RecognitionHistoryStore.FILE_NAME)
        )
    }
    single { RecognitionAudioFiles(androidApplication().cacheDir) }
    factory {
        RecognitionSession(
            recorder = AndroidAudioRecorder(androidApplication()),
            audioFiles = get(),
            registry = get(),
            history = get()
        )
    }
    viewModelOf(::RecognitionViewModel)
}
