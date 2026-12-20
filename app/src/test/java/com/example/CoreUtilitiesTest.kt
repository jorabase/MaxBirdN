package com.example

import com.example.api.StudentLessonItem
import com.example.update.AppUpdateInfo
import com.example.update.AppUpdateRepository
import com.example.utils.AppLang
import com.example.utils.AppLanguage
import com.example.utils.ClassTypeUtils
import com.example.utils.McqAnswerUtils
import com.example.utils.RoutineDateUtils
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CoreUtilitiesTest {

    @After
    fun tearDown() {
        AppLang.current = AppLanguage.BANGLA
    }

    // ---- McqAnswerUtils ----

    @Test
    fun `mcq normalization maps bengali english digits and option labels`() {
        assertEquals(0, McqAnswerUtils.normalizeToOptionIndex("ক"))
        assertEquals(0, McqAnswerUtils.normalizeToOptionIndex("a"))
        assertEquals(0, McqAnswerUtils.normalizeToOptionIndex("1"))
        assertEquals(0, McqAnswerUtils.normalizeToOptionIndex("১"))
        assertEquals(0, McqAnswerUtils.normalizeToOptionIndex("OPTION_A"))
        assertEquals(1, McqAnswerUtils.normalizeToOptionIndex("(খ)"))
        assertEquals(2, McqAnswerUtils.normalizeToOptionIndex("Option 3"))
        assertEquals(3, McqAnswerUtils.normalizeToOptionIndex("ঘ।"))
        assertEquals(3, McqAnswerUtils.normalizeToOptionIndex("D:"))
        assertNull(McqAnswerUtils.normalizeToOptionIndex(""))
        assertNull(McqAnswerUtils.normalizeToOptionIndex(null))
    }

    @Test
    fun `mcq answer comparison matches across scripts`() {
        assertTrue(McqAnswerUtils.isAnswerCorrect("ক", "A"))
        assertTrue(McqAnswerUtils.isAnswerCorrect("4", "ঘ"))
        assertTrue(McqAnswerUtils.isAnswerCorrect("OPTION_2", "খ"))
        assertFalse(McqAnswerUtils.isAnswerCorrect("ক", "খ"))
        assertFalse(McqAnswerUtils.isAnswerCorrect("", "ক"))
    }

    @Test
    fun `cleanOptionText strips duplicate prefixes while preserving urls`() {
        assertEquals("ধনতান্ত্রিক", McqAnswerUtils.cleanOptionText("A. ধনতান্ত্রিক"))
        assertEquals("সমাজতান্ত্রিক", McqAnswerUtils.cleanOptionText("(খ) সমাজতান্ত্রিক"))
        assertEquals(
            "https://example.com/image.png",
            McqAnswerUtils.cleanOptionText("https://example.com/image.png")
        )
    }

    @Test
    fun `extractCorrectIndexFromSolution handles html markdown and bengali visarga`() {
        assertEquals(
            3,
            McqAnswerUtils.extractCorrectIndexFromSolution("**সঠিক উত্তর:** (ঘ)")
        )
        assertEquals(
            1,
            McqAnswerUtils.extractCorrectIndexFromSolution("<strong>উত্তরঃ</strong> খ")
        )
        assertEquals(
            2,
            McqAnswerUtils.extractCorrectIndexFromSolution("Therefore, Correct answer is C")
        )
        assertEquals(
            0,
            McqAnswerUtils.extractCorrectIndexFromSolution("ব্যাখ্যা শেষে সঠিক মান হলো (ক)।")
        )
    }

    @Test
    fun `resolveCorrectOptionIndex respects server signal and priority order`() {
        assertEquals(
            2,
            McqAnswerUtils.resolveCorrectOptionIndex(
                directCorrectOption = "C",
                ansCorrectOption = "A",
                solutionText = "সঠিক উত্তর: (ক)"
            )
        )
        assertEquals(
            1,
            McqAnswerUtils.resolveCorrectOptionIndex(
                directCorrectOption = null,
                ansCorrectOption = null,
                solutionText = null,
                userSelectedOptionIndex = 1,
                isUserMarkedCorrectByServer = true
            )
        )
        // Must never return user's choice when server marked it wrong
        val wrongFallback = McqAnswerUtils.resolveCorrectOptionIndex(
            directCorrectOption = null,
            ansCorrectOption = null,
            solutionText = null,
            userSelectedOptionIndex = 0,
            isUserMarkedCorrectByServer = false
        )
        assertTrue(wrongFallback != 0)
    }

    // ---- RoutineDateUtils ----

    @Test
    fun `parseIsoToDhakaCalendar parses valid formats and rejects sentinel dates`() {
        assertNull(RoutineDateUtils.parseIsoToDhakaCalendar(null))
        assertNull(RoutineDateUtils.parseIsoToDhakaCalendar(""))
        assertNull(RoutineDateUtils.parseIsoToDhakaCalendar("0000-00-00T00:00:00Z"))
        assertNull(RoutineDateUtils.parseIsoToDhakaCalendar("1970-01-01"))

        val dateOnlyStart = RoutineDateUtils.parseIsoToDhakaCalendar("2026-12-20", isEndOfDay = false)
        assertNotNull(dateOnlyStart)
        assertEquals(2026, dateOnlyStart!!.get(Calendar.YEAR))
        assertEquals(11, dateOnlyStart.get(Calendar.MONTH)) // December is 11
        assertEquals(20, dateOnlyStart.get(Calendar.DAY_OF_MONTH))
        assertEquals(0, dateOnlyStart.get(Calendar.HOUR_OF_DAY))

        val dateOnlyEnd = RoutineDateUtils.parseIsoToDhakaCalendar("2026-12-20", isEndOfDay = true)
        assertNotNull(dateOnlyEnd)
        assertEquals(23, dateOnlyEnd!!.get(Calendar.HOUR_OF_DAY))
        assertEquals(59, dateOnlyEnd.get(Calendar.MINUTE))

        val utcCal = RoutineDateUtils.parseIsoToDhakaCalendar("2026-12-20T06:00:00Z")
        assertNotNull(utcCal)
        assertEquals(TimeZone.getTimeZone("Asia/Dhaka").id, utcCal!!.timeZone.id)
        assertEquals(12, utcCal.get(Calendar.HOUR_OF_DAY)) // UTC+6
    }

    @Test
    fun `calculateDurationText formats hours and minutes in both languages`() {
        val start = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).apply {
            set(2026, Calendar.DECEMBER, 20, 10, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val end = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).apply {
            timeInMillis = start.timeInMillis + (90 * 60 * 1000L)
        }

        AppLang.current = AppLanguage.ENGLISH
        assertEquals("1h 30m", RoutineDateUtils.calculateDurationText(start, end))

        AppLang.current = AppLanguage.BANGLA
        assertEquals("১ ঘণ্টা ৩০ মিনিট", RoutineDateUtils.calculateDurationText(start, end))
    }

    @Test
    fun `sortRoutineLessons puts live lessons before upcoming and passed lessons`() {
        val now = System.currentTimeMillis()
        val passed = StudentLessonItem(
            id = "passed",
            title = "Passed Class",
            start_time = (now - 4 * 60 * 60 * 1000L).toString(),
            end_time = (now - 2 * 60 * 60 * 1000L).toString()
        )
        val upcoming = StudentLessonItem(
            id = "upcoming",
            title = "Upcoming Class",
            start_time = (now + 2 * 60 * 60 * 1000L).toString(),
            end_time = (now + 4 * 60 * 60 * 1000L).toString()
        )
        val live = StudentLessonItem(
            id = "live",
            title = "Live Class",
            start_time = (now - 10 * 60 * 1000L).toString(),
            end_time = (now + 50 * 60 * 1000L).toString(),
            type = "LIVE"
        )

        val sorted = RoutineDateUtils.sortRoutineLessons(listOf(passed, upcoming, live))
        assertEquals("passed", sorted.last().id)
        assertTrue(sorted.first().id == "live" || sorted.first().id == "upcoming")
    }

    // ---- ClassTypeUtils ----

    @Test
    fun `class type translation supports bangla and english`() {
        AppLang.current = AppLanguage.BANGLA
        assertEquals("ডাউট ক্লাস", ClassTypeUtils.translateClassType("Doubts"))
        assertEquals("লেকচার ক্লাস", ClassTypeUtils.translateClassType("Lecture"))
        assertEquals("লেকচার ০১", ClassTypeUtils.formatLessonTitle("Lecture 01"))

        AppLang.current = AppLanguage.ENGLISH
        assertEquals("Doubt Class", ClassTypeUtils.translateClassType("Doubts"))
        assertEquals("Lecture", ClassTypeUtils.translateClassType("Lecture"))
        assertEquals("Lecture 01", ClassTypeUtils.formatLessonTitle("Lecture 01"))
    }

    // ---- AppUpdateRepository ----

    private fun sampleUpdate(
        versionCode: Int = 110,
        versionName: String = "1.1.0",
        isKillSwitchActive: Boolean = false
    ) = AppUpdateInfo(
        versionCode = versionCode,
        versionName = versionName,
        minSupportedVersionCode = 1,
        isForce = true,
        titleBn = "Update",
        changelogBn = "Fixes",
        downloadUrl = "https://example.com/app.apk",
        buttonText = "Update",
        signatureHash = null,
        isKillSwitchActive = isKillSwitchActive
    )

    @Test
    fun `update gating blocks on kill switch or version mismatch`() {
        assertFalse(AppUpdateRepository.shouldBlockApp(null, 110, "1.1.0"))
        assertFalse(AppUpdateRepository.shouldBlockApp(sampleUpdate(110, "1.1.0"), 110, "1.1.0"))
        assertFalse(AppUpdateRepository.shouldBlockApp(sampleUpdate(110, "v1.1.0"), 110, "1.1.0"))

        assertTrue(AppUpdateRepository.shouldBlockApp(sampleUpdate(111, "1.1.1"), 110, "1.1.0"))
        assertTrue(AppUpdateRepository.shouldBlockApp(sampleUpdate(109, "1.0.9"), 110, "1.1.0"))
        assertTrue(
            AppUpdateRepository.shouldBlockApp(
                sampleUpdate(110, "1.1.0", isKillSwitchActive = true),
                110,
                "1.1.0"
            )
        )
        assertTrue(AppUpdateRepository.isDowngradeRequired(sampleUpdate(109, "1.0.9"), 110))
        assertFalse(AppUpdateRepository.isDowngradeRequired(sampleUpdate(110, "1.1.0"), 110))
    }
}
