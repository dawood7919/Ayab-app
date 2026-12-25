package com.ayab.app.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate

enum class Tower(val levelCount: Int) {
    T1(43),
    T2(27);

    val number: Int get() = ordinal + 1
    val levels: List<LevelRef> get() = (1..levelCount).map { LevelRef(this, it) }
}

/** One floor of one tower. [name] is always Latin ("L07") and is shown LTR. */
@Serializable
data class LevelRef(val tower: Tower, val level: Int) : Comparable<LevelRef> {
    val name: String get() = levelName(level)
    val isValid: Boolean get() = level in 1..tower.levelCount

    override fun compareTo(other: LevelRef): Int = compareValuesBy(this, other, { it.tower }, { it.level })
}

fun levelName(level: Int): String = "L" + level.toString().padStart(2, '0')

data class CatalogItem(
    val code: String,
    val name: String,
    val category: String,
    val unit: String,
)

/** Declared in the order a requisition moves through them. */
enum class RequisitionStatus {
    /** Created, waiting for the user to press "Send to Confirm". */
    WAITING,
    SENT,
    CONFIRMED,
    DELIVERED,
}

data class ChatMessage(val fromMe: Boolean, val text: String, val atMillis: Long)

data class Requisition(
    val number: String,
    val item: CatalogItem,
    val quantities: Map<LevelRef, Int>,
    val neededOn: LocalDate,
    val remarks: String,
    val status: RequisitionStatus,
    /** When each step was reached. Steps that have not happened are absent. */
    val reachedAt: Map<RequisitionStatus, Long>,
    val messages: List<ChatMessage>,
) {
    val total: Int get() = quantities.values.sum()
}

/** The yes/no question the app is asking about a requisition, if any. */
enum class PendingQuestion { QUANTITIES_CORRECT, MATERIAL_ARRIVED }

val Requisition.pendingQuestion: PendingQuestion?
    get() = when (status) {
        RequisitionStatus.SENT -> PendingQuestion.QUANTITIES_CORRECT
        RequisitionStatus.CONFIRMED -> PendingQuestion.MATERIAL_ARRIVED
        RequisitionStatus.WAITING, RequisitionStatus.DELIVERED -> null
    }

enum class FileKind { PDF, DRAWING, SHEET, IMAGE }

data class SiteFile(
    val code: String,
    val name: String,
    val kind: FileKind,
    val revision: String,
    val sizeKb: Int,
    val updatedOn: LocalDate,
)

data class FileFolder(val id: String, val name: String, val files: List<SiteFile>)
