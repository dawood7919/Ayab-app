package com.ayab.app.ui.order

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ayab.app.R
import com.ayab.app.domain.LevelRef
import com.ayab.app.domain.Tower
import com.ayab.app.ui.components.AyabIcon
import com.ayab.app.ui.components.CodeText
import com.ayab.app.ui.components.label
import com.ayab.app.ui.theme.ayab
import kotlinx.coroutines.launch

private val FLOOR_HEIGHT = 48.dp

/** How much of the full width a floor takes: both towers step back as they rise. */
private fun Tower.widthAt(level: Int): Float = when (this) {
    Tower.T1 -> when { level > 38 -> .62f; level > 26 -> .74f; else -> .86f }
    Tower.T2 -> if (level > 20) .8f else .94f
}

/**
 * The tower as a scrollable elevation: ground at the bottom, one tappable 48dp floor per level.
 * The strip beside it shows the whole building and jumps to where it is touched.
 */
@Composable
fun TowerPicker(
    tower: Tower,
    selected: Set<Int>,
    listState: LazyListState,
    onToggle: (LevelRef) -> Unit,
    onRange: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var anchor by remember(tower) { mutableStateOf<Int?>(null) }
    // A building is not text: it does not mirror, and its level names read left to right.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(modifier, Arrangement.spacedBy(8.dp)) {
            LazyColumn(
                Modifier.weight(1f).fillMaxHeight().testTag("tower"), listState,
                contentPadding = PaddingValues(vertical = 12.dp), reverseLayout = true,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                item(key = "ground") { Ground() }
                items(tower.levels, key = { it.level }) { ref ->
                    Floor(
                        ref, ref.level in selected, tower.widthAt(ref.level),
                        onClick = {
                            haptics.performHapticFeedback(if (ref.level in selected) HapticFeedbackType.ToggleOff else HapticFeedbackType.ToggleOn)
                            anchor = ref.level
                            onToggle(ref)
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRange(anchor ?: ref.level, ref.level)
                            anchor = ref.level
                        },
                    )
                }
                item(key = "roof") { Roof(tower.widthAt(tower.levelCount)) }
            }
            MiniTower(tower, selected, listState, Modifier.width(48.dp).fillMaxHeight().padding(vertical = 12.dp))
        }
    }
}

@Composable
private fun Floor(ref: LevelRef, selected: Boolean, width: Float, onClick: () -> Unit, onLongClick: () -> Unit) {
    val colors = MaterialTheme.ayab
    val fill by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else colors.floor, tween(140), label = "floor")
    val detail = if (selected) Color.White.copy(alpha = .28f) else colors.floorDetail
    val ink = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    val description = "${ref.tower.label()} ${ref.name}"
    Row(
        Modifier.fillMaxWidth(width).height(FLOOR_HEIGHT)
            .combinedClickable(
                onLongClickLabel = stringResource(R.string.range_action), onLongClick = onLongClick, onClick = onClick,
                role = Role.Checkbox, hapticFeedbackEnabled = false,
            )
            .floorSemantics(description, selected)
            .drawBehind { drawFloor(fill, detail) }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CodeText(ref.name, Modifier.weight(1f), MaterialTheme.typography.titleSmall, ink)
        if (selected) AyabIcon(R.drawable.ic_check, Modifier.size(20.dp), ink)
    }
}

private fun Modifier.floorSemantics(description: String, selected: Boolean) = semantics(mergeDescendants = true) {
    contentDescription = description
    role = Role.Checkbox
    toggleableState = ToggleableState(selected)
}

/** Slab edge, the concrete core in the middle, and window bays either side of it. */
private fun DrawScope.drawFloor(fill: Color, detail: Color) {
    val gap = 2.dp.toPx()
    drawRoundRect(fill, size = Size(size.width, size.height - gap), cornerRadius = CornerRadius(3.dp.toPx()))
    val top = 15.dp.toPx()
    val bottom = size.height - gap - 13.dp.toPx()
    val core = size.width * .16f
    drawRect(detail, Offset(center.x - core / 2, 0f), Size(core, size.height - gap))
    val bay = size.width * .07f
    val clear = 54.dp.toPx()
    for (side in listOf(-1, 1)) for (n in 0..1) {
        val middle = center.x + side * (core / 2 + bay * (1f + n * 1.35f))
        // Narrow upper floors have no room for a second bay beside the level name or the tick.
        if (middle - bay / 2 < clear || middle + bay / 2 > size.width - clear) continue
        drawRect(detail, Offset(middle - bay / 2, top), Size(bay, bottom - top), style = Stroke(1.5.dp.toPx()))
    }
}

@Composable
private fun Ground() {
    val color = MaterialTheme.ayab.floorDetail
    Canvas(Modifier.fillMaxWidth().height(20.dp)) {
        drawRect(color, size = Size(size.width, 4.dp.toPx()))
        var x = 0f
        while (x < size.width - 10.dp.toPx()) {
            drawLine(color, Offset(x + 10.dp.toPx(), 4.dp.toPx()), Offset(x, 16.dp.toPx()), 1.5.dp.toPx())
            x += 14.dp.toPx()
        }
    }
}

@Composable
private fun Roof(width: Float) {
    val color = MaterialTheme.ayab.floorDetail
    // Starter bars above the top slab, and the tower crane.
    Canvas(Modifier.fillMaxWidth(width).height(72.dp)) {
        val stroke = 2.dp.toPx()
        for (i in 0..8) {
            val x = size.width * (.04f + i * .04f)
            drawLine(color, Offset(x, size.height), Offset(x, size.height - 14.dp.toPx()), stroke)
        }
        val mast = size.width * .72f
        val jib = 16.dp.toPx()
        drawLine(color, Offset(mast, size.height), Offset(mast, 2.dp.toPx()), stroke * 2)
        drawLine(color, Offset(size.width * .1f, jib), Offset(size.width, jib), stroke * 1.5f)
        drawLine(color, Offset(mast, 2.dp.toPx()), Offset(size.width * .1f, jib), stroke)
        drawLine(color, Offset(mast, 2.dp.toPx()), Offset(size.width, jib), stroke)
        drawLine(color, Offset(size.width * .22f, jib), Offset(size.width * .22f, 40.dp.toPx()), stroke / 2)
    }
}

@Composable
private fun MiniTower(tower: Tower, selected: Set<Int>, listState: LazyListState, modifier: Modifier) {
    val scope = rememberCoroutineScope()
    val colors = MaterialTheme.ayab
    val chosen = colors.selection
    val frame = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier.clip(MaterialTheme.shapes.small)
            .clearAndSetSemantics { } // Repeats what the floors already say.
            .pointerInput(tower) {
                awaitEachGesture {
                    fun jump(y: Float) {
                        val level = ((1 - y / size.height) * tower.levelCount).toInt().coerceIn(0, tower.levelCount - 1) + 1
                        // Index 0 is the ground, so a level's index is its number. Centre it on screen.
                        val info = listState.layoutInfo
                        val centre = (info.viewportEndOffset - info.viewportStartOffset - FLOOR_HEIGHT.roundToPx()) / 2
                        scope.launch { listState.scrollToItem(level, -centre) }
                    }
                    val down = awaitFirstDown()
                    down.consume()
                    jump(down.position.y)
                    while (true) {
                        val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        change.consume()
                        jump(change.position.y)
                    }
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val floor = size.height / tower.levelCount
            for (level in 1..tower.levelCount) {
                val w = size.width * .6f * tower.widthAt(level)
                drawRect(
                    if (level in selected) chosen else colors.floor,
                    Offset(center.x - w / 2, size.height - level * floor), Size(w, floor - 1.dp.toPx()),
                )
            }
            val visible = listState.layoutInfo.visibleItemsInfo.map { it.index }.filter { it in 1..tower.levelCount }
            if (visible.isNotEmpty()) {
                val stroke = 2.dp.toPx()
                drawRoundRect(
                    frame, Offset(stroke, (size.height - visible.max() * floor).coerceAtLeast(stroke)),
                    Size(size.width - 2 * stroke, visible.size * floor - 2 * stroke), CornerRadius(6.dp.toPx()), Stroke(stroke),
                )
            }
        }
    }
}
