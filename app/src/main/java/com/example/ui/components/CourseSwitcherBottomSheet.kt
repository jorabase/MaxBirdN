package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.EnrolledProgram
import com.example.utils.AppLang
import com.example.utils.isBangla
import com.example.utils.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// LOGIC: badge states হুবহু সেম
data class ProgramBadgeInfo(val text: String, val containerColor: Color, val textColor: Color)

fun getProgramBadge(program: EnrolledProgram, isDark: Boolean = false): ProgramBadgeInfo {
    val details = program.enrollment_details
    val type = details?.type
    val isActive = details?.is_active == true
    val isTrial = type == "FullApTrial" || (program.trial_enabled == true && program.is_free != true)
    val isFree = program.is_free == true || type == "FREE"

    val trialEndDate = details?.trial_end_date
    val isTrialExpired = if (isTrial && !trialEndDate.isNullOrBlank()) {
        try {
            val format = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            val date = format.parse(trialEndDate)
            date != null && date.before(Date())
        } catch (_: Exception) {
            !isActive
        }
    } else {
        !isActive && isTrial
    }

    return when {
        isFree -> ProgramBadgeInfo(
            AppLang.tr("Free", "সম্পূর্ণ ফ্রি"),
            if (isDark) Color(0xFF064E3B).copy(alpha = 0.6f) else Color(0xFFDCFCE7),
            if (isDark) Color(0xFF6EE7B7) else Color(0xFF15803D)
        )
        isTrial && (isTrialExpired || !isActive) -> ProgramBadgeInfo(
            AppLang.tr("Trial Ended", "ফ্রি ট্রায়াল শেষ"),
            if (isDark) Color(0xFF7C2D12).copy(alpha = 0.6f) else Color(0xFFFFF3E0),
            if (isDark) Color(0xFFFDBA74) else Color(0xFFE65100)
        )
        isActive && !isTrial -> ProgramBadgeInfo(
            AppLang.tr("Enrolled", "ভর্তি হয়েছো"),
            if (isDark) Color(0xFF065F46).copy(alpha = 0.55f) else Color(0xFFE8F5E9),
            if (isDark) Color(0xFF34D399) else Color(0xFF2E7D32)
        )
        isActive && isTrial -> ProgramBadgeInfo(
            AppLang.tr("Free Trial", "ফ্রি ট্রায়াল"),
            if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.6f) else Color(0xFFE3F2FD),
            if (isDark) Color(0xFF7DD3FC) else Color(0xFF1565C0)
        )
        else -> ProgramBadgeInfo(
            AppLang.tr("Program", "প্রোগ্রাম"),
            if (isDark) Color(0xFF1E293B) else Color(0xFFF5F5F5),
            if (isDark) Color(0xFF94A3B8) else Color(0xFF616161)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseSwitcherBottomSheet(
    enrolledPrograms: List<EnrolledProgram>,
    activeProgram: EnrolledProgram?,
    onSelectProgram: (EnrolledProgram) -> Unit,
    onDismiss: () -> Unit,
    onChangeSyllabusClick: (() -> Unit)? = null,
    onBrowseCoursesClick: (() -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 12.dp)) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                )
                            )
                        )
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            // Header — সেম
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(tr("Switch Course", "কোর্স সুইচ করো"), fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        tr("Your unlocked & active courses:", "তোমার সক্রিয় কোর্সসমূহ:"),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                IconButton(onClick = onDismiss) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, "Close", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (enrolledPrograms.isEmpty()) {
                // Empty state — সেম structure, gradient CTA
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.School, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                    }

                    Text(tr("No Active Course Unlocked", "কোনো সক্রিয় কোর্স আনলক করা নেই"), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)

                    Text(
                        text = tr(
                            "Browse Courses to unlock a program with full payment or installments.",
                            "যেকোনো কোর্স আনলক করতে 'কোর্স' অপশনে গিয়ে সম্পূর্ণ পেমেন্ট অথবা কিস্তিতে ভর্তি হও।"
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )

                    if (onBrowseCoursesClick != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Button(
                            onClick = {
                                onDismiss()
                                onBrowseCoursesClick()
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("Unlock / Enroll Course", "কোর্স আনলক / ভর্তি হোন"), fontWeight = FontWeight.Bold)
                        }
                    }

                    if (onChangeSyllabusClick != null) {
                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onChangeSyllabusClick()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(tr("Change Syllabus / Class", "সিলেবাস পরিবর্তন করো"))
                        }
                    }
                }
            } else {
                val isBn = isBangla()
                val isDark = com.example.ui.theme.isAppInDarkTheme()
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(enrolledPrograms, key = { it.id }) { program ->
                        val isSelected = activeProgram?.id == program.id
                        val badge = remember(program, isBn, isDark) { getProgramBadge(program, isDark) }

                        // LOGIC: animated colors সেম
                        val animatedCardBg by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
                            animationSpec = tween(200), label = "cardBg"
                        )
                        val animatedBorderColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            animationSpec = tween(200), label = "borderColor"
                        )

                        // NEW: press scale + spring check
                        val interaction = remember { MutableInteractionSource() }
                        val isPressed by interaction.collectIsPressedAsState()
                        val cardScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.975f else 1f,
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "cardScale"
                        )
                        val checkScale by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "checkScale"
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer { scaleX = cardScale; scaleY = cardScale }
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(interactionSource = interaction, indication = null) {
                                    onSelectProgram(program)
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = animatedCardBg,
                            border = BorderStroke(width = if (isSelected) 1.5.dp else 1.dp, color = animatedBorderColor)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Icon Box — NEW: gradient when selected
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) {
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.primary,
                                                        MaterialTheme.colorScheme.secondary
                                                    )
                                                )
                                            } else {
                                                Brush.linearGradient(
                                                    listOf(
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                                    )
                                                )
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.School, null,
                                        tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(shape = RoundedCornerShape(6.dp), color = badge.containerColor) {
                                        Text(
                                            text = badge.text,
                                            color = badge.textColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    Text(
                                        text = program.title_bn ?: tr("Academic Program", "একাডেমিক প্রোগ্রাম"),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Selection Indicator — NEW: spring animated
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer { scaleX = if (checkScale > 0.05f) 1f else 1f }
                                        .clip(CircleShape)
                                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                                        .border(
                                            width = 2.dp,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            Icons.Default.Check, "Selected",
                                            tint = Color.White,
                                            modifier = Modifier
                                                .size(16.dp)
                                                .graphicsLayer {
                                                    scaleX = checkScale
                                                    scaleY = checkScale
                                                }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
