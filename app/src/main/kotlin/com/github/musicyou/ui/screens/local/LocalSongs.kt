package com.github.musicyou.ui.screens.local

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.github.musicyou.LocalPlayerServiceBinder
import com.github.musicyou.ui.items.LocalSongItem
import com.github.musicyou.utils.asMediaItem
import com.github.musicyou.utils.forcePlayAtIndex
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
    val context = LocalContext.current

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
                title = { Text("Local Songs") },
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
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(songs!!, key = { it.id }) { song ->
                        LocalSongItem(
                            song = song,
                            onClick = {
                                binder?.player?.forcePlayAtIndex(
                                    songs!!.map { it.asMediaItem },
                                    songs!!.indexOf(song)
                                )
                            },
                            onLongClick = {
                                // Add to queue or playlist
                            }
                        )
                    }
                }
            }
        }
    }
}
