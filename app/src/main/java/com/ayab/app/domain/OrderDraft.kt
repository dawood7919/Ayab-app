package com.ayab.app.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate

enum class DraftProblem { NO_ITEM, NO_LEVELS, NO_DATE, DATE_IN_PAST }

/**
 * An order that has not been sent. Immutable: every edit returns a new draft, and every edit
 * keeps the invariant that a selected level has a quantity in [MIN_QUANTITY]..[MAX_QUANTITY].
 */
@Serializable
data class OrderDraft(
    val itemCode: String? = null,
    val entries: List<Entry> = emptyList(),
    /** ISO date, e.g. 2030-01-31. */
    val date: String? = null,
    val remarks: String = "",
) {
    @Serializable
    data class Entry(val at: LevelRef, val quantity: Int)

    val quantities: Map<LevelRef, Int> get() = entries.associate { it.at to it.quantity }
    val total: Int get() = entries.sumOf { it.quantity }
    val neededOn: LocalDate? get() = date?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    val isEmpty: Boolean get() = this == OrderDraft()

    /** The quantity shared by every level, or null when they differ or nothing is selected. */
    val commonQuantity: Int? get() = entries.map { it.quantity }.distinct().singleOrNull()

    fun isSelected(ref: LevelRef): Boolean = entries.any { it.at == ref }

    fun toggle(ref: LevelRef): OrderDraft = when {
        !ref.isValid -> this
        isSelected(ref) -> copy(entries = entries.filterNot { it.at == ref })
        else -> withLevels(listOf(ref))
    }

    /** Selects every level between the two, inclusive. Levels already selected keep their quantity. */
    fun selectRange(tower: Tower, from: Int, to: Int): OrderDraft =
        withLevels((minOf(from, to)..maxOf(from, to)).map { LevelRef(tower, it) }.filter { it.isValid })

    fun clearTower(tower: Tower): OrderDraft = copy(entries = entries.filterNot { it.at.tower == tower })

    /** Changes a selected level. A level that is not selected is left alone. */
    fun setQuantity(ref: LevelRef, quantity: Int): OrderDraft =
        copy(entries = entries.map { if (it.at == ref) it.copy(quantity = quantity.clamped()) else it })

    fun changeQuantity(ref: LevelRef, by: Int): OrderDraft =
        quantities[ref]?.let { setQuantity(ref, it + by) } ?: this

    fun setAllQuantities(quantity: Int): OrderDraft =
        copy(entries = entries.map { it.copy(quantity = quantity.clamped()) })

    fun withRemarks(text: String): OrderDraft = copy(remarks = text.take(MAX_REMARKS))

    fun problems(today: LocalDate): List<DraftProblem> = buildList {
        if (itemCode == null) add(DraftProblem.NO_ITEM)
        if (entries.isEmpty()) add(DraftProblem.NO_LEVELS)
        val day = neededOn
        if (day == null) add(DraftProblem.NO_DATE) else if (day < today) add(DraftProblem.DATE_IN_PAST)
    }

    /** Repairs a draft read from storage, which may come from another app version. */
    fun sanitized(knownCodes: Set<String>): OrderDraft = copy(
        itemCode = itemCode?.takeIf { it in knownCodes },
        entries = entries.filter { it.at.isValid }
            .distinctBy { it.at }
            .map { it.copy(quantity = it.quantity.clamped()) }
            .sortedBy { it.at },
        date = neededOn?.toString(),
        remarks = remarks.take(MAX_REMARKS),
    )

    private fun withLevels(refs: List<LevelRef>): OrderDraft {
        val fresh = refs.filterNot { isSelected(it) }.map { Entry(it, MIN_QUANTITY) }
        return copy(entries = (entries + fresh).sortedBy { it.at })
    }

    companion object {
        const val MIN_QUANTITY = 1
        const val MAX_QUANTITY = 999
        const val MAX_REMARKS = 300
        private fun Int.clamped() = coerceIn(MIN_QUANTITY, MAX_QUANTITY)
    }
}

/** "L03–L07, L10": consecutive levels are joined. */
fun compactLevels(levels: Collection<Int>): String {
    val runs = mutableListOf<IntRange>()
    for (level in levels.distinct().sorted()) {
        val last = runs.lastOrNull()
        if (last != null && level == last.last + 1) runs[runs.lastIndex] = last.first..level else runs += level..level
    }
    return runs.joinToString(", ") {
        when (it.last - it.first) {
            0 -> levelName(it.first)
            1 -> "${levelName(it.first)}, ${levelName(it.last)}"
            else -> "${levelName(it.first)}–${levelName(it.last)}"
        }
    }
}

/** Reads a typed quantity. Accepts Arabic-Indic digits; null when there is no usable number. */
fun parseQuantity(text: String): Int? =
    text.mapNotNull { it.digitToIntOrNull() }.takeIf { it.isNotEmpty() }
        ?.fold(0L) { sum, digit -> (sum * 10 + digit).coerceAtMost(OrderDraft.MAX_QUANTITY.toLong()) }
        ?.toInt()?.takeIf { it >= OrderDraft.MIN_QUANTITY }
