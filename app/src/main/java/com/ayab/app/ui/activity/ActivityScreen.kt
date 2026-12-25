package com.ayab.app.ui.activity

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ayab.app.R
import com.ayab.app.domain.ChatMessage
import com.ayab.app.domain.PendingQuestion
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.RequisitionStatus
import com.ayab.app.domain.pendingQuestion
import com.ayab.app.ui.RequisitionsViewModel
import com.ayab.app.ui.components.AyabCard
import com.ayab.app.ui.components.AyabIcon
import com.ayab.app.ui.components.CodeText
import com.ayab.app.ui.components.EmptyMessage
import com.ayab.app.ui.components.PrimaryButton
import com.ayab.app.ui.components.RequisitionSummary
import com.ayab.app.ui.components.ScreenHeader
import com.ayab.app.ui.components.SecondaryButton
import com.ayab.app.ui.components.SectionTitle
import com.ayab.app.ui.components.barShape
import com.ayab.app.ui.components.clockTime
import com.ayab.app.ui.components.label
import com.ayab.app.ui.theme.ayab

@Composable
fun ActivityScreen(viewModel: RequisitionsViewModel, tracked: String?, onTrack: (String) -> Unit) {
    val all by viewModel.requisitions.collectAsStateWithLifecycle()
    val answering by viewModel.answering.collectAsStateWithLifecycle()
    // With nothing chosen, open on the first requisition that needs an answer.
    val shown = all.find { it.number == tracked } ?: all.find { it.pendingQuestion != null } ?: all.firstOrNull()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(stringResource(R.string.tab_activity))
        if (shown == null) {
            EmptyMessage(stringResource(R.string.waiting_card_empty), null)
            return@Column
        }
        Switcher(all, shown.number, onTrack)

        val list = rememberLazyListState()
        var seen by remember { mutableStateOf(shown.number to shown.messages.size) }
        LaunchedEffect(shown.number, shown.messages.size) {
            val (number, count) = seen
            seen = shown.number to shown.messages.size
            if (number != shown.number) list.scrollToItem(0)
            else if (shown.messages.size > count) list.animateScrollToItem(list.layoutInfo.totalItemsCount - 1)
        }
        LazyColumn(
            Modifier.weight(1f).testTag("activity"), list,
            contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "summary") { AyabCard(Modifier.fillMaxWidth()) { RequisitionSummary(shown, showStatus = true) } }
            item(key = "steps") {
                AyabCard(Modifier.fillMaxWidth()) {
                    SectionTitle(stringResource(R.string.progress_title), Modifier.padding(bottom = 12.dp))
                    RequisitionStatus.entries.forEach { Step(it, shown) }
                }
            }
            item(key = "chat") { SectionTitle(stringResource(R.string.chat_title), Modifier.padding(start = 4.dp, top = 8.dp)) }
            items(shown.messages) { Bubble(it) }
            if (shown.status == RequisitionStatus.WAITING) item(key = "hint") {
                Text(stringResource(R.string.activity_waiting_hint), Modifier.padding(4.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        AnimatedVisibility(shown.pendingQuestion != null) {
            shown.pendingQuestion?.let { question -> QuestionBar(question, answering != null) { yes -> viewModel.answer(shown.number, yes) } }
        }
    }
}

@Composable
private fun Switcher(all: List<Requisition>, current: String, onTrack: (String) -> Unit) {
    val title = stringResource(R.string.choose_requisition)
    val row = rememberLazyListState()
    LaunchedEffect(current) { row.animateScrollToItem(all.indexOfFirst { it.number == current }.coerceAtLeast(0)) }
    LazyRow(
        Modifier.semantics { contentDescription = title }.testTag("switcher"), row,
        contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(all, key = { it.number }) {
            val chosen = it.number == current
            Surface(
                selected = chosen, onClick = { onTrack(it.number) }, shape = MaterialTheme.shapes.medium,
                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            ) {
                val ink = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                Column(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 6.dp), Arrangement.Center) {
                    CodeText(it.number, style = MaterialTheme.typography.titleSmall, color = ink)
                    Text(stringResource(it.status.label), color = ink, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun Step(step: RequisitionStatus, requisition: Requisition) {
    val done = step <= requisition.status
    val next = step.ordinal == requisition.status.ordinal + 1
    val extra = MaterialTheme.ayab
    val faint = MaterialTheme.colorScheme.outlineVariant
    val name = when (step) {
        RequisitionStatus.WAITING -> R.string.step_created
        RequisitionStatus.SENT -> R.string.step_sent
        RequisitionStatus.CONFIRMED -> R.string.step_confirmed
        RequisitionStatus.DELIVERED -> R.string.step_delivered
    }
    Row(Modifier.height(IntrinsicSize.Min).semantics(mergeDescendants = true) {}) {
        Column(Modifier.width(32.dp).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
            val ring = when { done -> extra.done; next -> extra.waiting; else -> faint }
            Box(
                Modifier.size(28.dp).background(if (done) extra.doneContainer else MaterialTheme.colorScheme.surface, CircleShape).border(2.dp, ring, CircleShape),
                Alignment.Center,
            ) {
                if (done) AyabIcon(R.drawable.ic_check, Modifier.size(16.dp), extra.done)
                else if (next) Box(Modifier.size(10.dp).background(extra.waiting, CircleShape))
            }
            if (step != RequisitionStatus.entries.last()) {
                Box(Modifier.width(2.dp).weight(1f).background(if (step < requisition.status) extra.done else faint))
            }
        }
        Column(Modifier.padding(start = 12.dp, bottom = if (step == RequisitionStatus.entries.last()) 0.dp else 16.dp)) {
            Text(
                stringResource(name), style = MaterialTheme.typography.titleSmall,
                color = if (done || next) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val state = stringResource(if (done) R.string.step_done else if (next) R.string.step_current else R.string.step_upcoming)
            val time = requisition.reachedAt[step]?.takeIf { done }?.let { " · ${clockTime(it)}" }.orEmpty()
            Text(
                state + time, style = MaterialTheme.typography.bodySmall,
                color = when { done -> extra.done; next -> extra.waiting; else -> MaterialTheme.colorScheme.onSurfaceVariant },
            )
        }
    }
}

@Composable
private fun Bubble(message: ChatMessage) {
    val mine = message.fromMe
    val shape = MaterialTheme.shapes.large.let { if (mine) it.copy(bottomStart = CornerSize(6.dp)) else it.copy(bottomEnd = CornerSize(6.dp)) }
    Box(Modifier.fillMaxWidth(), if (mine) Alignment.CenterStart else Alignment.CenterEnd) {
        Surface(
            Modifier.widthIn(max = 300.dp), shape,
            color = if (mine) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
            contentColor = if (mine) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Text(message.text, style = MaterialTheme.typography.bodyLarge)
                Text(clockTime(message.atMillis), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
private fun QuestionBar(question: PendingQuestion, busy: Boolean, onAnswer: (Boolean) -> Unit) {
    val haptics = LocalHapticFeedback.current
    Surface(Modifier.fillMaxWidth(), barShape, shadowElevation = 8.dp) {
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(if (question == PendingQuestion.QUANTITIES_CORRECT) R.string.question_quantities else R.string.question_arrived),
                Modifier.padding(horizontal = 4.dp).semantics { liveRegion = LiveRegionMode.Polite }, style = MaterialTheme.typography.titleMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(stringResource(R.string.yes), { haptics.performHapticFeedback(HapticFeedbackType.Confirm); onAnswer(true) }, Modifier.weight(1f), busy = busy)
                SecondaryButton(stringResource(R.string.no), { haptics.performHapticFeedback(HapticFeedbackType.Reject); onAnswer(false) }, Modifier.weight(1f), enabled = !busy)
            }
        }
    }
}
