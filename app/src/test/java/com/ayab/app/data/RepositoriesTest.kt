package com.ayab.app.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.ayab.app.data.demo.DemoData
import com.ayab.app.data.demo.DemoRequisitionRepository
import com.ayab.app.data.local.LocalDraftRepository
import com.ayab.app.data.local.LocalFavouritesRepository
import com.ayab.app.domain.LevelRef
import com.ayab.app.domain.OrderDraft
import com.ayab.app.domain.PendingQuestion
import com.ayab.app.domain.RequisitionStatus
import com.ayab.app.domain.Tower
import com.ayab.app.domain.pendingQuestion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class RepositoriesTest {
    @get:Rule val folder = TemporaryFolder()

    private val clock = Clock.fixed(Instant.parse("2030-01-15T08:00:00Z"), ZoneOffset.UTC)
    private val draft = OrderDraft(itemCode = "DM-RB-16", date = "2030-01-16", remarks = " صباحًا ")
        .selectRange(Tower.T2, 3, 4).setAllQuantities(5)

    private fun DemoRequisitionRepository.waiting() =
        requisitions.value.filter { it.status == RequisitionStatus.WAITING }.map { it.number }.toSet()

    private fun DemoRequisitionRepository.get(number: String) = requisitions.value.single { it.number == number }

    @Test fun submittedOrderKeepsItsQuantitiesAndWaits() = runTest {
        val repository = DemoRequisitionRepository(clock)
        val created = repository.submit(draft)
        assertEquals(created, repository.requisitions.value.first())
        assertEquals(mapOf(LevelRef(Tower.T2, 3) to 5, LevelRef(Tower.T2, 4) to 5), created.quantities)
        assertEquals(10, created.total)
        assertEquals("صباحًا", created.remarks)
        assertTrue(created.number in repository.waiting())
    }

    @Test fun incompleteOrderIsRefused() = runTest {
        val repository = DemoRequisitionRepository(clock)
        val before = repository.requisitions.value
        assertTrue(runCatching { repository.submit(draft.copy(date = null)) }.isFailure)
        assertEquals(before, repository.requisitions.value)
    }

    @Test fun sendToConfirmMovesEveryWaitingRequisitionAndNoOther() = runTest {
        val repository = DemoRequisitionRepository(clock)
        val waiting = repository.waiting()
        val others = repository.requisitions.value.filter { it.number !in waiting }
        assertTrue(repository.sendToConfirm(waiting))
        assertTrue(waiting.all { repository.get(it).status == RequisitionStatus.SENT })
        assertEquals(others, repository.requisitions.value.filter { it.number !in waiting })
        assertFalse(repository.sendToConfirm(emptySet()))
    }

    @Test fun sendToConfirmRefusesAListTheUserDidNotFullySee() = runTest {
        val repository = DemoRequisitionRepository(clock)
        val seen = repository.waiting()
        repository.submit(draft)
        assertFalse(repository.sendToConfirm(seen))
        assertTrue(repository.waiting().containsAll(seen))
    }

    @Test fun answersMoveTheOrderForwardOrBack() = runTest {
        val repository = DemoRequisitionRepository(clock)
        val number = repository.requisitions.value.first { it.pendingQuestion == PendingQuestion.QUANTITIES_CORRECT }.number

        repository.answer(number, yes = false)
        assertEquals(RequisitionStatus.WAITING, repository.get(number).status)
        assertNull(repository.get(number).reachedAt[RequisitionStatus.SENT])

        repository.sendToConfirm(repository.waiting())
        repository.answer(number, yes = true)
        assertEquals(RequisitionStatus.CONFIRMED, repository.get(number).status)

        repository.answer(number, yes = false)
        assertEquals(PendingQuestion.MATERIAL_ARRIVED, repository.get(number).pendingQuestion)

        repository.answer(number, yes = true)
        val delivered = repository.get(number)
        assertEquals(RequisitionStatus.DELIVERED, delivered.status)
        repository.answer(number, yes = true) // nothing left to answer
        assertEquals(delivered, repository.get(number))
    }

    @Test fun draftAndFavouritesSurviveARestart() = runBlocking {
        val file = folder.root.resolve("ayab.preferences_pb")
        val firstRun = Job()
        PreferenceDataStoreFactory.create(scope = CoroutineScope(Dispatchers.IO + firstRun)) { file }.let {
            LocalDraftRepository(it).save(draft)
            LocalFavouritesRepository(it).toggle("DM-RB-16")
            LocalFavouritesRepository(it).toggle("DM-TW-01")
            LocalFavouritesRepository(it).toggle("DM-TW-01")
        }
        firstRun.cancelAndJoin()

        val store = PreferenceDataStoreFactory.create { file }
        assertEquals(draft, LocalDraftRepository(store).load())
        assertEquals(setOf("DM-RB-16"), LocalFavouritesRepository(store).favourites.first())

        LocalDraftRepository(store).save(OrderDraft())
        assertEquals(OrderDraft(), LocalDraftRepository(store).load())
        store.edit { it[stringPreferencesKey("draft_order")] = "{broken" }
        assertEquals(OrderDraft(), LocalDraftRepository(store).load())
    }

    @Test fun demoDataIsConsistent() {
        assertEquals(DemoData.items.size, DemoData.items.map { it.code }.toSet().size)
        assertTrue(DemoData.requisitions(clock).flatMap { it.quantities.keys }.all { it.isValid })
        assertTrue(DemoData.requisitions(clock).none { it.number == "DEMO-${DemoData.FIRST_NEW_NUMBER}" })
    }
}
