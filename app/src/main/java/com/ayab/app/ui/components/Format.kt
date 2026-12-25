package com.ayab.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.ayab.app.R
import com.ayab.app.domain.LevelRef
import com.ayab.app.domain.Tower
import com.ayab.app.domain.compactLevels
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Isolates Latin text so it keeps its own order inside an Arabic sentence. */
fun ltr(text: String) = "\u2066$text\u2069"

private val weekdays = listOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
private val months = listOf(
    "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
    "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر",
)

fun LocalDate.arabic() = "${weekdays[dayOfWeek.value - 1]} $dayOfMonth ${months[monthValue - 1]}"

fun clockTime(millis: Long): String {
    val at = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val time = "${at.hour.toString().padStart(2, '0')}:${at.minute.toString().padStart(2, '0')}"
    return "${at.dayOfMonth} ${months[at.monthValue - 1]}، ${ltr(time)}"
}

@Composable
fun Tower.label() = stringResource(if (this == Tower.T1) R.string.tower_1 else R.string.tower_2)

/** "البرج 1: L21–L23" */
@Composable
fun placesText(levels: Collection<LevelRef>): String {
    val parts = Tower.entries.mapNotNull { tower ->
        val own = levels.filter { it.tower == tower }.map { it.level }
        if (own.isEmpty()) null else "${tower.label()}: ${ltr(compactLevels(own))}"
    }
    return parts.joinToString(" · ")
}
