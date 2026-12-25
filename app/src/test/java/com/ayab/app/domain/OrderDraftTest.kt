package com.ayab.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class OrderDraftTest {
    private val today = LocalDate.of(2030, 1, 15)
    private val l05 = LevelRef(Tower.T1, 5)
    private val t2l05 = LevelRef(Tower.T2, 5)

    @Test fun towersHaveTheAgreedNumberOfLevels() {
        assertEquals(43, Tower.T1.levels.size)
        assertEquals(27, Tower.T2.levels.size)
        assertEquals("L01", Tower.T1.levels.first().name)
        assertEquals("L43", Tower.T1.levels.last().name)
    }

    @Test fun tappingAFloorSelectsItWithOneAndTappingAgainRemovesIt() {
        val draft = OrderDraft().toggle(l05)
        assertEquals(mapOf(l05 to 1), draft.quantities)
        assertTrue(draft.toggle(l05).entries.isEmpty())
    }

    @Test fun sameLevelNumberInTheOtherTowerIsSeparate() {
        val draft = OrderDraft().toggle(l05).toggle(t2l05).setQuantity(t2l05, 9)
        assertEquals(1, draft.quantities[l05])
        assertEquals(9, draft.quantities[t2l05])
        assertEquals(mapOf(t2l05 to 9), draft.clearTower(Tower.T1).quantities)
    }

    @Test fun levelsOutsideTheTowerCannotBeSelected() {
        assertTrue(OrderDraft().toggle(LevelRef(Tower.T2, 28)).isEmpty)
        assertTrue(OrderDraft().toggle(LevelRef(Tower.T1, 0)).isEmpty)
        assertTrue(OrderDraft().toggle(LevelRef(Tower.T1, 44)).isEmpty)
    }

    @Test fun rangeWorksInBothDirectionsAndKeepsExistingQuantities() {
        val start = OrderDraft().toggle(l05).setQuantity(l05, 7)
        val up = start.selectRange(Tower.T1, 3, 6)
        assertEquals(listOf(3, 4, 5, 6), up.entries.map { it.at.level })
        assertEquals(7, up.quantities[l05])
        assertEquals(up, start.selectRange(Tower.T1, 6, 3))
    }

    @Test fun rangeStopsAtTheTopOfTheTower() {
        assertEquals(listOf(26, 27), OrderDraft().selectRange(Tower.T2, 26, 40).entries.map { it.at.level })
    }

    @Test fun quantityStaysWithinLimits() {
        val draft = OrderDraft().toggle(l05)
        assertEquals(1, draft.changeQuantity(l05, -1).quantities[l05])
        assertEquals(2, draft.changeQuantity(l05, 1).quantities[l05])
        assertEquals(999, draft.setQuantity(l05, 5000).quantities[l05])
        assertEquals(999, draft.setQuantity(l05, 999).changeQuantity(l05, 1).quantities[l05])
        assertEquals(1, draft.setQuantity(l05, -3).quantities[l05])
    }

    @Test fun changingAnUnselectedLevelDoesNothing() {
        val draft = OrderDraft().toggle(l05)
        assertEquals(draft, draft.setQuantity(t2l05, 4))
        assertEquals(draft, draft.changeQuantity(t2l05, 1))
    }

    @Test fun totalAndCommonQuantity() {
        val draft = OrderDraft().selectRange(Tower.T1, 1, 3).setAllQuantities(4)
        assertEquals(12, draft.total)
        assertEquals(4, draft.commonQuantity)
        val mixed = draft.setQuantity(LevelRef(Tower.T1, 2), 5)
        assertEquals(13, mixed.total)
        assertNull(mixed.commonQuantity)
        assertNull(OrderDraft().commonQuantity)
    }

    @Test fun problemsListWhatIsMissing() {
        assertEquals(listOf(DraftProblem.NO_ITEM, DraftProblem.NO_LEVELS, DraftProblem.NO_DATE), OrderDraft().problems(today))
        val ready = OrderDraft(itemCode = "X", date = "2030-01-15").toggle(l05)
        assertTrue(ready.problems(today).isEmpty())
        assertEquals(listOf(DraftProblem.DATE_IN_PAST), ready.problems(today.plusDays(1)))
    }

    @Test fun sanitizingRepairsAStoredDraft() {
        val stored = OrderDraft(
            itemCode = "GONE",
            entries = listOf(
                OrderDraft.Entry(l05, 0), OrderDraft.Entry(l05, 8),
                OrderDraft.Entry(LevelRef(Tower.T2, 40), 2), OrderDraft.Entry(LevelRef(Tower.T1, 2), 10_000),
            ),
            date = "not a date",
            remarks = "x".repeat(1000),
        )
        val fixed = stored.sanitized(setOf("KNOWN"))
        assertNull(fixed.itemCode)
        assertNull(fixed.date)
        assertEquals(mapOf(LevelRef(Tower.T1, 2) to 999, l05 to 1), fixed.quantities)
        assertEquals(OrderDraft.MAX_REMARKS, fixed.remarks.length)
    }

    @Test fun levelsAreCompactedIntoRanges() {
        assertEquals("L03–L07, L10", compactLevels(listOf(10, 3, 4, 5, 6, 7)))
        assertEquals("L01, L02", compactLevels(listOf(2, 1)))
        assertEquals("", compactLevels(emptyList()))
    }

    @Test fun typedQuantities() {
        assertEquals(25, parseQuantity("25"))
        assertEquals(25, parseQuantity("٢٥"))
        assertEquals(999, parseQuantity("99999999999999"))
        assertNull(parseQuantity(""))
        assertNull(parseQuantity("0"))
    }

    @Test fun searchIgnoresSpellingVariantsAndWordOrder() {
        assertTrue(matchesSearch("ايبوكسى", "إيبوكسي زرع أشاير"))
        assertTrue(matchesSearch("16 حديد", "حديد تسليح 16 مم"))
        assertTrue(matchesSearch("١٦", "DM-RB-16"))
        assertTrue(matchesSearch("rb-16", "DM-RB-16"))
        assertTrue(matchesSearch("  ", "أي شيء"))
        assertFalse(matchesSearch("خشب", "حديد تسليح"))
    }
}
