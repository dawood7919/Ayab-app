package com.ayab.app.ui.order

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ayab.app.R
import com.ayab.app.domain.CatalogItem
import com.ayab.app.domain.DraftProblem
import com.ayab.app.domain.OrderDraft
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.Tower
import com.ayab.app.domain.matchesSearch
import com.ayab.app.domain.parseQuantity
import com.ayab.app.ui.OrderStep
import com.ayab.app.ui.OrderUiState
import com.ayab.app.ui.OrderViewModel
import com.ayab.app.ui.components.AyabCard
import com.ayab.app.ui.components.AyabIcon
import com.ayab.app.ui.components.CodeText
import com.ayab.app.ui.components.EmptyMessage
import com.ayab.app.ui.components.PrimaryButton
import com.ayab.app.ui.components.ScreenHeader
import com.ayab.app.ui.components.SearchField
import com.ayab.app.ui.components.SecondaryButton
import com.ayab.app.ui.components.SectionTitle
import com.ayab.app.ui.components.amount
import com.ayab.app.ui.components.arabic
import com.ayab.app.ui.components.barShape
import com.ayab.app.ui.components.label
import com.ayab.app.ui.components.ltr
import com.ayab.app.ui.components.placesText
import com.ayab.app.ui.theme.ayab
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@Composable
fun OrderScreen(viewModel: OrderViewModel, onHome: () -> Unit, onTrack: (String) -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val favourites by viewModel.favourites.collectAsStateWithLifecycle()
    var discarding by rememberSaveable { mutableStateOf(false) }

    val sent = state.sent
    if (sent != null) {
        SentScreen(sent, viewModel::startAnother, { viewModel.startAnother(); onHome() }) { viewModel.startAnother(); onTrack(sent.number) }
        return
    }

    val back = OrderStep.entries.getOrNull(state.step.ordinal - 1)?.let { previous -> { viewModel.goTo(previous) } }
    BackHandler(back != null) { back?.invoke() }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(stringResource(R.string.tab_order), back) {
            if (!state.draft.isEmpty) IconButton({ discarding = true }, Modifier.size(48.dp)) {
                AyabIcon(R.drawable.ic_trash, tint = MaterialTheme.colorScheme.onSurfaceVariant, description = stringResource(R.string.discard_draft))
            }
        }
        when {
            state.loadFailed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                EmptyMessage(stringResource(R.string.load_failed), null)
                SecondaryButton(stringResource(R.string.retry), viewModel::load)
            }
            !state.loaded -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            else -> {
                StepBar(state.step)
                AnimatedContent(
                    state.step, Modifier.weight(1f),
                    transitionSpec = {
                        // Forward comes in from the left, because the app reads right to left.
                        val side = if (targetState > initialState) -1 else 1
                        (slideInHorizontally(tween(200)) { side * it / 8 } + fadeIn(tween(200))) togetherWith fadeOut(tween(90))
                    },
                    label = "step",
                ) { step ->
                    when (step) {
                        OrderStep.ITEM -> ItemStep(state, favourites, viewModel)
                        OrderStep.LEVELS -> LevelsStep(state, viewModel)
                        OrderStep.DETAILS -> DetailsStep(state, viewModel)
                    }
                }
            }
        }
    }

    if (state.reviewing) ReviewSheet(state, viewModel)
    if (discarding) AlertDialog(
        onDismissRequest = { discarding = false },
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(R.string.discard_question), style = MaterialTheme.typography.titleLarge) },
        text = { Text(stringResource(R.string.discard_body), style = MaterialTheme.typography.bodyMedium) },
        confirmButton = { PrimaryButton(stringResource(R.string.discard_draft), { discarding = false; viewModel.discard() }) },
        dismissButton = { SecondaryButton(stringResource(R.string.cancel), { discarding = false }) },
    )
}

@Composable
private fun StepBar(step: OrderStep) {
    val names = listOf(R.string.step_item, R.string.step_levels, R.string.step_details)
    val spoken = stringResource(R.string.step_of, step.ordinal + 1)
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 12.dp).semantics(mergeDescendants = true) { contentDescription = spoken },
        Arrangement.spacedBy(8.dp),
    ) {
        OrderStep.entries.forEach {
            Column(Modifier.weight(1f)) {
                val reached = it <= step
                Box(
                    Modifier.fillMaxWidth().height(4.dp)
                        .background(if (reached) MaterialTheme.ayab.selection else MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
                Text(
                    stringResource(names[it.ordinal]), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall,
                    color = if (it == step) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** The one main action, always in thumb reach above the navigation bar. */
@Composable
private fun ActionBar(summary: String, action: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), barShape, shadowElevation = 8.dp) {
        Row(Modifier.padding(start = 20.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(summary, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.labelMedium, maxLines = 2)
            PrimaryButton(action, onClick, enabled = enabled)
        }
    }
}

// ---- Step 1: item ----

@Composable
private fun ItemStep(state: OrderUiState, favourites: Set<String>, viewModel: OrderViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    val found = state.items.filter { matchesSearch(query, it.name, it.code, it.category) }
    val (starred, others) = found.partition { it.code in favourites }
    val pick = { item: CatalogItem -> viewModel.edit { copy(itemCode = item.code) } }

    Column(Modifier.fillMaxSize().imePadding()) {
        SearchField(query, { query = it }, stringResource(R.string.search_items), Modifier.padding(horizontal = 16.dp))
        LazyColumn(Modifier.weight(1f).testTag("items"), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (found.isEmpty()) item { EmptyMessage(stringResource(R.string.no_results, query.trim()), stringResource(R.string.no_results_hint)) }
            if (starred.isNotEmpty()) item(key = "starred") { SectionTitle(stringResource(R.string.favourites), Modifier.animateItem()) }
            items(starred, key = { it.code }) { ItemRow(it, it.code == state.draft.itemCode, true, { pick(it) }, { viewModel.toggleFavourite(it.code) }, Modifier.animateItem()) }
            if (starred.isNotEmpty() && others.isNotEmpty()) item(key = "others") { SectionTitle(stringResource(R.string.all_items), Modifier.animateItem().padding(top = 8.dp)) }
            items(others, key = { it.code }) { ItemRow(it, it.code == state.draft.itemCode, false, { pick(it) }, { viewModel.toggleFavourite(it.code) }, Modifier.animateItem()) }
        }
        ActionBar(
            state.item?.name ?: stringResource(R.string.pick_item_first), stringResource(R.string.next_levels), state.item != null,
        ) { viewModel.goTo(OrderStep.LEVELS) }
    }
}

@Composable
private fun ItemRow(item: CatalogItem, chosen: Boolean, favourite: Boolean, onPick: () -> Unit, onStar: () -> Unit, modifier: Modifier) {
    val haptics = LocalHapticFeedback.current
    Surface(
        selected = chosen,
        onClick = { haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onPick() },
        modifier = modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        border = if (chosen) BorderStroke(2.dp, MaterialTheme.ayab.selection) else null,
    ) {
        Row(Modifier.heightIn(min = 76.dp).padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                CodeText(item.code)
            }
            if (chosen) AyabIcon(R.drawable.ic_check, tint = MaterialTheme.ayab.selection)
            IconButton({ haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onStar() }, Modifier.size(48.dp)) {
                AyabIcon(
                    if (favourite) R.drawable.ic_star_filled else R.drawable.ic_star,
                    tint = if (favourite) MaterialTheme.ayab.selection else MaterialTheme.colorScheme.onSurfaceVariant,
                    description = stringResource(if (favourite) R.string.remove_favourite else R.string.add_favourite, item.name),
                )
            }
        }
    }
}

// ---- Step 2: levels ----

@Composable
private fun LevelsStep(state: OrderUiState, viewModel: OrderViewModel) {
    val draft = state.draft
    var tower by rememberSaveable { mutableStateOf(draft.entries.firstOrNull()?.at?.tower ?: Tower.T1) }
    val selected = draft.quantities.keys.filter { it.tower == tower }.map { it.level }.toSet()

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 16.dp), Arrangement.spacedBy(10.dp)) {
            Tower.entries.forEach { option ->
                TowerTab(option, option == tower, draft.quantities.keys.count { it.tower == option }, Modifier.weight(1f)) { tower = option }
            }
        }
        Row(Modifier.padding(start = 20.dp, end = 12.dp).heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tower_hint), Modifier.weight(1f).padding(vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (selected.isNotEmpty()) IconButton({ viewModel.edit { clearTower(tower) } }, Modifier.size(48.dp)) {
                AyabIcon(R.drawable.ic_close, description = stringResource(R.string.clear_tower))
            }
        }
        key(tower) {
            // Open where the user left off, or at the ground.
            val list = rememberLazyListState(((selected.minOrNull() ?: 1) - 2).coerceAtLeast(0))
            TowerPicker(
                tower, selected, list,
                onToggle = { viewModel.edit { toggle(it) } },
                onRange = { from, to -> viewModel.edit { selectRange(tower, from, to) } },
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
            )
        }
        ActionBar(
            placesText(draft.quantities.keys).ifEmpty { stringResource(R.string.pick_level_first) },
            stringResource(R.string.next_quantities), draft.entries.isNotEmpty(),
        ) { viewModel.goTo(OrderStep.DETAILS) }
    }
}

@Composable
private fun TowerTab(tower: Tower, chosen: Boolean, count: Int, modifier: Modifier, onClick: () -> Unit) {
    val levels = if (count > 0) count else tower.levelCount
    Surface(
        chosen, onClick, modifier, shape = MaterialTheme.shapes.medium,
        color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        contentColor = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    ) {
        Row(Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Text(tower.label(), style = MaterialTheme.typography.titleSmall)
            if (count > 0) Row(verticalAlignment = Alignment.CenterVertically) {
                AyabIcon(R.drawable.ic_check, Modifier.size(16.dp), if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.ayab.selection)
                Text(" $count", style = MaterialTheme.typography.labelMedium)
            } else Text(pluralStringResource(R.plurals.levels, levels, levels), style = MaterialTheme.typography.labelMedium)
        }
    }
}

// ---- Step 3: quantities, date, remarks ----

@Composable
private fun DetailsStep(state: OrderUiState, viewModel: OrderViewModel) {
    val draft = state.draft
    val problems = viewModel.problems()
    var askedToReview by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), Arrangement.spacedBy(12.dp)) {
            state.item?.let { item ->
                Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(item.name, Modifier.weight(1f, false), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.width(10.dp))
                    CodeText(item.code)
                }
            }
            if (draft.entries.size > 1) AyabCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                val name = stringResource(R.string.quantity_all)
                QuantityRow(
                    { Text(name, it.padding(start = 6.dp), style = MaterialTheme.typography.titleSmall) }, name, draft.commonQuantity,
                    { viewModel.edit { setAllQuantities(it) } },
                )
            }
            Tower.entries.forEach { tower ->
                val entries = draft.entries.filter { it.at.tower == tower }.sortedByDescending { it.at }
                if (entries.isNotEmpty()) AyabCard(Modifier.fillMaxWidth(), padding = 12.dp) {
                    Text(tower.label(), Modifier.padding(horizontal = 6.dp, vertical = 4.dp), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    entries.forEachIndexed { index, entry ->
                        key(entry.at) {
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            QuantityRow(
                                {
                                    Row(it, verticalAlignment = Alignment.CenterVertically) {
                                        IconButton({ viewModel.edit { toggle(entry.at) } }, Modifier.size(48.dp)) {
                                            AyabIcon(R.drawable.ic_close, Modifier.size(18.dp), MaterialTheme.colorScheme.onSurfaceVariant, stringResource(R.string.remove_level, ltr(entry.at.name)))
                                        }
                                        CodeText(entry.at.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    }
                                },
                                "${tower.label()} ${ltr(entry.at.name)}", entry.quantity,
                                { quantity -> viewModel.edit { setQuantity(entry.at, quantity) } },
                            )
                        }
                    }
                }
            }
            DateCard(draft.neededOn, viewModel.today) { day -> viewModel.edit { copy(date = day.toString()) } }
            AyabCard(Modifier.fillMaxWidth()) {
                SectionTitle(stringResource(R.string.remarks_title))
                OutlinedTextField(
                    draft.remarks, { text -> viewModel.edit { withRemarks(text) } },
                    Modifier.fillMaxWidth().padding(top = 8.dp).testTag("remarks"),
                    placeholder = { Text(stringResource(R.string.remarks_hint)) },
                    supportingText = { CodeText("${draft.remarks.length}/${OrderDraft.MAX_REMARKS}", Modifier.fillMaxWidth()) },
                    minLines = 2, shape = MaterialTheme.shapes.medium, textStyle = MaterialTheme.typography.bodyLarge,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.ayab.selection, cursorColor = MaterialTheme.ayab.selection,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                )
            }
            Spacer(Modifier.height(4.dp))
        }
        val shown = problems.firstOrNull()?.takeIf { askedToReview || it != DraftProblem.NO_DATE }
        ActionBar(
            shown?.let { stringResource(it.text) } ?: "${stringResource(R.string.total)}: ${state.item?.amount(draft.total) ?: draft.total}",
            stringResource(R.string.review_order), true,
        ) {
            askedToReview = true
            when (problems.firstOrNull()) {
                DraftProblem.NO_ITEM -> viewModel.goTo(OrderStep.ITEM)
                DraftProblem.NO_LEVELS -> viewModel.goTo(OrderStep.LEVELS)
                DraftProblem.NO_DATE, DraftProblem.DATE_IN_PAST, null -> viewModel.review(true)
            }
        }
    }
}

private val DraftProblem.text: Int
    get() = when (this) {
        DraftProblem.NO_ITEM -> R.string.problem_item
        DraftProblem.NO_LEVELS -> R.string.problem_levels
        DraftProblem.NO_DATE -> R.string.problem_date
        DraftProblem.DATE_IN_PAST -> R.string.problem_date_past
    }

/** [quantity] is null when the levels it stands for differ. */
@Composable
private fun QuantityRow(label: @Composable (Modifier) -> Unit, name: String, quantity: Int?, onChange: (Int) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val step = { value: Int -> haptics.performHapticFeedback(HapticFeedbackType.SegmentTick); onChange(value) }
    Row(Modifier.heightIn(min = 60.dp), verticalAlignment = Alignment.CenterVertically) {
        label(Modifier.weight(1f))
        StepperButton(R.drawable.ic_minus, stringResource(R.string.quantity_decrease, name), (quantity ?: 0) > OrderDraft.MIN_QUANTITY) { step((quantity ?: 1) - 1) }
        QuantityField(quantity, stringResource(R.string.quantity_of, name), onChange)
        StepperButton(R.drawable.ic_plus, stringResource(R.string.quantity_increase, name), (quantity ?: 0) < OrderDraft.MAX_QUANTITY) { step((quantity ?: 0) + 1) }
    }
}

@Composable
private fun StepperButton(icon: Int, description: String, enabled: Boolean, onClick: () -> Unit) {
    Surface(onClick, Modifier.size(48.dp), enabled, MaterialTheme.shapes.small, MaterialTheme.colorScheme.surfaceVariant) {
        Box(contentAlignment = Alignment.Center) {
            AyabIcon(icon, Modifier.size(22.dp), MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else .35f), description)
        }
    }
}

/** Large amounts are quicker to type than to tap. An unusable entry falls back to the current quantity. */
@Composable
private fun QuantityField(quantity: Int?, description: String, onChange: (Int) -> Unit) {
    var typing by remember { mutableStateOf<String?>(null) }
    BasicTextField(
        value = typing ?: quantity?.toString() ?: "–",
        onValueChange = { text ->
            val digits = text.mapNotNull { it.digitToIntOrNull() }.joinToString("").take(3)
            typing = digits
            parseQuantity(digits)?.let(onChange)
        },
        modifier = Modifier.width(60.dp).semantics { contentDescription = description }
            .onFocusChanged { typing = if (it.isFocused) typing ?: quantity?.toString().orEmpty() else null },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.titleLarge.copy(
            color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center, textDirection = TextDirection.Ltr,
        ),
        cursorBrush = SolidColor(MaterialTheme.ayab.selection),
        decorationBox = { field -> Box(Modifier.height(48.dp), Alignment.Center) { field() } },
    )
}

@Composable
private fun DateCard(day: LocalDate?, today: LocalDate, onPick: (LocalDate) -> Unit) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val tomorrow = today.plusDays(1)
    AyabCard(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.date_title))
        if (day != null) Text(
            day.arabic(), style = MaterialTheme.typography.bodyMedium,
            color = if (day < today) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
            Choice(stringResource(R.string.date_today), day == today, Modifier.weight(1f)) { onPick(today) }
            Choice(stringResource(R.string.date_tomorrow), day == tomorrow, Modifier.weight(1f)) { onPick(tomorrow) }
            Choice(stringResource(R.string.date_pick), day != null && day > tomorrow, Modifier.weight(1.4f)) { picking = true }
        }
    }
    if (picking) DatePickDialog(day, today, onDismiss = { picking = false }) { picking = false; onPick(it) }
}

@Composable
private fun Choice(text: String, chosen: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        chosen, onClick, modifier, shape = MaterialTheme.shapes.small,
        color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (chosen) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
    ) {
        Box(Modifier.heightIn(min = 48.dp).padding(horizontal = 6.dp), Alignment.Center) {
            Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun DatePickDialog(day: LocalDate?, today: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    fun LocalDate.utcMillis() = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    val picker = rememberDatePickerState(
        initialSelectedDateMillis = (day?.takeIf { it >= today } ?: today).utcMillis(),
        yearRange = today.year..today.year + 2,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis >= today.utcMillis()
        },
    )
    val colors = DatePickerDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surface,
        todayContentColor = MaterialTheme.ayab.selection, todayDateBorderColor = MaterialTheme.ayab.selection,
    )
    DatePickerDialog(
        onDismiss, colors = colors,
        confirmButton = {
            PrimaryButton(stringResource(R.string.date_choose), {
                picker.selectedDateMillis?.let { onPick(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }, Modifier.padding(end = 12.dp, bottom = 12.dp), enabled = picker.selectedDateMillis != null)
        },
        dismissButton = { SecondaryButton(stringResource(R.string.cancel), onDismiss, Modifier.padding(end = 8.dp, bottom = 12.dp)) },
    ) { DatePicker(picker, colors = colors, showModeToggle = false) }
}

// ---- Review and result ----

@Composable
private fun ReviewSheet(state: OrderUiState, viewModel: OrderViewModel) {
    val item = state.item ?: return
    val draft = state.draft
    val haptics = LocalHapticFeedback.current
    ModalBottomSheet(
        { viewModel.review(false) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.extraLarge,
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.review_title), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineSmall)
            LazyColumn(Modifier.weight(1f, fill = false).padding(vertical = 12.dp).testTag("review")) {
                item {
                    Text(item.name, style = MaterialTheme.typography.titleMedium)
                    CodeText(item.code, Modifier.padding(bottom = 8.dp))
                }
                items(draft.entries.sortedWith(compareBy({ it.at.tower }, { -it.at.level }))) { entry ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.at.tower.label(), style = MaterialTheme.typography.bodyMedium)
                        Box(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            CodeText(entry.at.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Text(item.amount(entry.quantity), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    HorizontalDivider(Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    ReviewLine(stringResource(R.string.total), item.amount(draft.total))
                    ReviewLine(stringResource(R.string.date_title), draft.neededOn?.arabic().orEmpty())
                    ReviewLine(stringResource(R.string.remarks_title), draft.remarks.trim().ifEmpty { stringResource(R.string.remarks_none) })
                }
            }
            if (state.sendFailed) Text(stringResource(R.string.error_generic), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            Row(Modifier.padding(top = 8.dp, bottom = 16.dp), Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    stringResource(if (state.sending) R.string.sending else R.string.send_order),
                    { haptics.performHapticFeedback(HapticFeedbackType.Confirm); viewModel.send() },
                    Modifier.weight(1f).testTag("send_order"), busy = state.sending, icon = R.drawable.ic_send,
                )
                SecondaryButton(stringResource(R.string.edit_order), { viewModel.review(false) }, enabled = !state.sending)
            }
        }
    }
}

@Composable
private fun ReviewLine(name: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(name, Modifier.width(112.dp), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun SentScreen(sent: Requisition, onAnother: () -> Unit, onHome: () -> Unit, onTrack: () -> Unit) {
    BackHandler(onBack = onHome)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        ScreenHeader(stringResource(R.string.tab_order))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 28.dp), Arrangement.Center, Alignment.CenterHorizontally) {
            Box(Modifier.size(96.dp).background(MaterialTheme.ayab.doneContainer, CircleShape), Alignment.Center) {
                AyabIcon(R.drawable.ic_check, Modifier.size(44.dp), MaterialTheme.ayab.done)
            }
            Text(stringResource(R.string.sent_title), Modifier.padding(top = 20.dp), style = MaterialTheme.typography.headlineMedium)
            CodeText(sent.number, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
            Text(
                stringResource(R.string.sent_body), Modifier.padding(top = 8.dp), textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Column(Modifier.padding(16.dp), Arrangement.spacedBy(10.dp)) {
            PrimaryButton(stringResource(R.string.sent_home), onHome, Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(stringResource(R.string.sent_track), onTrack, Modifier.weight(1f))
                SecondaryButton(stringResource(R.string.sent_another), onAnother, Modifier.weight(1f))
            }
        }
    }
}
