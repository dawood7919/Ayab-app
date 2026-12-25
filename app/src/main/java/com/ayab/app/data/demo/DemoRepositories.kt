package com.ayab.app.data.demo

import com.ayab.app.data.CatalogRepository
import com.ayab.app.data.FilesRepository
import com.ayab.app.data.RequisitionRepository
import com.ayab.app.domain.ChatMessage
import com.ayab.app.domain.OrderDraft
import com.ayab.app.domain.PendingQuestion
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.RequisitionStatus
import com.ayab.app.domain.pendingQuestion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Clock
import java.time.LocalDate

class DemoCatalogRepository : CatalogRepository {
    override suspend fun items() = DemoData.items
}

class DemoFilesRepository(private val clock: Clock) : FilesRepository {
    override suspend fun folders() = DemoData.folders(LocalDate.now(clock))
}

/** Keeps requisitions in memory and only pretends to talk to a server. Resets when the app restarts. */
class DemoRequisitionRepository(
    private val clock: Clock,
    private val latencyMillis: Long = 700,
) : RequisitionRepository {
    private val state = MutableStateFlow(DemoData.requisitions(clock))
    private val writes = Mutex()
    private var nextNumber = DemoData.FIRST_NEW_NUMBER

    override val requisitions: StateFlow<List<Requisition>> = state.asStateFlow()

    override suspend fun submit(draft: OrderDraft): Requisition {
        require(draft.problems(LocalDate.now(clock)).isEmpty()) { "Draft is not complete" }
        val item = DemoData.items.first { it.code == draft.itemCode }
        delay(latencyMillis)
        return writes.withLock {
            val now = clock.millis()
            val created = Requisition(
                number = "DEMO-${nextNumber++}",
                item = item,
                quantities = draft.quantities,
                neededOn = requireNotNull(draft.neededOn),
                remarks = draft.remarks.trim(),
                status = RequisitionStatus.WAITING,
                reachedAt = mapOf(RequisitionStatus.WAITING to now),
                messages = listOf(ChatMessage(false, DemoData.CREATED_TEXT, now)),
            )
            state.update { listOf(created) + it }
            created
        }
    }

    override suspend fun sendToConfirm(reviewed: Set<String>): Boolean {
        delay(latencyMillis)
        return writes.withLock {
            val waiting = state.value.filter { it.status == RequisitionStatus.WAITING }.map { it.number }.toSet()
            if (waiting.isEmpty() || waiting != reviewed) return@withLock false
            state.update { all ->
                all.map { if (it.number in waiting) it.moveTo(RequisitionStatus.SENT, "أُرسل الطلب للتأكيد.") else it }
            }
            true
        }
    }

    override suspend fun answer(number: String, yes: Boolean) = writes.withLock {
        state.update { all -> all.map { if (it.number == number) it.answered(yes) else it } }
    }

    private fun Requisition.answered(yes: Boolean): Requisition {
        val question = pendingQuestion ?: return this
        val asked = say(false, DemoData.questionText(question)).say(true, if (yes) "نعم" else "لا")
        return when (question) {
            PendingQuestion.QUANTITIES_CORRECT ->
                if (yes) asked.moveTo(RequisitionStatus.CONFIRMED, "تم تأكيد الطلب، وجارٍ تجهيز المواد.")
                else asked.copy(reachedAt = reachedAt - RequisitionStatus.SENT)
                    .moveTo(RequisitionStatus.WAITING, "أُعيد الطلب إلى قائمة الانتظار ولم يُؤكَّد.")
            PendingQuestion.MATERIAL_ARRIVED ->
                if (yes) asked.moveTo(RequisitionStatus.DELIVERED, "شكرًا، سُجّل استلام المواد في الموقع.")
                else asked.say(false, "حسنًا، سيبقى الطلب مفتوحًا حتى تصل المواد.")
        }
    }

    private fun Requisition.say(fromMe: Boolean, text: String) =
        copy(messages = messages + ChatMessage(fromMe, text, clock.millis()))

    private fun Requisition.moveTo(next: RequisitionStatus, text: String) =
        copy(status = next, reachedAt = reachedAt + (next to clock.millis())).say(false, text)
}
