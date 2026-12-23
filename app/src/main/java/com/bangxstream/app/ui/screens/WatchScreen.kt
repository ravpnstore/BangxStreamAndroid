package com.bangxstream.app.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bangxstream.app.data.local.LocalStorage
import com.bangxstream.app.data.model.EpisodeDetails
import com.bangxstream.app.data.model.HistoryItem
import com.bangxstream.app.data.repository.AnimeSource
import com.bangxstream.app.ui.components.EmptyView
import com.bangxstream.app.ui.components.ErrorView
import com.bangxstream.app.ui.components.LoadingView
import com.bangxstream.app.ui.theme.CardSurface
import com.bangxstream.app.ui.theme.ObsidianBg
import com.bangxstream.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface WatchUiState {
    data object Loading : WatchUiState
    data class Success(val details: EpisodeDetails) : WatchUiState
    data class Error(val message: String) : WatchUiState
}

class WatchViewModel(
    private val episodeId: String,
    private val fallbackPoster: String,
    private val source: AnimeSource,
    private val storage: LocalStorage
) : ViewModel() {

    private val _state = MutableStateFlow<WatchUiState>(WatchUiState.Loading)
    val state: StateFlow<WatchUiState> = _state.asStateFlow()

    init {
        loadEpisode()
    }

    fun loadEpisode() {
        viewModelScope.launch {
            _state.value = WatchUiState.Loading
            runCatching { source.getEpisodeDetails(episodeId) }
                .onSuccess { details ->
                    _state.value = WatchUiState.Success(details)
                    storage.recordHistory(
                        HistoryItem(
                            episodeId = details.episodeId,
                            episodeTitle = details.title,
                            episodeNumber = details.episodeNumber,
                            seriesSlug = details.seriesSlug,
                            seriesName = details.seriesName,
                            poster = fallbackPoster
                        )
                    )
                }
                .onFailure {
                    _state.value = WatchUiState.Error(
                        it.localizedMessage ?: "Gagal memuat halaman nonton"
                    )
                }
        }
    }

    class Factory(
        private val episodeId: String,
        private val fallbackPoster: String,
        private val source: AnimeSource,
        private val storage: LocalStorage
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            WatchViewModel(episodeId, fallbackPoster, source, storage) as T
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WatchScreen(
    viewModel: WatchViewModel,
    onBack: () -> Unit,
    onNavigateEpisode: (episodeId: String) -> Unit,
    onOpenAnimeDetail: (animeSlug: String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var reloadCounter by remember { mutableIntStateOf(0) }
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var fullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    fun exitFullscreen() {
        fullscreenCallback?.onCustomViewHidden()
        fullscreenView = null
        fullscreenCallback = null
        activity?.setImmersiveLandscape(false)
    }

    BackHandler(enabled = fullscreenView != null) {
        exitFullscreen()
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.setImmersiveLandscape(false)
        }
    }

    if (fullscreenView != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            AndroidView(
                factory = { ctx ->
                    FrameLayout(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    container.removeAllViews()
                    fullscreenView?.let { view ->
                        (view.parent as? ViewGroup)?.removeView(view)
                        container.addView(view)
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = (state as? WatchUiState.Success)?.details?.title ?: "Pemutar Video",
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
                IconButton(onClick = { reloadCounter++ }) {
                    Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Muat ulang player")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
        )

        when (val ui = state) {
            is WatchUiState.Loading -> LoadingView("Menyiapkan pemutar video...")
            is WatchUiState.Error -> ErrorView(
                message = ui.message,
                onRetry = { viewModel.loadEpisode() }
            )
            is WatchUiState.Success -> {
                val ep = ui.details
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        if (ep.streamingUrl.isBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color.Black)
                            ) {
                                EmptyView("URL streaming tidak tersedia untuk episode ini")
                            }
                        } else {
                            EmbedVideoPlayer(
                                url = ep.streamingUrl,
                                reloadKey = reloadCounter,
                                onEnterFullscreen = { view, callback ->
                                    fullscreenView = view
                                    fullscreenCallback = callback
                                    activity?.setImmersiveLandscape(true)
                                },
                                onExitFullscreen = {
                                    fullscreenView = null
                                    fullscreenCallback = null
                                    activity?.setImmersiveLandscape(false)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color.Black)
                            )
                        }
                    }

                    item {
                        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                            Text(
                                text = ep.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            if (ep.releasedOn.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Dirilis: ${ep.releasedOn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { ep.prevEpisodeId?.let(onNavigateEpisode) },
                                    enabled = ep.hasPrevEpisode && ep.prevEpisodeId != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Sebelumnya")
                                }
                                Button(
                                    onClick = { ep.nextEpisodeId?.let(onNavigateEpisode) },
                                    enabled = ep.hasNextEpisode && ep.nextEpisodeId != null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Berikutnya")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null
                                    )
                                }
                            }

                            if (ep.seriesSlug.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { onOpenAnimeDetail(ep.seriesSlug) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.List,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Detail & Semua Episode")
                                }
                            }

                            if (ep.streamingUrl.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    OutlinedButton(
                                        onClick = { openExternalUrl(context, ep.streamingUrl) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Buka Player di Browser")
                                    }
                                }
                            }
                        }
                    }

                    if (ep.downloadFormats.isNotEmpty()) {
                        item {
                            Text(
                                text = "Link Unduhan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                        }

                        ep.downloadFormats.forEach { format ->
                            item(key = "dl_${format.title}") {
                                Card(
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardSurface),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = format.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        format.qualities.forEach { q ->
                                            Text(
                                                text = if (q.size.isNotBlank()) "${q.title} (${q.size})" else q.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                q.links.forEach { link ->
                                                    OutlinedButton(
                                                        onClick = { openExternalUrl(context, link.url) },
                                                        contentPadding = PaddingValues(
                                                            horizontal = 12.dp,
                                                            vertical = 4.dp
                                                        )
                                                    ) {
                                                        Text(
                                                            text = link.title,
                                                            style = MaterialTheme.typography.labelSmall
                                                        )
                                                    }
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(8.dp))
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

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun EmbedVideoPlayer(
    url: String,
    reloadKey: Int,
    onEnterFullscreen: (View, WebChromeClient.CustomViewCallback) -> Unit,
    onExitFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val allowedHost = remember(url) {
        runCatching { Uri.parse(url).host.orEmpty().lowercase() }.getOrDefault("")
    }

    AndroidView(
        factory = { context ->
            WebView(context).apply {
                setBackgroundColor(android.graphics.Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    loadWithOverviewMode = true
                    useWideViewPort = true
                    builtInZoomControls = false
                    setSupportMultipleWindows(false)
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val targetHost = request?.url?.host?.lowercase().orEmpty()
                        // Cegah redirect popup/iklan keluar dari domain embed
                        return allowedHost.isNotEmpty() &&
                            targetHost.isNotEmpty() &&
                            !targetHost.endsWith(allowedHost)
                    }
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                        if (view != null && callback != null) {
                            onEnterFullscreen(view, callback)
                        }
                    }

                    override fun onHideCustomView() {
                        onExitFullscreen()
                    }
                }
                tag = url to reloadKey
                loadUrl(url)
            }
        },
        update = { webView ->
            val currentTag = webView.tag as? Pair<*, *>
            val desiredTag = url to reloadKey
            if (currentTag != desiredTag) {
                webView.tag = desiredTag
                webView.loadUrl(url)
            }
        },
        onRelease = { webView ->
            webView.stopLoading()
            webView.destroy()
        },
        modifier = modifier
    )
}

private fun openExternalUrl(context: Context, url: String) {
    runCatching {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun Activity.setImmersiveLandscape(enabled: Boolean) {
    val controller = WindowCompat.getInsetsController(window, window.decorView)
    if (enabled) {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    } else {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        controller.show(WindowInsetsCompat.Type.systemBars())
    }
}
