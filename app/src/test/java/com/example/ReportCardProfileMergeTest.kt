package com.example

import com.example.api.ClassInfo
import com.example.api.LeaderboardUserInfo
import com.example.api.LeaderboardUserItem
import com.example.api.SchoolAddressInfo
import com.example.api.SchoolInfo
import com.example.api.UserInfo
import com.example.api.UserProfile
import com.example.reportcard.firstNonBlank
import com.example.reportcard.mergeStudentProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReportCardProfileMergeTest {

    @Test
    fun firstNonBlank_skipsNullBlankWhitespaceAndLiteralNull() {
        assertEquals("01711111111", firstNonBlank(null, "", "   ", "null", "NULL", " 01711111111 "))
        assertNull(firstNonBlank(null, "", "   ", "null"))
    }

    @Test
    fun effectivePhone_fallsBackPastBlankAndLiteralNull() {
        val item = LeaderboardUserItem(
            user = LeaderboardUserInfo(phone = "   ", mobile = "null"),
            phone = "null",
            mobile = "01812345678"
        )
        assertEquals("01812345678", item.effectivePhone)
    }

    @Test
    fun effectiveScore_fallsBackToMarksAndTotalMarks() {
        assertEquals(85, LeaderboardUserItem(score = 85, marks = 70, total_marks = 60).effectiveScore)
        assertEquals(70, LeaderboardUserItem(score = null, marks = 70, total_marks = 60).effectiveScore)
        assertEquals(60, LeaderboardUserItem(score = null, marks = null, total_marks = 60).effectiveScore)
        assertEquals(0, LeaderboardUserItem().effectiveScore)
    }

    @Test
    fun mergeStudentProfile_preservesServerPhoneWhenPresent() {
        val server = UserProfile(
            id = "u1",
            first_name = "Rafiq",
            last_name = "Islam",
            user = UserInfo(phone = "01700000000", email = "rafiq@example.com")
        )
        val item = LeaderboardUserItem(
            user_id = "u1",
            phone = "01899999999"
        )
        val merged = mergeStudentProfile(server, item, fallbackPhone = "01988888888")
        assertEquals("01700000000", merged.user?.phone)
        assertEquals("rafiq@example.com", merged.user?.email)
    }

    @Test
    fun mergeStudentProfile_fallsBackToLeaderboardItemAndSessionPhoneWhenServerBlankOrNull() {
        val server = UserProfile(
            id = "u2",
            first_name = "Nadia",
            avatar = "null",
            study_group = "",
            board_roll_number = "  ",
            `class` = ClassInfo(code = "", display = "null"),
            school = SchoolInfo(id = "s1", name = "   ", address = SchoolAddressInfo()),
            user = UserInfo(phone = "null", email = "nadia@example.com")
        )
        val item = LeaderboardUserItem(
            user_id = "u2",
            name = "Nadia Akter",
            avatar = "https://example.com/avatar.png",
            college = "Dhaka College",
            district = "Dhaka",
            division = "Dhaka",
            group = "Science",
            batch = "HSC 26",
            roll_no = "123456",
            phone = "01755555555"
        )
        val merged = mergeStudentProfile(server, item)
        assertEquals("01755555555", merged.user?.phone)
        assertEquals("nadia@example.com", merged.user?.email)
        assertEquals("https://example.com/avatar.png", merged.avatar)
        assertEquals("Dhaka College", merged.school?.name)
        assertEquals("Dhaka", merged.school?.address?.district?.display)
        assertEquals("Dhaka", merged.school?.address?.division?.display)
        assertEquals("Science", merged.study_group)
        assertEquals("HSC 26", merged.`class`?.display)
        assertEquals("123456", merged.board_roll_number)

        val mergedSelf = mergeStudentProfile(
            serverProfile = server,
            studentItem = null,
            fallbackPhone = "01911223344"
        )
        assertEquals("01911223344", mergedSelf.user?.phone)
    }
}
