package com.ayab.app.ui.files

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ayab.app.R
import com.ayab.app.domain.FileFolder
import com.ayab.app.domain.FileKind
import com.ayab.app.domain.SiteFile
import com.ayab.app.domain.matchesSearch
import com.ayab.app.ui.FilesViewModel
import com.ayab.app.ui.components.AyabCard
import com.ayab.app.ui.components.AyabIcon
import com.ayab.app.ui.components.CodeText
import com.ayab.app.ui.components.EmptyMessage
import com.ayab.app.ui.components.ScreenHeader
import com.ayab.app.ui.components.SearchField
import com.ayab.app.ui.components.SecondaryButton
import com.ayab.app.ui.components.arabic
import com.ayab.app.ui.components.ltr
import com.ayab.app.ui.theme.ayab

@Composable
fun FilesScreen(viewModel: FilesViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var folderId by rememberSaveable { mutableStateOf<String?>(null) }
    var openCode by rememberSaveable { mutableStateOf<String?>(null) }
    val folders = state.folders.orEmpty()
    val folder = folders.find { it.id == folderId }

    BackHandler(folder != null || query.isNotEmpty()) { if (query.isNotEmpty()) query = "" else folderId = null }

    Column(Modifier.fillMaxSize().statusBarsPadding().imePadding()) {
        ScreenHeader(folder?.name ?: stringResource(R.string.tab_files), if (folder != null) ({ folderId = null; query = "" }) else null)
        SearchField(query, { query = it }, stringResource(R.string.search_files), Modifier.padding(horizontal = 16.dp))
        when {
            state.failed -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyMessage(stringResource(R.string.load_failed), null)
                SecondaryButton(stringResource(R.string.retry), viewModel::load)
            }
            state.folders == null -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (query.isNotBlank()) {
                    // Search always covers every folder, as its hint says.
                    val found = folders.flatMap { parent -> parent.files.filter { matchesSearch(query, it.name, it.code, parent.name) } }
                    if (found.isEmpty()) item { EmptyMessage(stringResource(R.string.no_results, query.trim()), stringResource(R.string.no_results_hint)) }
                    items(found, key = { it.code }) { FileRow(it) { openCode = it.code } }
                } else if (folder != null) {
                    items(folder.files, key = { it.code }) { FileRow(it) { openCode = it.code } }
                } else {
                    items(folders, key = { it.id }) { FolderRow(it) { folderId = it.id } }
                }
            }
        }
    }

    val parent = folders.find { folderOf -> folderOf.files.any { it.code == openCode } }
    if (parent != null) FileSheet(parent.files.first { it.code == openCode }, parent) { openCode = null }
}

@Composable
private fun FolderRow(folder: FileFolder, onClick: () -> Unit) {
    AyabCard(Modifier.fillMaxWidth(), onClick) {
        Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(R.drawable.ic_folder)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(folder.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    pluralStringResource(R.plurals.files, folder.files.size, folder.files.size),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            AyabIcon(R.drawable.ic_chevron, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FileRow(file: SiteFile, onClick: () -> Unit) {
    AyabCard(Modifier.fillMaxWidth(), onClick) {
        Row(Modifier.heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(file.kind.icon)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                Text(file.name, style = MaterialTheme.typography.titleMedium)
                CodeText("${file.code} · ${file.revision}")
            }
        }
    }
}

@Composable
private fun IconTile(icon: Int) {
    Box(Modifier.size(52.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small), Alignment.Center) { AyabIcon(icon) }
}

private val FileKind.icon: Int
    get() = when (this) {
        FileKind.PDF -> R.drawable.ic_file_text
        FileKind.DRAWING -> R.drawable.ic_file_drawing
        FileKind.SHEET -> R.drawable.ic_file_sheet
        FileKind.IMAGE -> R.drawable.ic_file_image
    }

@Composable
private fun FileSheet(file: SiteFile, folder: FileFolder, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 16.dp).testTag("file_sheet")) {
            Text(file.name, style = MaterialTheme.typography.headlineSmall)
            CodeText(file.code)
            PlaceholderPage(file.kind)
            Text(stringResource(R.string.file_demo_body), Modifier.padding(bottom = 12.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Detail(stringResource(R.string.file_folder), folder.name)
            Detail(stringResource(R.string.file_revision), ltr(file.revision))
            Detail(stringResource(R.string.file_updated), file.updatedOn.arabic())
            Detail(stringResource(R.string.file_size), sizeText(file.sizeKb))
            SecondaryButton(stringResource(R.string.close), onDismiss, Modifier.fillMaxWidth().padding(top = 16.dp))
        }
    }
}

@Composable
private fun sizeText(kb: Int) =
    if (kb < 1000) stringResource(R.string.size_kb, "$kb") else stringResource(R.string.size_mb, "${kb / 1000}.${kb % 1000 / 100}")

@Composable
private fun Detail(name: String, value: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text(name, Modifier.width(112.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

/** A sketch of the kind of file, so the sheet does not pretend to show a real one. */
@Composable
private fun PlaceholderPage(kind: FileKind) {
    val line = MaterialTheme.ayab.floorDetail
    val fill = MaterialTheme.ayab.floor
    Canvas(
        Modifier.fillMaxWidth().padding(vertical = 12.dp).height(168.dp).clip(MaterialTheme.shapes.large)
            .background(MaterialTheme.colorScheme.background),
    ) {
        val w = size.width
        val h = size.height
        val pen = Stroke(2.dp.toPx())
        when (kind) {
            FileKind.DRAWING -> {
                drawRect(line, Offset(w * .14f, h * .16f), Size(w * .72f, h * .68f), style = pen)
                drawRect(fill, Offset(w * .4f, h * .34f), Size(w * .2f, h * .32f))
                drawRect(line, Offset(w * .4f, h * .34f), Size(w * .2f, h * .32f), style = pen)
                for (i in 1..4) drawLine(line, Offset(w * (.14f + .144f * i), h * .08f), Offset(w * (.14f + .144f * i), h * .92f), 1.dp.toPx())
            }
            FileKind.SHEET -> for (row in 0..5) for (col in 0..3) drawRect(
                if (row == 0) line else fill, Offset(w * (.12f + col * .19f), h * (.12f + row * .13f)), Size(w * .18f, h * .11f),
            )
            FileKind.PDF -> for (row in 0..6) drawRect(
                if (row == 0) line else fill, Offset(w * (if (row % 3 == 0) .4f else .2f), h * (.14f + row * .11f)), Size(w * (if (row % 3 == 0) .4f else .6f), h * .05f),
            )
            FileKind.IMAGE -> {
                drawCircle(line, h * .1f, Offset(w * .76f, h * .28f))
                for (floor in 0..5) drawRect(fill, Offset(w * .24f, h * (.86f - floor * .12f)), Size(w * .16f, h * .105f))
                for (floor in 0..3) drawRect(fill, Offset(w * .46f, h * (.86f - floor * .12f)), Size(w * .2f, h * .105f))
                drawLine(line, Offset(w * .1f, h * .97f), Offset(w * .9f, h * .97f), 2.dp.toPx())
            }
        }
    }
}
