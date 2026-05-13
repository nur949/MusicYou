package com.github.musicyou.ui.screens.local

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.musicyou.LocalPlayerPadding
import com.github.musicyou.LocalPlayerServiceBinder
import com.github.musicyou.R
import com.github.musicyou.models.ActionInfo
import com.github.musicyou.models.LocalMenuState
import com.github.musicyou.models.Song
import com.github.musicyou.ui.components.CoverScaffold
import com.github.musicyou.ui.components.NonQueuedMediaItemMenu
import com.github.musicyou.ui.items.LocalSongItem
import com.github.musicyou.utils.asMediaItem
import com.github.musicyou.utils.enqueue
import com.github.musicyou.utils.forcePlayAtIndex
import com.github.musicyou.utils.forcePlayFromBeginning
import com.github.musicyou.utils.isAtLeastAndroid13
import com.github.musicyou.viewmodels.LocalSongsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocalSongs(
    onBack: () -> Unit
) {
    val viewModel: LocalSongsViewModel = viewModel()
    val songs by viewModel.songs.collectAsState()
    val binder = LocalPlayerServiceBinder.current
    val menuState = LocalMenuState.current
    val playerPadding = LocalPlayerPadding.current

    val permission = if (isAtLeastAndroid13) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.loadSongs()
        }
    }

    LaunchedEffect(Unit) {
        launcher.launch(permission)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.local_files)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (songs == null) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (songs!!.isEmpty()) {
                Text(text = "No local songs found", modifier = Modifier.align(Alignment.Center))
            } else {
                val localSongs = songs!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = playerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item(key = "header") {
                        CoverScaffold(
                            primaryButton = ActionInfo(
                                enabled = localSongs.isNotEmpty(),
                                onClick = {
                                    binder?.stopRadio()
                                    binder?.player?.forcePlayFromBeginning(
                                        localSongs.shuffled().map(Song::asMediaItem)
                                    )
                                },
                                icon = Icons.Outlined.Shuffle,
                                description = R.string.shuffle
                            ),
                            secondaryButton = ActionInfo(
                                enabled = localSongs.isNotEmpty(),
                                onClick = {
                                    binder?.player?.enqueue(localSongs.map(Song::asMediaItem))
                                },
                                icon = Icons.AutoMirrored.Outlined.PlaylistPlay,
                                description = R.string.enqueue
                            ),
                            content = {} // No thumbnail for local songs overall
                        )
                    }

                    item(key = "spacer") {
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    itemsIndexed(localSongs, key = { _, song -> song.id }) { index, song ->
                        LocalSongItem(
                            song = song,
                            onClick = {
                                binder?.stopRadio()
                                binder?.player?.forcePlayAtIndex(
                                    localSongs.map(Song::asMediaItem),
                                    index
                                )
                            },
                            onLongClick = {
                                menuState.display {
                                    NonQueuedMediaItemMenu(
                                        onDismiss = menuState::hide,
                                        mediaItem = song.asMediaItem
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
