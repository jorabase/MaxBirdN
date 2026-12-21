package com.example

import com.example.api.ClassInfo
import com.example.api.LeaderboardUserInfo
import com.example.api.LeaderboardUserItem
import com.example.api.ProfileResponse
import com.example.api.SchoolAddressInfo
import com.example.api.SchoolInfo
import com.example.api.UserInfo
import com.example.api.UserProfile
import com.example.reportcard.firstNonBlank
import com.example.reportcard.mergeStudentProfile
import com.example.reportcard.resolveProfileCandidateIds
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ReportCardProfileMergeTest {

    @Test
    fun profileResponse_parsesEvenWhenIdAndOptionalKeysAreOmitted() {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(ProfileResponse::class.java)
        val json = """
            {
              "data": {
                "profile": {
                  "first_name": "A R Tanvir",
                  "last_name": "Tanvir",
                  "gender": "M",
                  "dob": "2008-05-12T00:00:00",
                  "shift": "morning",
                  "guardian_name": "Karim Mia",
                  "guardian_mobile": "01711112222",
                  "ssc_board_name": "Cumilla",
                  "hsc_board_name": "Chattogram",
                  "board_roll_number": "123456",
                  "hsc_board_roll_number": "654321",
                  "board_reg_number": "1912345678",
                  "study_group": "HUM",
                  "class": { "display": "Class 11" },
                  "school": {
                    "name": "CHOUMUHANI GOVT. S. A. COLLEGE",
                    "address": {
                      "district": { "display": "Noakhali" },
                      "division": { "display": "Chattogram" }
                    }
                  },
                  "user": { "phone": "01812345678" }
                }
              }
            }
        """.trimIndent()

        val parsed = adapter.fromJson(json)
        val profile = parsed?.data?.profile
        assertNotNull(profile)
        assertEquals("01812345678", profile?.user?.phone)
        assertEquals("M", profile?.gender)
        assertEquals("2008-05-12T00:00:00", profile?.dob)
        assertEquals("morning", profile?.shift)
        assertEquals("Karim Mia", profile?.guardian_name)
        assertEquals("01711112222", profile?.guardian_mobile)
        assertEquals("123456", profile?.board_roll_number)
        assertEquals("654321", profile?.hsc_board_roll_number)
        assertEquals("1912345678", profile?.board_reg_number)
        assertEquals("Chattogram", profile?.school?.address?.division?.display)
        assertEquals("Noakhali", profile?.school?.address?.district?.display)
        assertNull(profile?.id)
    }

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

    @Test
    fun resolveProfileCandidateIds_filtersBlankLiteralNullAndSyntheticRoomKeys() {
        val item = LeaderboardUserItem(
            id = "prog1_phase2_all_18_12345",
            _id = "alt_id_1",
            user_id = "  ",
            student_id = "student_99",
            user = LeaderboardUserInfo(
                id = "real_user_1",
                user_id = "real_user_1",
                _id = "null",
                student_id = "student_99"
            )
        )
        val candidates = resolveProfileCandidateIds(
            primaryId = "prog1_phase2_all_18_12345",
            studentItem = item,
            programId = "prog1",
            phaseId = "phase2"
        )
        assertEquals(listOf("real_user_1", "student_99", "alt_id_1"), candidates)
    }

    @Test
    fun effectivePhone_supportsAlternatePhoneAliasFields() {
        assertEquals(
            "01711111111",
            LeaderboardUserItem(phone_number = "01711111111").effectivePhone
        )
        assertEquals(
            "01722222222",
            LeaderboardUserItem(mobile_number = "01722222222").effectivePhone
        )
        assertEquals(
            "01733333333",
            LeaderboardUserItem(contact = "01733333333").effectivePhone
        )
        assertEquals(
            "01744444444",
            LeaderboardUserItem(contact_number = "01744444444").effectivePhone
        )
        assertEquals(
            "01755555555",
            LeaderboardUserItem(msisdn = "01755555555").effectivePhone
        )
        assertEquals(
            "01866666666",
            LeaderboardUserItem(
                user = LeaderboardUserInfo(msisdn = "01866666666"),
                phone = "01711111111"
            ).effectivePhone
        )
    }

    @Test
    fun profileDebugLogFormatter_formatsPlainTextAndFieldSummaries() {
        val entries = listOf(
            com.example.reportcard.DebugLogEntry(
                time = "12:00:01.100",
                level = com.example.reportcard.DebugLogLevel.REQUEST,
                text = "POST /graphql"
            ),
            com.example.reportcard.DebugLogEntry(
                time = "12:00:01.350",
                level = com.example.reportcard.DebugLogLevel.PASS,
                text = "HTTP 200"
            )
        )
        val formatted = com.example.reportcard.ProfileDebugLogFormatter.formatAsPlainText(entries, "PASS")
        org.junit.Assert.assertTrue(formatted.contains("status=PASS"))
        org.junit.Assert.assertTrue(formatted.contains("[12:00:01.100] [REQ] POST /graphql"))
        org.junit.Assert.assertTrue(formatted.contains("[12:00:01.350] [PASS] HTTP 200"))

        val profileSummary = com.example.reportcard.ProfileDebugLogFormatter.summarizeProfileFields(
            UserProfile(id = "u1", first_name = "Tanvir", user = UserInfo(phone = null))
        )
        org.junit.Assert.assertTrue(profileSummary.contains("id=PASS"))
        org.junit.Assert.assertTrue(profileSummary.contains("first_name=PASS"))
        org.junit.Assert.assertTrue(profileSummary.contains("phone=NULL"))
        org.junit.Assert.assertTrue(profileSummary.contains("guardian_mobile=NULL"))

        val itemSummary = com.example.reportcard.ProfileDebugLogFormatter.describeLeaderboardItem(
            LeaderboardUserItem(user_id = "abc123", name = "Tanvir", rank = 18, score = 99)
        )
        org.junit.Assert.assertTrue(itemSummary.contains("user_id=SET(abc123)"))
        org.junit.Assert.assertTrue(itemSummary.contains("phone=null"))
    }
}
