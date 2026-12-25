package com.ayab.app.data.demo

import com.ayab.app.domain.CatalogItem
import com.ayab.app.domain.ChatMessage
import com.ayab.app.domain.FileFolder
import com.ayab.app.domain.FileKind
import com.ayab.app.domain.LevelRef
import com.ayab.app.domain.PendingQuestion
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.RequisitionStatus
import com.ayab.app.domain.SiteFile
import com.ayab.app.domain.Tower
import java.time.Clock
import java.time.Duration
import java.time.LocalDate

/** Everything here is invented. Do not put real project data in this file. */
object DemoData {
    const val FIRST_NEW_NUMBER = 1007
    const val CREATED_TEXT = "تم إنشاء الطلب، وهو بانتظار الإرسال للتأكيد."

    fun questionText(question: PendingQuestion) = when (question) {
        PendingQuestion.QUANTITIES_CORRECT -> "هل الكميات والأدوار صحيحة؟"
        PendingQuestion.MATERIAL_ARRIVED -> "هل وصلت المواد إلى الموقع؟"
    }

    val items = listOf(
        CatalogItem("DM-RB-12", "حديد تسليح 12 مم", "حديد تسليح", "ربطة"),
        CatalogItem("DM-RB-16", "حديد تسليح 16 مم", "حديد تسليح", "ربطة"),
        CatalogItem("DM-RB-25", "حديد تسليح 25 مم", "حديد تسليح", "ربطة"),
        CatalogItem("DM-CP-25", "وصلات ميكانيكية 25 مم", "وصلات", "صندوق"),
        CatalogItem("DM-CP-32", "وصلات ميكانيكية 32 مم", "وصلات", "صندوق"),
        CatalogItem("DM-SP-40", "بسكوت خرساني 40 مم", "مستلزمات", "كيس"),
        CatalogItem("DM-TW-01", "سلك رباط", "مستلزمات", "لفة"),
        CatalogItem("DM-FT-20", "زراجين شدة مع الصواميل", "شدة", "طقم"),
        CatalogItem("DM-PL-18", "ألواح خشب شدة 18 مم", "شدة", "لوح"),
        CatalogItem("DM-WS-10", "شريط مانع للمياه", "عزل", "لفة"),
        CatalogItem("DM-EP-05", "إيبوكسي زرع أشاير", "كيماويات", "عبوة"),
    )

    fun requisitions(clock: Clock): List<Requisition> {
        val today = LocalDate.now(clock)
        fun make(
            number: Int, item: Int, tower: Tower, levels: IntRange, quantity: Int,
            dueInDays: Long, status: RequisitionStatus, hoursAgo: Long, remarks: String = "",
        ): Requisition {
            val created = clock.instant().minus(Duration.ofHours(hoursAgo))
            val steps = RequisitionStatus.entries.take(status.ordinal + 1)
            val reached = steps.associateWith { created.plus(Duration.ofMinutes(35L * it.ordinal)).toEpochMilli() }
            val texts = listOf(
                CREATED_TEXT, "أُرسل الطلب للتأكيد.",
                "تم تأكيد الطلب، وجارٍ تجهيز المواد.", "شكرًا، سُجّل استلام المواد في الموقع.",
            )
            return Requisition(
                number = "DEMO-$number",
                item = items[item],
                quantities = levels.associate { LevelRef(tower, it) to quantity },
                neededOn = today.plusDays(dueInDays),
                remarks = remarks,
                status = status,
                reachedAt = reached,
                messages = steps.map { ChatMessage(false, texts[it.ordinal], reached.getValue(it)) },
            )
        }
        return listOf(
            make(1006, 1, Tower.T1, 21..23, 4, 2, RequisitionStatus.WAITING, 2, "التسليم من البوابة الشرقية"),
            make(1005, 3, Tower.T2, 14..15, 6, 1, RequisitionStatus.WAITING, 3),
            make(1004, 5, Tower.T1, 20..20, 12, 1, RequisitionStatus.WAITING, 5),
            make(1003, 7, Tower.T2, 12..13, 8, 1, RequisitionStatus.SENT, 8),
            make(1002, 2, Tower.T1, 18..20, 5, 0, RequisitionStatus.CONFIRMED, 27),
            make(1001, 6, Tower.T1, 17..19, 10, -1, RequisitionStatus.DELIVERED, 52),
        )
    }

    fun folders(today: LocalDate): List<FileFolder> {
        fun file(code: String, name: String, kind: FileKind, rev: Int, kb: Int, daysAgo: Long) =
            SiteFile(code, name, kind, "R$rev", kb, today.minusDays(daysAgo))
        return listOf(
            FileFolder("drawings", "مخططات تجريبية", listOf(
                file("DM-DWG-101", "مسقط نموذجي للدور", FileKind.DRAWING, 3, 2480, 2),
                file("DM-DWG-102", "تفاصيل تسليح الحوائط", FileKind.DRAWING, 2, 3120, 6),
                file("DM-DWG-103", "قطاع رأسي للبرج", FileKind.DRAWING, 1, 1890, 14),
            )),
            FileFolder("schedules", "جداول الحديد", listOf(
                file("DM-BBS-201", "جدول تفريد الحديد", FileKind.SHEET, 4, 210, 1),
                file("DM-BBS-202", "ملخص الأوزان", FileKind.SHEET, 1, 96, 9),
            )),
            FileFolder("methods", "طرق التنفيذ", listOf(
                file("DM-MS-301", "طريقة تركيب الوصلات", FileKind.PDF, 2, 860, 20),
                file("DM-MS-302", "خطوات صب الحوائط", FileKind.PDF, 1, 1140, 31),
            )),
            FileFolder("inspections", "طلبات الفحص", listOf(
                file("DM-IR-401", "نموذج فحص التسليح", FileKind.PDF, 1, 180, 4),
                file("DM-IR-402", "قائمة فحص الشدة", FileKind.PDF, 2, 154, 5),
            )),
            FileFolder("photos", "صور الموقع", listOf(
                file("DM-IMG-501", "صورة تقدم الأعمال", FileKind.IMAGE, 1, 3400, 1),
                file("DM-IMG-502", "صورة تخزين المواد", FileKind.IMAGE, 1, 2950, 3),
            )),
        )
    }
}
