package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.reportcard.DebugLogEntry
import com.example.reportcard.DebugLogLevel
import com.example.reportcard.ProfileDebugLogFormatter
import com.example.utils.AppLang
import kotlinx.coroutines.delay

@Composable
fun ProfileDebugTerminalCard(
    logs: List<DebugLogEntry>,
    status: String,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(true) }
    var copied by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    val terminalBg = Color(0xFF0B1120)
    val headerBg = Color(0xFF111827)
    val borderColor = Color(0xFF26334D)
    val mutedText = Color(0xFF94A3B8)

    val effectiveStatus = if (isLoading) "RUN" else status.ifBlank { "IDLE" }
    val statusColor = when (effectiveStatus) {
        "PASS" -> Color(0xFF34D399)
        "WARN" -> Color(0xFFFBBF24)
        "FAIL" -> Color(0xFFF87171)
        "RUN" -> Color(0xFF60A5FA)
        else -> mutedText
    }
    val statusLabel = when (effectiveStatus) {
        "PASS" -> "PASS"
        "WARN" -> "WARN"
        "FAIL" -> "FAIL"
        "RUN" -> "RUN"
        else -> "IDLE"
    }

    val fullText = remember(logs, effectiveStatus) {
        if (logs.isEmpty()) {
            "=== MaxBird API Debug Log (status=$effectiveStatus) ===\nNo request logs captured yet."
        } else {
            ProfileDebugLogFormatter.formatAsPlainText(logs, effectiveStatus)
        }
    }

    LaunchedEffect(copied) {
        if (copied) {
            delay(2000)
            copied = false
        }
    }

    LaunchedEffect(logs.size) {
        if (logs.isNotEmpty() && expanded) {
            scrollState.animateScrollTo(scrollState.maxValue)
        }
    }

    fun copyLogsToClipboard() {
        runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            val clip = ClipData.newPlainText("MaxBird API Debug Log", fullText)
            clipboard?.setPrimaryClip(clip)
            copied = true
            Toast.makeText(
                context,
                AppLang.tr("Debug log copied to clipboard", "ডিবাগ লগ কপি করা হয়েছে"),
                Toast.LENGTH_SHORT
            ).show()
        }.onFailure {
            Toast.makeText(
                context,
                AppLang.tr("Failed to copy log", "লগ কপি করা যায়নি"),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_debug_terminal_card"),
        shape = RoundedCornerShape(14.dp),
        color = terminalBg,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Terminal header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(headerBg)
                    .padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = Color(0xFFE2E8F0),
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppLang.tr("API Debug Terminal", "API ডিবাগ টার্মিনাল"),
                        color = Color(0xFFF1F5F9),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = AppLang.tr(
                            "${logs.size} lines • $statusLabel",
                            "${logs.size} লাইন • $statusLabel"
                        ),
                        color = statusColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onRefresh,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("debug_terminal_refresh_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = AppLang.tr("Re-run live API request", "লাইভ API রিকোয়েস্ট আবার চালান"),
                        tint = if (isLoading) mutedText else Color(0xFF60A5FA),
                        modifier = Modifier.size(19.dp)
                    )
                }

                IconButton(
                    onClick = { copyLogsToClipboard() },
                    modifier = Modifier.testTag("debug_terminal_copy_icon_button")
                ) {
                    Icon(
                        imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                        contentDescription = AppLang.tr("Copy debug log", "ডিবাগ লগ কপি করুন"),
                        tint = if (copied) Color(0xFF34D399) else Color(0xFFE2E8F0),
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("debug_terminal_toggle_button")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expanded) {
                            AppLang.tr("Collapse terminal", "টার্মিনাল ছোট করুন")
                        } else {
                            AppLang.tr("Expand terminal", "টার্মিনাল বড় করুন")
                        },
                        tint = mutedText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = borderColor)

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 110.dp, max = 230.dp)
                            .verticalScroll(scrollState)
                            .horizontalScroll(horizontalScrollState)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                            .testTag("debug_terminal_log_viewport")
                    ) {
                        SelectionContainer {
                            if (logs.isEmpty()) {
                                Text(
                                    text = AppLang.tr(
                                        "> Waiting for request... Tap Refresh to inspect live server reply.",
                                        "> রিকোয়েস্টের অপেক্ষায়... লাইভ সার্ভার রিপ্লাই দেখতে রিফ্রেশে ট্যাপ করুন।"
                                    ),
                                    color = mutedText,
                                    fontSize = 10.5.sp,
                                    lineHeight = 15.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    logs.forEach { entry ->
                                        val levelColor = when (entry.level) {
                                            DebugLogLevel.REQUEST -> Color(0xFF60A5FA)
                                            DebugLogLevel.PASS -> Color(0xFF34D399)
                                            DebugLogLevel.WARN -> Color(0xFFFBBF24)
                                            DebugLogLevel.FAIL -> Color(0xFFF87171)
                                            DebugLogLevel.RAW -> Color(0xFFCBD5E1)
                                            DebugLogLevel.INFO -> Color(0xFF94A3B8)
                                        }
                                        Text(
                                            text = "[${entry.time}] [${entry.level.tag}] ${entry.text}",
                                            color = levelColor,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = borderColor)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(headerBg)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { copyLogsToClipboard() },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("debug_terminal_copy_button"),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (copied) Color(0xFF059669) else Color(0xFF2563EB),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copied) {
                                    AppLang.tr("Copied!", "কপি হয়েছে!")
                                } else {
                                    AppLang.tr("Copy Full Log", "সম্পূর্ণ লগ কপি করুন")
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
