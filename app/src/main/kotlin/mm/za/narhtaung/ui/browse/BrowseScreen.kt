package mm.za.narhtaung.ui.browse

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import mm.za.narhtaung.R
import mm.za.narhtaung.browse.WebSession
import mm.za.narhtaung.extract.ResolvedAudio
import mm.za.narhtaung.ui.appContainer
import mm.za.narhtaung.ui.components.IconAction
import mm.za.narhtaung.ui.library.videoDetails
import mm.za.narhtaung.ui.resolveErrorText

@Composable
fun BrowseScreen(onOpenSettings: () -> Unit) {
    val container = appContainer()
    val viewModel = viewModel { BrowseViewModel(container.trackRepository, container.playbackController) }
    val browseTitle = stringResource(R.string.browse_title)
    val panel by viewModel.panel.collectAsStateWithLifecycle()

    var webView by remember { mutableStateOf<WebView?>(null) }
    var address by remember { mutableStateOf("") }
    var canGoBack by remember { mutableStateOf(false) }
    var isSignedIn by remember { mutableStateOf(WebSession.isSignedIn()) }
    val focusManager = LocalFocusManager.current

    BackHandler(enabled = canGoBack) { webView?.goBack() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.browse_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            if (isSignedIn) {
                Row(Modifier.clickable(onClick = onOpenSettings), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painterResource(R.drawable.ic_check),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        stringResource(R.string.browse_signed_in),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
            }
        }
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconAction(R.drawable.ic_back, stringResource(R.string.action_back), { webView?.goBack() })
            AddressField(
                address = address,
                onAddressChange = { address = it },
                onGo = {
                    focusManager.clearFocus()
                    if (address.isNotBlank()) webView?.loadUrl(WebSession.urlFor(address))
                },
                modifier = Modifier.weight(1f),
            )
            IconAction(R.drawable.ic_forward, stringResource(R.string.browse_reload), { webView?.reload() })
        }
        WebPage(
            savedState = viewModel.webViewState,
            onCreated = { webView = it },
            onPageChanged = { url, canNavigateBack ->
                address = url
                canGoBack = canNavigateBack
                isSignedIn = WebSession.isSignedIn()
                viewModel.onPageChanged(url)
            },
            onReleased = { state ->
                viewModel.webViewState = state
                webView = null
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(12.dp)),
        )
        VideoFoundPanel(
            panel = panel,
            onPlayNow = { viewModel.playNow(it, browseTitle) },
            onDownload = viewModel::download,
            onRetry = viewModel::retry,
        )
    }
}

@Composable
private fun AddressField(
    address: String,
    onAddressChange: (String) -> Unit,
    onGo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        if (address.isEmpty()) {
            Text(
                stringResource(R.string.browse_address_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        BasicTextField(
            value = address,
            onValueChange = onAddressChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { onGo() }),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** The site's real page. JavaScript is needed for the site to work at all. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPage(
    savedState: Bundle?,
    onCreated: (WebView) -> Unit,
    onPageChanged: (url: String, canGoBack: Boolean) -> Unit,
    onReleased: (Bundle) -> Unit,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                webViewClient = object : WebViewClient() {
                    // The site is a single-page app: most navigations only show up as history updates.
                    override fun doUpdateVisitedHistory(view: WebView, url: String, isReload: Boolean) {
                        onPageChanged(url, view.canGoBack())
                    }

                    override fun onPageFinished(view: WebView, url: String) {
                        onPageChanged(url, view.canGoBack())
                    }

                    /** Stay inside the WebView for web pages; ignore app-launching links (intent://, market://). */
                    override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                        request.url.scheme != "https" && request.url.scheme != "http"
                }
                if (savedState != null) restoreState(savedState) else loadUrl(WebSession.HOME_URL)
                onCreated(this)
            }
        },
        onRelease = { view ->
            onReleased(Bundle().also(view::saveState))
            view.destroy()
        },
    )
}

@Composable
private fun VideoFoundPanel(
    panel: VideoPanel,
    onPlayNow: (ResolvedAudio) -> Unit,
    onDownload: (ResolvedAudio) -> Unit,
    onRetry: () -> Unit,
) {
    if (panel == VideoPanel.Hidden) return
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            stringResource(R.string.browse_video_found),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        when (panel) {
            VideoPanel.Hidden -> Unit
            VideoPanel.LookingUp -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(10.dp))
                Text(stringResource(R.string.browse_looking_up), style = MaterialTheme.typography.bodyMedium)
            }
            is VideoPanel.Failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    resolveErrorText(panel.error),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onRetry) { Text(stringResource(R.string.action_retry)) }
            }
            is VideoPanel.Found -> {
                Text(
                    panel.audio.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    videoDetails(panel.audio),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onPlayNow(panel.audio) },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_play),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.browse_play_now),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                    Button(
                        onClick = { onDownload(panel.audio) },
                        enabled = !panel.isDownloadStarted,
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(
                            painterResource(
                                if (panel.isDownloadStarted) R.drawable.ic_check else R.drawable.ic_download,
                            ),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (panel.isDownloadStarted) R.string.browse_in_library else R.string.track_download,
                            ),
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
