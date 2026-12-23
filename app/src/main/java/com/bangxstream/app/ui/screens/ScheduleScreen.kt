package com.bangxstream.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bangxstream.app.data.model.ScheduleDay
import com.bangxstream.app.data.repository.AnimeSource
import com.bangxstream.app.ui.components.AnimePosterCard
import com.bangxstream.app.ui.components.EmptyView
import com.bangxstream.app.ui.components.ErrorView
import com.bangxstream.app.ui.components.LoadingView
import com.bangxstream.app.ui.theme.ObsidianBg
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ScheduleUiState {
    data object Loading : ScheduleUiState
    data class Success(val days: List<ScheduleDay>) : ScheduleUiState
    data class Error(val message: String) : ScheduleUiState
}

class ScheduleViewModel(private val source: AnimeSource) : ViewModel() {

    private val _state = MutableStateFlow<ScheduleUiState>(ScheduleUiState.Loading)
    val state: StateFlow<ScheduleUiState> = _state.asStateFlow()

    init {
        loadSchedule()
    }

    fun loadSchedule() {
        viewModelScope.launch {
            _state.value = ScheduleUiState.Loading
            runCatching { source.getSchedule() }
                .onSuccess { _state.value = ScheduleUiState.Success(it) }
                .onFailure {
                    _state.value = ScheduleUiState.Error(
                        it.localizedMessage ?: "Gagal memuat jadwal rilis"
                    )
                }
        }
    }

    class Factory(private val source: AnimeSource) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ScheduleViewModel(source) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel,
    onAnimeClick: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var selectedIndex by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Jadwal Rilis", fontWeight = FontWeight.Bold) },
            actions = {
                IconButton(onClick = { viewModel.loadSchedule() }) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Muat ulang")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
        )

        when (val ui = state) {
            is ScheduleUiState.Loading -> LoadingView("Memuat jadwal rilis...")
            is ScheduleUiState.Error -> ErrorView(
                message = ui.message,
                onRetry = { viewModel.loadSchedule() }
            )
            is ScheduleUiState.Success -> {
                if (ui.days.isEmpty()) {
                    EmptyView("Belum ada data jadwal rilis")
                } else {
                    val safeIndex = selectedIndex.coerceIn(0, ui.days.lastIndex)
                    val currentDay = ui.days[safeIndex]

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(ui.days) { index, day ->
                            FilterChip(
                                selected = index == safeIndex,
                                onClick = { selectedIndex = index },
                                label = { Text(day.day) }
                            )
                        }
                    }

                    if (currentDay.animeList.isEmpty()) {
                        EmptyView("Tidak ada rilis pada hari ${currentDay.day}")
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(currentDay.animeList, key = { "${currentDay.day}_${it.slug}" }) { item ->
                                AnimePosterCard(
                                    title = item.title,
                                    poster = item.poster,
                                    badgeTopLeft = item.episode.ifBlank { null },
                                    subtitle = item.status.ifBlank { null },
                                    onClick = { onAnimeClick(item.slug) },
                                    modifier = Modifier.padding(bottom = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
