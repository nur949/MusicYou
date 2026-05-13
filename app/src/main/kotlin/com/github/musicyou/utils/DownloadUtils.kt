package com.github.musicyou.utils

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import androidx.media3.common.MediaItem
import com.github.innertube.Innertube
import com.github.innertube.requests.player
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch

object DownloadUtils {
    @OptIn(DelicateCoroutinesApi::class)
    fun download(context: Context, mediaItem: MediaItem) {
        val videoId = mediaItem.mediaId
        val title = mediaItem.mediaMetadata.title?.toString() ?: "Unknown"
        val artist = mediaItem.mediaMetadata.artist?.toString() ?: "Unknown"
        val fileName = "$title - $artist.mp3".replace(Regex("[\\\\/:*?\"<>|]"), "_")

        GlobalScope.launch(Dispatchers.IO) {
            val urlResult = Innertube.player(videoId = videoId)
            val url = urlResult?.getOrNull()?.streamingData?.highestQualityFormat?.url ?: return@launch

            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(title)
                .setDescription(artist)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, "Music/$fileName")
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)

            val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadManager.enqueue(request)
        }
    }
}
