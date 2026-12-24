package app.quire.android.ui.reader

import kotlinx.coroutines.flow.first
import app.quire.android.ui.theme.QuireShapes
import app.quire.android.ui.common.floating
import app.quire.android.ui.common.IconAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import app.quire.android.pdf.AndroidPageRasterizer
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import app.quire.android.ui.QuireStrings
import app.quire.android.ui.theme.QuireIcon
import app.quire.android.ui.theme.QuireIcons
import app.quire.android.ui.theme.Quire
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The original PDF, page by page.
 *
 * Offered when reflow was not confident enough to present a book — a scan OCR could
 * not read, or a layout too irregular to reconstruct. The brief is explicit that
 * such a book should still be readable rather than rejected, and a page image is
 * always faithful even when reflowed text would not be.
 *
 * Pages render lazily and are cached as they are seen. Rendering a whole PDF up
 * front would be gigabytes of bitmap for a long document.
 */
@Composable
fun PdfFallbackScreen(
    file: File,
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialPage: Int = 0,
    onPageChanged: (Int) -> Unit = {},
    /** How many pages the file has, once it is known. Progress is measured against it. */
    onPageCount: (Int) -> Unit = {},
    /**
     * The last page has come into view.
     *
     * Not the same as [onPageChanged] reaching it: that is the page at the top of the
     * screen, and a short last page never gets there, so a scan could be read to its
     * end and sit at 98% for ever.
     */
    onEndSeen: () -> Unit = {},
) {
    val colors = Quire.colors
    val rasterizer = remember(file) { AndroidPageRasterizer(file) }
    var pageCount by remember(file) { mutableStateOf(0) }
    var counted by remember(file) { mutableStateOf(false) }
    val rendered = remember(file) { mutableStateMapOf<Int, ImageBitmap>() }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialPage)

    // Saved as the reader scrolls, not on the way out: a scan is most often left by
    // locking the phone, and a position only written on a clean exit is a position
    // usually lost.
    LaunchedEffect(listState, pageCount) {
        snapshotFlow { listState.firstVisibleItemIndex }
            .distinctUntilChanged()
            .collect { if (pageCount > 0) onPageChanged(it) }
    }

    LaunchedEffect(listState, pageCount) {
        // One page is all visible the moment it opens, which is not reading it.
        if (pageCount > 1) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index }
                .first { it == pageCount - 1 }
            onEndSeen()
        }
    }

    LaunchedEffect(file) {
        pageCount = withContext(Dispatchers.IO) {
            runCatching { rasterizer.pageCount() }.getOrDefault(0)
        }
        counted = true
        if (pageCount > 0) onPageCount(pageCount)
        // The list was empty until now, so the page asked for could not be scrolled to
        // when it was created.
        if (initialPage in 1 until pageCount) listState.scrollToItem(initialPage)
    }

    Box(modifier.fillMaxSize().background(colors.bg)) {
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(QuireIcons.Back, QuireStrings.BACK, onBack)
            Column(
                Modifier.weight(1f).padding(end = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    title, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.labelMedium,
                )
                Text(
                    QuireStrings.ORIGINAL_PAGES, color = colors.muted,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
        }

        if (pageCount == 0) {
            // Two different blanks. Before the file has been looked at there is nothing
            // to say; after it has, and it held no pages, there is.
            if (counted) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "This file couldn't be opened.", color = colors.muted,
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
            return@Column
        }

        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 12.dp, vertical = 12.dp,
            ),
        ) {
            items((0 until pageCount).toList()) { index ->
                // Render on first sight, then keep it. Scrolling back should not
                // re-rasterize a page that has already been paid for.
                LaunchedEffect(index) {
                    if (rendered[index] != null) return@LaunchedEffect
                    val bitmap = withContext(Dispatchers.IO) {
                        runCatching {
                            val bytes = rasterizer.rasterize(index, RENDER_DPI)
                            android.graphics.BitmapFactory
                                .decodeByteArray(bytes, 0, bytes.size)
                                ?.asImageBitmap()
                        }.getOrNull()
                    }
                    if (bitmap != null) rendered[index] = bitmap
                }

                val bitmap = rendered[index]
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // The page's own shape once it is known. Every page used to be
                        // boxed as US Letter, which left bars down a tall one.
                        .aspectRatio(bitmap?.let { it.width.toFloat() / it.height } ?: PAGE_ASPECT)
                        .clip(QuireShapes.chip)
                        .background(colors.bgAlt),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap,
                            contentDescription = "Page ${index + 1}",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Text(
                            "${index + 1}",
                            color = colors.muted,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    if (pageCount > 0) {
        val at by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 20.dp)
                .floating(QuireShapes.button)
                .padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            Text(
                "Page $at of $pageCount", color = colors.ink,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
    }
}

/** Enough to read on a phone without the memory cost of print resolution. */
private const val RENDER_DPI = 160

/** US Letter; close enough for a placeholder before the page is measured. */
private const val PAGE_ASPECT = 0.773f
