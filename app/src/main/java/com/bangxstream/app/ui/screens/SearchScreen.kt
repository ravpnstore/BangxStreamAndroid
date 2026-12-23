package com.bangxstream.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bangxstream.app.data.model.AnimeSearchCard
import com.bangxstream.app.data.repository.AnimeSource
import com.bangxstream.app.ui.components.AnimePosterCard
import com.bangxstream.app.ui.components.EmptyView
import com.bangxstream.app.ui.components.ErrorView
import com.bangxstream.app.ui.components.LoadingView
import com.bangxstream.app.ui.theme.CardSurface
import com.bangxstream.app.ui.theme.ObsidianBg
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SearchUiState {
    data object Idle : SearchUiState
    data object Loading : SearchUiState
    data class Success(val results: List<AnimeSearchCard>, val query: String) : SearchUiState
    data class Error(val message: String) : SearchUiState
}

class SearchViewModel(private val source: AnimeSource) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _state = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    fun onQueryChange(value: String) {
        _query.value = value
        if (value.isBlank()) {
            _state.value = SearchUiState.Idle
        }
    }

    fun submitSearch() {
        val q = _query.value.trim()
        if (q.isEmpty()) return
        viewModelScope.launch {
            _state.value = SearchUiState.Loading
            runCatching { source.search(q) }
                .onSuccess { _state.value = SearchUiState.Success(it, q) }
                .onFailure {
                    _state.value = SearchUiState.Error(
                        it.localizedMessage ?: "Gagal mencari anime"
                    )
                }
        }
    }

    class Factory(private val source: AnimeSource) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SearchViewModel(source) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onAnimeClick: (String) -> Unit
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val keyboard = LocalSoftwareKeyboardController.current

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Cari Anime", fontWeight = FontWeight.Bold) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
        )

        OutlinedTextField(
            value = query,
            onValueChange = viewModel::onQueryChange,
            placeholder = { Text("Contoh: One Piece, Naruto, Frieren...") },
            singleLine = true,
            leadingIcon = {
                Icon(imageVector = Icons.Rounded.Search, contentDescription = null)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { viewModel.onQueryChange("") }) {
                        Icon(imageVector = Icons.Rounded.Clear, contentDescription = "Hapus")
                    }
                }
            },
            shape = RoundedCornerShape(16.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = {
                    keyboard?.hide()
                    viewModel.submitSearch()
                }
            ),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CardSurface,
                unfocusedContainerColor = CardSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        )

        when (val ui = state) {
            is SearchUiState.Idle -> EmptyView(
                message = "Ketik judul anime lalu tekan cari",
                icon = Icons.Rounded.Search
            )
            is SearchUiState.Loading -> LoadingView("Mencari \"$query\"...")
            is SearchUiState.Error -> ErrorView(
                message = ui.message,
                onRetry = { viewModel.submitSearch() }
            )
            is SearchUiState.Success -> {
                if (ui.results.isEmpty()) {
                    EmptyView("Anime \"${ui.query}\" tidak ditemukan")
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(ui.results, key = { it.slug }) { anime ->
                            AnimePosterCard(
                                title = anime.title,
                                poster = anime.poster,
                                badgeTopLeft = anime.type.ifBlank { null },
                                subtitle = anime.status.ifBlank { null },
                                onClick = { onAnimeClick(anime.slug) }
                            )
                        }
                    }
                }
            }
        }
    }
}
