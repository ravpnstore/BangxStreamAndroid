package com.bangxstream.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bangxstream.app.data.local.LocalStorage
import com.bangxstream.app.data.model.HistoryItem
import com.bangxstream.app.data.remote.RetrofitProvider
import com.bangxstream.app.ui.components.AnimePosterCard
import com.bangxstream.app.ui.components.EmptyView
import com.bangxstream.app.ui.components.PosterImage
import com.bangxstream.app.ui.theme.CardSurface
import com.bangxstream.app.ui.theme.ObsidianBg
import com.bangxstream.app.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    storage: LocalStorage,
    onAnimeClick: (String) -> Unit,
    onHistoryClick: (HistoryItem) -> Unit
) {
    val bookmarks by storage.bookmarksFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val history by storage.historyFlow.collectAsStateWithLifecycle(initialValue = emptyList())
    val baseUrl by storage.baseUrlFlow.collectAsStateWithLifecycle(
        initialValue = RetrofitProvider.DEFAULT_BASE_URL
    )
    val scope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showServerDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Koleksi", fontWeight = FontWeight.Bold) },
            actions = {
                if (selectedTab == 1 && history.isNotEmpty()) {
                    IconButton(onClick = { scope.launch { storage.clearHistory() } }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Hapus riwayat"
                        )
                    }
                }
                IconButton(onClick = { showServerDialog = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Atur server API"
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = ObsidianBg) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Bookmark (${bookmarks.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Riwayat (${history.size})") }
            )
        }

        when (selectedTab) {
            0 -> {
                if (bookmarks.isEmpty()) {
                    EmptyView(
                        message = "Belum ada anime yang di-bookmark",
                        icon = Icons.Rounded.BookmarkBorder
                    )
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(bookmarks, key = { it.slug }) { item ->
                            AnimePosterCard(
                                title = item.title,
                                poster = item.poster,
                                badgeTopLeft = item.type.ifBlank { null },
                                subtitle = item.status.ifBlank { null },
                                onClick = { onAnimeClick(item.slug) }
                            )
                        }
                    }
                }
            }
            else -> {
                if (history.isEmpty()) {
                    EmptyView(
                        message = "Riwayat tontonan masih kosong",
                        icon = Icons.Rounded.History
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(history, key = { it.episodeId }) { item ->
                            Card(
                                onClick = { onHistoryClick(item) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = CardSurface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PosterImage(
                                        url = item.poster,
                                        contentDescription = item.seriesName,
                                        modifier = Modifier
                                            .width(56.dp)
                                            .height(78.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.seriesName.ifBlank { item.episodeTitle },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = if (item.episodeNumber.isNotBlank()) {
                                                "Episode ${item.episodeNumber}"
                                            } else {
                                                item.episodeTitle
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Lanjut tonton",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showServerDialog) {
        var inputUrl by remember(baseUrl) { mutableStateOf(baseUrl) }
        AlertDialog(
            onDismissRequest = { showServerDialog = false },
            title = { Text("Server API BangxStream") },
            text = {
                Column {
                    Text(
                        text = "Emulator: http://10.0.2.2:3001/\nHP fisik: http://IP-LAPTOP:3001/\nProduction: https://domain-api-kamu/",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = inputUrl,
                        onValueChange = { inputUrl = it },
                        singleLine = true,
                        label = { Text("Base URL") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch { storage.setBaseUrl(inputUrl) }
                        showServerDialog = false
                    }
                ) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { showServerDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }
}
