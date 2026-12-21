package com.example.reportcard

import com.example.api.LeaderboardUserItem
import com.example.api.UserProfile
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class DebugLogLevel(val tag: String) {
    INFO("INFO"),
    REQUEST("REQ"),
    PASS("PASS"),
    WARN("WARN"),
    FAIL("FAIL"),
    RAW("RAW")
}

data class DebugLogEntry(
    val time: String,
    val level: DebugLogLevel,
    val text: String
)

object ProfileDebugLogFormatter {
    private val timeFormat = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    }

    private val redactedKeys = setOf(
        "authorization",
        "token",
        "access_token",
        "refresh_token",
        "id_token",
        "cookie",
        "set-cookie",
        "password",
        "pin",
        "secret"
    )

    private const val MAX_RAW_CHARS = 6000

    fun nowTime(): String = timeFormat.get()?.format(Date()) ?: "--:--:--"

    fun entry(level: DebugLogLevel, text: String): DebugLogEntry =
        DebugLogEntry(time = nowTime(), level = level, text = text)

    fun formatAsPlainText(
        entries: List<DebugLogEntry>,
        status: String
    ): String {
        val sb = StringBuilder()
        sb.appendLine("=== MaxBird API Debug Log (status=$status) ===")
        entries.forEach { e ->
            sb.append('[').append(e.time).append("] [").append(e.level.tag).append("] ")
            sb.appendLine(e.text)
        }
        return sb.toString().trimEnd()
    }

    fun formatAndRedactJson(raw: String?, maxChars: Int = MAX_RAW_CHARS): String {
        if (raw.isNullOrBlank()) return "<empty body>"
        val trimmed = raw.trim()
        val formatted = try {
            when {
                trimmed.startsWith("{") -> {
                    val obj = JSONObject(trimmed)
                    redactJsonObject(obj)
                    obj.toString(2)
                }
                trimmed.startsWith("[") -> {
                    val arr = JSONArray(trimmed)
                    redactJsonArray(arr)
                    arr.toString(2)
                }
                else -> redactInlineBearer(trimmed)
            }
        } catch (_: Exception) {
            redactInlineBearer(trimmed)
        }
        return if (formatted.length > maxChars) {
            formatted.take(maxChars) + "\n... [truncated ${formatted.length - maxChars} chars]"
        } else {
            formatted
        }
    }

    private fun redactJsonObject(obj: JSONObject) {
        val keys = obj.keys().asSequence().toList()
        for (key in keys) {
            val value = obj.opt(key)
            if (key.lowercase(Locale.US) in redactedKeys) {
                obj.put(key, "<REDACTED>")
            } else if (value is JSONObject) {
                redactJsonObject(value)
            } else if (value is JSONArray) {
                redactJsonArray(value)
            } else if (value is String) {
                val cleaned = redactInlineBearer(value)
                if (cleaned != value) obj.put(key, cleaned)
            }
        }
    }

    private fun redactJsonArray(arr: JSONArray) {
        for (i in 0 until arr.length()) {
            val value = arr.opt(i)
            when (value) {
                is JSONObject -> redactJsonObject(value)
                is JSONArray -> redactJsonArray(value)
                is String -> {
                    val cleaned = redactInlineBearer(value)
                    if (cleaned != value) arr.put(i, cleaned)
                }
            }
        }
    }

    private fun redactInlineBearer(text: String): String =
        text.replace(Regex("(?i)bearer\\s+[A-Za-z0-9._\\-]+"), "Bearer <REDACTED>")

    fun describeLeaderboardItem(item: LeaderboardUserItem?): String {
        if (item == null) return "studentItem=NULL"
        fun flag(v: String?): String = when {
            v == null -> "null"
            v.isBlank() -> "blank"
            v.trim().equals("null", ignoreCase = true) -> "\"null\""
            else -> "SET(${v.trim().take(24)})"
        }
        fun presence(v: String?): String = when {
            v == null -> "null"
            v.isBlank() -> "blank"
            v.trim().equals("null", ignoreCase = true) -> "\"null\""
            else -> "SET"
        }
        return buildString {
            append("name=").append(item.effectiveName)
            append(" | rank=").append(item.rank ?: "null")
            append(" | score=").append(item.effectiveScore)
            append("\n  ids: user_id=").append(flag(item.user_id))
            append(", id=").append(flag(item.id))
            append(", _id=").append(flag(item._id))
            append(", student_id=").append(flag(item.student_id))
            append(", user.id=").append(flag(item.user?.id))
            append(", user.user_id=").append(flag(item.user?.user_id))
            append(", user._id=").append(flag(item.user?._id))
            append(", user.student_id=").append(flag(item.user?.student_id))
            append("\n  phones: phone=").append(presence(item.phone))
            append(", mobile=").append(presence(item.mobile))
            append(", phone_number=").append(presence(item.phone_number))
            append(", mobile_number=").append(presence(item.mobile_number))
            append(", contact=").append(presence(item.contact))
            append(", contact_number=").append(presence(item.contact_number))
            append(", msisdn=").append(presence(item.msisdn))
            append(", user.phone=").append(presence(item.user?.phone))
            append(", user.mobile=").append(presence(item.user?.mobile))
            append("\n  other: gender=").append(presence(item.gender ?: item.user?.gender))
            append(", dob=").append(presence(item.dob ?: item.user?.dob))
            append(", roll=").append(presence(item.effectiveRoll))
            append(", group=").append(presence(item.group ?: item.study_group ?: item.user?.effectiveGroup))
            append(", school=").append(presence(item.effectiveCollege))
            append(", district=").append(presence(item.district ?: item.user?.district))
            append(", division=").append(presence(item.division ?: item.user?.division))
        }
    }

    fun summarizeProfileFields(profile: UserProfile?): String {
        if (profile == null) return "profile=NULL"
        fun st(v: String?): String = if (firstNonBlank(v) != null) "PASS" else "NULL"
        return buildString {
            append("id=").append(st(profile.id))
            append(", first_name=").append(st(profile.first_name))
            append(", last_name=").append(st(profile.last_name))
            append(", phone=").append(st(profile.user?.phone))
            append(", email=").append(st(profile.user?.email))
            append(", gender=").append(st(profile.gender))
            append(", dob=").append(st(profile.dob))
            append(", guardian_name=").append(st(profile.guardian_name))
            append(", guardian_mobile=").append(st(profile.guardian_mobile))
            append(", shift=").append(st(profile.shift))
            append(", class=").append(st(profile.`class`?.display ?: profile.`class`?.code))
            append(", study_group=").append(st(profile.study_group))
            append(", division=").append(st(profile.school?.address?.division?.display))
            append(", district=").append(st(profile.school?.address?.district?.display))
            append(", school=").append(st(profile.school?.name))
            append(", ssc_board=").append(st(profile.ssc_board_name))
            append(", hsc_board=").append(st(profile.hsc_board_name))
            append(", ssc_roll=").append(st(profile.board_roll_number))
            append(", hsc_roll=").append(st(profile.hsc_board_roll_number))
            append(", reg_no=").append(st(profile.board_reg_number))
        }
    }
}
