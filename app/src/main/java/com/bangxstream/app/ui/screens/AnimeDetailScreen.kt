package com.bangxstream.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bangxstream.app.data.local.LocalStorage
import com.bangxstream.app.data.model.AnimeDetails
import com.bangxstream.app.data.model.BookmarkItem
import com.bangxstream.app.data.model.EpisodeItem
import com.bangxstream.app.data.repository.AnimeSource
import com.bangxstream.app.ui.components.ErrorView
import com.bangxstream.app.ui.components.InfoChip
import com.bangxstream.app.ui.components.LoadingView
import com.bangxstream.app.ui.components.PosterImage
import com.bangxstream.app.ui.theme.CardSurface
import com.bangxstream.app.ui.theme.ObsidianBg
import com.bangxstream.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AnimeDetailUiState {
    data object Loading : AnimeDetailUiState
    data class Success(val details: AnimeDetails) : AnimeDetailUiState
    data class Error(val message: String) : AnimeDetailUiState
}

class AnimeDetailViewModel(
    private val animeId: String,
    private val source: AnimeSource,
    private val storage: LocalStorage
) : ViewModel() {

    private val _state = MutableStateFlow<AnimeDetailUiState>(AnimeDetailUiState.Loading)
    val state: StateFlow<AnimeDetailUiState> = _state.asStateFlow()

    val isBookmarked: StateFlow<Boolean> = storage.bookmarksFlow
        .map { list -> list.any { it.slug == animeId } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val watchedEpisodeIds: StateFlow<Set<String>> = storage.historyFlow
        .map { list -> list.map { it.episodeId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    init {
        loadDetails()
    }

    fun loadDetails() {
        viewModelScope.launch {
            _state.value = AnimeDetailUiState.Loading
            runCatching { source.getAnimeDetails(animeId) }
                .onSuccess { _state.value = AnimeDetailUiState.Success(it) }
                .onFailure {
                    _state.value = AnimeDetailUiState.Error(
                        it.localizedMessage ?: "Gagal memuat detail anime"
                    )
                }
        }
    }

    fun toggleBookmark(details: AnimeDetails) {
        viewModelScope.launch {
            storage.toggleBookmark(
                BookmarkItem(
                    slug = details.slug,
                    title = details.title,
                    poster = details.poster,
                    type = details.type,
                    status = details.status
                )
            )
        }
    }

    class Factory(
        private val animeId: String,
        private val source: AnimeSource,
        private val storage: LocalStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AnimeDetailViewModel(animeId, source, storage) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AnimeDetailScreen(
    viewModel: AnimeDetailViewModel,
    onBack: () -> Unit,
    onEpisodeClick: (episodeId: String, poster: String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isBookmarked by viewModel.isBookmarked.collectAsStateWithLifecycle()
    val watchedIds by viewModel.watchedEpisodeIds.collectAsStateWithLifecycle()
    var expandSynopsis by rememberSaveable { mutableStateOf(false) }
    var oldestFirst by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = (state as? AnimeDetailUiState.Success)?.details?.title ?: "Detail Anime",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali"
                    )
                }
            },
            actions = {
                val success = state as? AnimeDetailUiState.Success
                if (success != null) {
                    IconButton(onClick = { viewModel.toggleBookmark(success.details) }) {
                        Icon(
                            imageVector = if (isBookmarked) {
                                Icons.Rounded.Bookmark
                            } else {
                                Icons.Rounded.BookmarkBorder
                            },
                            contentDescription = "Bookmark",
                            tint = if (isBookmarked) MaterialTheme.colorScheme.primary else TextSecondary
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
        )

        when (val ui = state) {
            is AnimeDetailUiState.Loading -> LoadingView("Memuat detail anime...")
            is AnimeDetailUiState.Error -> ErrorView(
                message = ui.message,
                onRetry = { viewModel.loadDetails() }
            )
            is AnimeDetailUiState.Success -> {
                val d = ui.details
                val sortedEpisodes = remember(d.episodeList, oldestFirst) {
                    if (oldestFirst) d.episodeList.reversed() else d.episodeList
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            PosterImage(
                                url = d.poster,
                                contentDescription = d.title,
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(172.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = d.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (d.rating.isNotBlank()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Rounded.Star,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(3.dp))
                                            Text(
                                                text = d.rating,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                    if (d.type.isNotBlank()) InfoChip(d.type)
                                    if (d.status.isNotBlank()) InfoChip(d.status)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                if (d.studio.isNotBlank()) {
                                    MetaLine("Studio", d.studio)
                                }
                                if (d.season.isNotBlank()) {
                                    MetaLine("Musim", d.season)
                                }
                                if (d.duration.isNotBlank()) {
                                    MetaLine("Durasi", d.duration)
                                }
                            }
                        }
                    }

                    if (d.episodeList.isNotEmpty()) {
                        item {
                            val firstToPlay = d.episodeList.last()
                            Button(
                                onClick = { onEpisodeClick(firstToPlay.episodeId, d.poster) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Mulai Tonton Ep ${firstToPlay.episode}")
                            }
                        }
                    }

                    if (d.genres.isNotEmpty()) {
                        item {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                d.genres.forEach { genre ->
                                    InfoChip(text = genre)
                                }
                            }
                        }
                    }

                    if (d.synopsis.isNotBlank()) {
                        item {
                            Column {
                                Text(
                                    text = "Sinopsis",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = d.synopsis,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                    maxLines = if (expandSynopsis) Int.MAX_VALUE else 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                                TextButton(
                                    onClick = { expandSynopsis = !expandSynopsis },
                                    contentPadding = PaddingValues(0.dp)
                                ) {
                                    Text(if (expandSynopsis) "Ringkas" else "Baca selengkapnya")
                                }
                            }
                        }
                    }

                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Daftar Episode (${d.episodeList.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { oldestFirst = !oldestFirst }) {
                                Icon(
                                    imageVector = Icons.Rounded.SwapVert,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (oldestFirst) "Terlama" else "Terbaru")
                            }
                        }
                    }

                    items(sortedEpisodes, key = { it.episodeId }) { ep ->
                        EpisodeRowCard(
                            episode = ep,
                            watched = ep.episodeId in watchedIds,
                            onClick = { onEpisodeClick(ep.episodeId, d.poster) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetaLine(label: String, value: String) {
    Text(
        text = "$label: $value",
        style = MaterialTheme.typography.bodySmall,
        color = TextSecondary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun EpisodeRowCard(
    episode: EpisodeItem,
    watched: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Episode ${episode.episode}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (episode.date.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = episode.date,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
            if (watched) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Sudah ditonton",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = "Putar",
                tint = TextSecondary
            )
        }
    }
}
