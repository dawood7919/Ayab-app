package com.ayab.app.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.ayab.app.AppContainer
import com.ayab.app.AyabApplication
import com.ayab.app.MainActivity
import com.ayab.app.domain.OrderDraft
import com.ayab.app.domain.Requisition
import com.ayab.app.domain.RequisitionStatus
import com.github.takahirom.roborazzi.captureScreenRoboImage
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** The real app with a fixed clock, so dates and screenshots do not change from day to day. */
class FixedClockApplication : AyabApplication() {
    override val container by lazy {
        AppContainer(
            PreferenceDataStoreFactory.create { filesDir.resolve("test.preferences_pb") },
            Clock.fixed(Instant.parse("2030-01-15T08:00:00Z"), ZoneOffset.UTC),
        )
    }
}

/** Drives the real screens. Also writes screenshots when run with recordRoborazziDebug. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = FixedClockApplication::class, qualifiers = "en-rUS-w384dp-h832dp-xhdpi")
class AppFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private val container get() = (compose.activity.application as AyabApplication).container

    private fun requisitions(): List<Requisition> = runBlocking { container.requisitions.requisitions.first() }
    private fun waiting() = requisitions().filter { it.status == RequisitionStatus.WAITING }
    private fun text(value: String) = compose.onNodeWithText(value, substring = true)
    private fun shot(name: String) { compose.waitForIdle(); captureScreenRoboImage("build/screenshots/$name.png") }
    private fun waitForText(value: String) = compose.waitUntil(5_000) {
        compose.onAllNodesWithText(value, substring = true).fetchSemanticsNodes().isNotEmpty()
    }

    @Test fun sendToConfirmListsEveryWaitingRequisitionFirst() {
        shot("home")
        val expected = waiting()
        assertEquals(3, expected.size)
        text("مراجعة وإرسال").performClick()
        compose.waitForIdle()
        for (requisition in expected) {
            compose.onNodeWithTag("waiting_list").performScrollToNode(hasText(requisition.number))
        }
        assertEquals("nothing may be sent before confirming", expected, waiting())
        shot("confirm")
        compose.onNodeWithTag("confirm_send").performClick()
        waitForText("لا توجد طلبات بانتظار الإرسال")
        assertEquals(emptyList<Requisition>(), waiting())
        shot("home_sent")
    }

    @Test fun orderFromSearchToSent() {
        compose.onAllNodesWithText("طلب جديد")[0].performClick()
        waitForText("حديد تسليح 12 مم")
        text("اختيار الأدوار").assertIsNotEnabled()
        compose.onNodeWithContentDescription("ابحث بالاسم أو الكود").performTextInput("rb-16")
        compose.onNodeWithContentDescription("إضافة حديد تسليح 16 مم إلى المفضلة").performClick()
        waitForText("المفضلة")
        text("DM-RB-16").performClick()
        shot("order_item")
        text("اختيار الأدوار").performClick()

        compose.onNodeWithContentDescription("البرج 1 L03").performClick()
        compose.onNodeWithContentDescription("البرج 1 L06").performTouchInput { longClick() }
        compose.onNodeWithContentDescription("البرج 1 L05").performClick()
        shot("order_tower")
        compose.onNodeWithTag("tower").performScrollToNode(hasContentDescription("البرج 1 L43"))
        shot("order_tower_top")
        text("تحديد الكميات").performClick()

        compose.onNodeWithContentDescription("زيادة نفس الكمية لكل الأدوار").performClick()
        compose.onNodeWithContentDescription("زيادة البرج 1 \u2066L04\u2069").performClick()
        text("مراجعة الطلب").performClick()
        text("حدّد تاريخ التوريد").assertIsDisplayed()
        compose.onNodeWithText("غدًا").performScrollTo().performClick()
        compose.onNodeWithTag("remarks").performScrollTo().performTextInput("التسليم صباحًا")
        shot("order_details")

        // The draft is on disk before anything is sent.
        compose.waitUntil(5_000) { runBlocking { container.drafts.load() }.remarks.isNotEmpty() }
        val saved = runBlocking { container.drafts.load() }
        assertEquals(mapOf(3 to 2, 4 to 3, 6 to 2), saved.quantities.mapKeys { it.key.level })

        text("مراجعة الطلب").performClick()
        compose.waitForIdle()
        shot("order_review")
        compose.onNodeWithTag("send_order").performClick()
        waitForText("أُضيف الطلب")
        shot("order_sent")
        val sent = requisitions().first()
        assertEquals(7, sent.total)
        assertEquals(RequisitionStatus.WAITING, sent.status)
        assertEquals("2030-01-16", sent.neededOn.toString())
        compose.waitUntil(5_000) { runBlocking { container.drafts.load() } == OrderDraft() }
        text("متابعة الطلب").performClick()
        waitForText("مراحل الطلب")
    }

    @Test fun datePickerOpensInArabic() {
        compose.onAllNodesWithText("طلب جديد")[0].performClick()
        waitForText("حديد تسليح 12 مم")
        text("DM-RB-12").performClick()
        text("اختيار الأدوار").performClick()
        compose.onNodeWithContentDescription("البرج 1 L02").performClick()
        text("تحديد الكميات").performClick()
        text("تاريخ آخر").performScrollTo().performClick()
        shot("order_date")
        compose.onNodeWithText("اختيار").performClick()
        compose.waitForIdle()
        text("الثلاثاء 15 يناير").assertIsDisplayed()
    }

    @Test fun yesMovesTheOrderToTheNextStep() {
        text("المتابعة").performClick()
        val asked = requisitions().first { it.status == RequisitionStatus.SENT }
        text("هل الكميات والأدوار صحيحة؟").assertIsDisplayed()
        shot("activity")
        compose.onNodeWithText("نعم").performClick()
        waitForText("هل وصلت المواد إلى الموقع؟")
        assertEquals(RequisitionStatus.CONFIRMED, requisitions().first { it.number == asked.number }.status)
        shot("activity_answered")
    }

    @Test fun filesCanBeSearchedAcrossFoldersAndOpened() {
        compose.onAllNodesWithText("الملفات")[0].performClick()
        waitForText("مخططات تجريبية")
        shot("files")
        text("مخططات تجريبية").performClick()
        compose.onNodeWithContentDescription("ابحث في كل الملفات").performTextInput("201")
        text("DM-BBS-201").performClick()
        compose.onNodeWithTag("file_sheet").assertIsDisplayed()
        text("لا يوجد ملف حقيقي").assertIsDisplayed()
        shot("file_sheet")
    }

    @Test @Config(qualifiers = "+night") fun darkHome() = shot("dark_home")

    @Test @Config(qualifiers = "+night") fun darkActivity() {
        text("المتابعة").performClick()
        shot("dark_activity")
    }

    @Test @Config(qualifiers = "+night") fun darkTower() {
        compose.onAllNodesWithText("طلب جديد")[0].performClick()
        waitForText("حديد تسليح 12 مم")
        text("DM-RB-12").performClick()
        shot("dark_items")
        text("اختيار الأدوار").performClick()
        text("البرج 2").performClick()
        compose.onNodeWithContentDescription("البرج 2 L02").performClick()
        compose.onNodeWithContentDescription("البرج 2 L07").performTouchInput { longClick() }
        shot("dark_tower")
    }

    /** Small phone with the system font enlarged. */
    @Test @Config(qualifiers = "en-rUS-w320dp-h640dp-xhdpi", fontScale = 1.3f) fun smallPhoneLargeText() {
        shot("small_home")
        compose.onAllNodesWithText("طلب جديد")[0].performClick()
        waitForText("حديد تسليح 12 مم")
        text("DM-RB-12").performClick()
        text("اختيار الأدوار").performClick()
        compose.onNodeWithContentDescription("البرج 1 L02").performClick()
        shot("small_tower")
        text("تحديد الكميات").performClick()
        shot("small_details")
    }

    @Test fun demoLabelIsOnEveryTab() {
        for (tab in listOf("الرئيسية", "طلب جديد", "الملفات", "المتابعة")) {
            val nodes = compose.onAllNodesWithText(tab)
            nodes[nodes.fetchSemanticsNodes().lastIndex].performClick()
            compose.waitForIdle()
            compose.onNodeWithContentDescription("نسخة تجريبية ببيانات وهمية").assertIsDisplayed()
        }
    }
}
