package com.ayab.app.ui.home

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ayab.app.R
import com.ayab.app.domain.LevelRef
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.RequisitionStatus
import com.ayab.app.domain.Tower
import com.ayab.app.ui.OrderViewModel
import com.ayab.app.ui.RequisitionsViewModel
import com.ayab.app.ui.components.AyabCard
import com.ayab.app.ui.components.AyabIcon
import com.ayab.app.ui.components.CodeText
import com.ayab.app.ui.components.DemoTag
import com.ayab.app.ui.components.PrimaryButton
import com.ayab.app.ui.components.RequisitionSummary
import com.ayab.app.ui.components.SecondaryButton
import com.ayab.app.ui.components.SectionTitle
import com.ayab.app.ui.components.placesText
import com.ayab.app.ui.theme.DeepGarnet
import com.ayab.app.ui.theme.ayab

@Composable
fun HomeScreen(
    viewModel: RequisitionsViewModel,
    order: OrderViewModel,
    onOrder: () -> Unit,
    onFiles: () -> Unit,
    onTrack: (String) -> Unit,
) {
    val all by viewModel.requisitions.collectAsStateWithLifecycle()
    val sending by viewModel.sending.collectAsStateWithLifecycle()
    val orderState by order.state.collectAsStateWithLifecycle()
    val waiting = all.filter { it.status == RequisitionStatus.WAITING }
    var confirming by rememberSaveable { mutableStateOf(false) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { if (it != null) photo = it }
    val takePhoto = {
        try {
            camera.launch(null)
        } catch (_: ActivityNotFoundException) {
            viewModel.show(R.string.photo_no_camera)
        }
    }

    LightStatusBarIcons()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { HomeTop(waiting) { confirming = true } }
        item {
            Row(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp)) {
                QuickAction(R.drawable.ic_plus, stringResource(R.string.quick_order), Modifier.weight(1f), onOrder)
                QuickAction(R.drawable.ic_folder, stringResource(R.string.quick_files), Modifier.weight(1f), onFiles)
                QuickAction(R.drawable.ic_camera, stringResource(R.string.quick_photo), Modifier.weight(1f), takePhoto)
            }
        }
        if (!orderState.draft.isEmpty) item {
            AyabCard(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp), onOrder) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AyabIcon(R.drawable.ic_draft, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Text(stringResource(R.string.draft_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            orderState.item?.name ?: placesText(orderState.draft.quantities.keys).ifEmpty { stringResource(R.string.draft_continue) },
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AyabIcon(R.drawable.ic_chevron, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { SectionTitle(stringResource(R.string.recent_title), Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 10.dp)) }
        items(all, key = { it.number }) { requisition ->
            AyabCard(Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), { onTrack(requisition.number) }) {
                RequisitionSummary(requisition, showStatus = true)
            }
        }
    }

    if (confirming) SendToConfirmSheet(
        waiting, sending,
        onConfirm = { numbers -> viewModel.sendToConfirm(numbers) { confirming = false } },
        onDismiss = { confirming = false },
    )
    photo?.let { PhotoSheet(it, onRetake = { photo = null; takePhoto() }, onDismiss = { photo = null }) }
}

/** The header is dark in both themes, so the clock and battery icons must be light while Home is open. */
@Composable
private fun LightStatusBarIcons() {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    DisposableEffect(window) {
        val controller = WindowCompat.getInsetsController(window, view)
        val before = controller.isAppearanceLightStatusBars
        controller.isAppearanceLightStatusBars = false
        onDispose { controller.isAppearanceLightStatusBars = before }
    }
}

/** Deep garnet band with both towers; floors that have a waiting requisition are lit. */
@Composable
private fun HomeTop(waiting: List<Requisition>, onReview: () -> Unit) {
    Box {
        Box(
            Modifier.fillMaxWidth()
                .clip(MaterialTheme.shapes.extraLarge.copy(topStart = CornerSize(0), topEnd = CornerSize(0)))
                .background(DeepGarnet).statusBarsPadding().height(196.dp),
        ) {
            TowerSkyline(
                waiting.flatMap { it.quantities.keys }.toSet(),
                Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 28.dp).width(92.dp).height(108.dp),
            )
        }
        Column(Modifier.statusBarsPadding().padding(horizontal = 16.dp)) {
            Column(Modifier.height(124.dp).padding(start = 4.dp), Arrangement.Center, Alignment.Start) {
                Text(stringResource(R.string.home_title), Modifier.semantics { heading() }, Color.White, style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(6.dp))
                DemoTag(color = Color.White)
            }
            WaitingCard(waiting, onReview)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TowerSkyline(lit: Set<LevelRef>, modifier: Modifier) {
    Canvas(modifier) {
        val gap = .6.dp.toPx()
        val floor = size.height / Tower.T1.levelCount
        val widths = mapOf(Tower.T1 to size.width * .42f, Tower.T2 to size.width * .5f)
        for (tower in Tower.entries) {
            val x = if (tower == Tower.T1) 0f else size.width - widths.getValue(tower)
            for (ref in tower.levels) drawRect(
                color = if (ref in lit) Color(0xFFFFD9A3) else Color.White.copy(alpha = .2f),
                topLeft = Offset(x, size.height - ref.level * floor),
                size = Size(widths.getValue(tower), floor - gap),
            )
        }
    }
}

@Composable
private fun WaitingCard(waiting: List<Requisition>, onReview: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), MaterialTheme.shapes.extraLarge, shadowElevation = 6.dp) {
        Column(Modifier.padding(20.dp)) {
            if (waiting.isEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AyabIcon(R.drawable.ic_done, tint = MaterialTheme.ayab.done)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.waiting_card_empty), color = MaterialTheme.ayab.done, style = MaterialTheme.typography.titleMedium)
                }
                return@Column
            }
            Text(stringResource(R.string.waiting_card_title), color = MaterialTheme.ayab.waiting, style = MaterialTheme.typography.titleSmall)
            Text(
                pluralStringResource(R.plurals.requisitions, waiting.size, waiting.size),
                style = MaterialTheme.typography.displaySmall,
            )
            Spacer(Modifier.height(14.dp))
            PrimaryButton(stringResource(R.string.review_and_send), onReview, Modifier.fillMaxWidth(), icon = R.drawable.ic_send)
        }
    }
}

@Composable
private fun QuickAction(@DrawableRes icon: Int, label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(onClick, modifier, shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(vertical = 16.dp, horizontal = 6.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Box(Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape), Alignment.Center) { AyabIcon(icon) }
            Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }
}

/** Lists every waiting requisition in full; confirming sends exactly the ones listed. */
@Composable
private fun SendToConfirmSheet(waiting: List<Requisition>, sending: Boolean, onConfirm: (Set<String>) -> Unit, onDismiss: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(
        onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.confirm_sheet_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.confirm_sheet_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.weight(1f, fill = false).padding(top = 12.dp).testTag("waiting_list")) {
                itemsIndexed(waiting, key = { _, it -> it.number }) { index, requisition ->
                    if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.padding(vertical = 14.dp)) {
                        Box(Modifier.size(28.dp).background(MaterialTheme.ayab.waitingContainer, CircleShape), Alignment.Center) {
                            CodeText("${index + 1}", color = MaterialTheme.ayab.waiting)
                        }
                        Column(Modifier.padding(start = 12.dp)) {
                            RequisitionSummary(requisition, showStatus = false)
                            if (requisition.remarks.isNotEmpty()) Text(requisition.remarks, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            PrimaryButton(
                if (sending) stringResource(R.string.sending) else pluralStringResource(R.plurals.confirm_send, waiting.size, waiting.size),
                {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    onConfirm(waiting.map { it.number }.toSet())
                },
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp).testTag("confirm_send"),
                enabled = waiting.isNotEmpty(), busy = sending, icon = R.drawable.ic_send,
            )
        }
    }
}

@Composable
private fun PhotoSheet(photo: Bitmap, onRetake: () -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismiss, containerColor = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 16.dp), Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.photo_title), style = MaterialTheme.typography.headlineSmall)
            Image(
                photo.asImageBitmap(), stringResource(R.string.photo_title),
                Modifier.fillMaxWidth().heightIn(max = 320.dp).clip(MaterialTheme.shapes.large), contentScale = ContentScale.Crop,
            )
            Text(stringResource(R.string.photo_body), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(stringResource(R.string.photo_retake), onRetake, Modifier.weight(1f))
                SecondaryButton(stringResource(R.string.close), onDismiss)
            }
        }
    }
}
