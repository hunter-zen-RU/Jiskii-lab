package com.example.ui.apps

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.AppIconBadge
import com.example.ui.state.JiskiiViewModel
import com.example.ui.theme.LocalJiskiiColors

@Composable
fun MusicApp(viewModel: JiskiiViewModel) {
    val context = LocalContext.current
    val shell = LocalJiskiiColors.current
    val audio by viewModel.audioState.collectAsStateWithLifecycle()
    val currentTrack = audio.queue.getOrNull(audio.currentIndex)

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            var name = "Audio Track"
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) name = c.getString(idx) ?: name
            }
            viewModel.container.audioEngine.addLocalAudio(uri, name)
            viewModel.showToast("Loaded $name")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
            .padding(14.dp),
    ) {
        if (currentTrack != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppIconBadge(iconKey = "music", accentHex = currentTrack.accentHex, size = 50.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(currentTrack.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${currentTrack.artist}  •  ${if (audio.isPlaying) "PLAYING" else "PAUSED"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(currentTrack.accentHex),
                    )
                }
                TextButton(onClick = { audioPicker.launch(arrayOf("audio/*")) }) {
                    Icon(Icons.Rounded.LibraryMusic, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Load")
                }
            }

            Spacer(Modifier.height(12.dp))

            // Real-time Canvas waveform visualizer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF070C16))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
            ) {
                val samples = audio.waveformSamples
                if (samples.isNotEmpty()) {
                    val gap = 4.dp.toPx()
                    val barW = ((size.width - gap * (samples.size - 1)) / samples.size).coerceAtLeast(2f)
                    val accent = Color(currentTrack.accentHex)
                    samples.forEachIndexed { idx, amp ->
                        val h = (amp * size.height).coerceAtLeast(4f)
                        val x = idx * (barW + gap)
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = if (audio.isPlaying) accent else accent.copy(alpha = 0.35f),
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4f, 4f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Transport controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewModel.container.audioEngine.prevTrack() }) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev_track), modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(12.dp))
                FilledIconButton(
                    onClick = { viewModel.container.audioEngine.togglePlayPause() },
                    modifier = Modifier.size(52.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Color(currentTrack.accentHex)),
                ) {
                    Icon(
                        if (audio.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(R.string.cd_play_pause),
                        tint = Color(0xFF061018),
                        modifier = Modifier.size(28.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                IconButton(onClick = { viewModel.container.audioEngine.nextTrack() }) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next_track), modifier = Modifier.size(28.dp))
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("SYNTH & AUDIO QUEUE", style = MaterialTheme.typography.labelSmall, color = shell.accent)
        Spacer(Modifier.height(6.dp))

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            itemsIndexed(audio.queue, key = { _, t -> t.id }) { idx, track ->
                val selected = idx == audio.currentIndex
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (selected) Color(track.accentHex).copy(alpha = 0.2f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        )
                        .clickable { viewModel.container.audioEngine.selectTrack(idx) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIconBadge(iconKey = "music", accentHex = track.accentHex, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(track.title, style = MaterialTheme.typography.titleSmall)
                        Text(track.artist, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(track.durationLabel, style = MaterialTheme.typography.labelSmall, color = Color(track.accentHex))
                }
            }
        }
    }
}
