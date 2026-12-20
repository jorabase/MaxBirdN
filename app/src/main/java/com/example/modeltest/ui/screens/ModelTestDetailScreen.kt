package com.example.modeltest.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.modeltest.ui.ModelTestViewModel
import com.example.modeltest.ui.components.ModelTestCountdownTimer
import com.example.modeltest.ui.components.ModelTestDetailSkeleton
import com.example.modeltest.ui.components.parseIsoDateToMillis
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.SlideViewerDialog
import com.example.ui.theme.isAppInDarkTheme
import com.example.utils.AppLang
import com.example.utils.toBengaliDigits
import com.example.utils.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelTestDetailScreen(
    modelTestId: String,
    lessonId: String? = null,
    userActivityState: String? = null,
    lessonTitle: String?,
    lessonStartTime: String?,
    lessonEndTime: String?,
    viewModel: ModelTestViewModel,
    onBack: () -> Unit,
    onStartExam: (sessionId: String) -> Unit,
    onViewFeedback: (sessionId: String) -> Unit,
    onViewResult: (modelTestId: String) -> Unit = {},
    onNavigateHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var activePdfUrl by remember { mutableStateOf<String?>(null) }
    var activePdfTitle by remember { mutableStateOf("") }
    var isSyllabusExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(modelTestId) {
        viewModel.loadModelTestDetails(modelTestId, lessonStartTime, lessonEndTime, userActivityState)
    }

    val info = uiState.modelTestInfo
    val startTimeMillis = remember(info?.start_time, lessonStartTime) {
        parseIsoDateToMillis(info?.start_time ?: lessonStartTime, isEndOfDay = false)
    }
    val endTimeMillis = remember(info?.end_time, lessonEndTime) {
        parseIsoDateToMillis(info?.end_time ?: lessonEndTime, isEndOfDay = true)
    }

    // 1. Explicit Completed
    val isCompleted = remember(info?.is_completed, info?.user_activity_state, userActivityState) {
        info?.is_completed == true ||
        info?.user_activity_state.equals("COMPLETED", ignoreCase = true) ||
        info?.user_activity_state.equals("ATTENDED", ignoreCase = true) ||
        userActivityState.equals("COMPLETED", ignoreCase = true) ||
        userActivityState.equals("ATTENDED", ignoreCase = true)
    }

    val state = remember(userActivityState, info?.user_activity_state, isCompleted) {
        if (isCompleted) {
            "COMPLETED"
        } else {
            (info?.user_activity_state?.takeIf { it.isNotBlank() } ?: userActivityState)?.uppercase() ?: ""
        }
    }

    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }

    // 2. Live State Detection:
    val isLive = remember(state, startTimeMillis, endTimeMillis, isCompleted, uiState.isMainExamCountdownFinished, now) {
        if (isCompleted) return@remember false
        if (state == "LIVE") return@remember true

        val hasEnded = (endTimeMillis != null && now > endTimeMillis)
        if (hasEnded) return@remember false

        val hasStarted = (startTimeMillis != null && now >= (startTimeMillis - 5 * 60 * 1000L)) ||
                         uiState.isMainExamCountdownFinished ||
                         (startTimeMillis == null && state != "UPCOMING")

        hasStarted
    }

    // 3. Upcoming State Detection
    val isUpcoming = remember(isLive, isCompleted, state, startTimeMillis, uiState.isMainExamCountdownFinished, now) {
        if (isLive || isCompleted) return@remember false
        if (state == "MISSED") return@remember false
        if (startTimeMillis != null && now < (startTimeMillis - 5 * 60 * 1000L) && !uiState.isMainExamCountdownFinished) {
            return@remember true
        }
        state == "UPCOMING" && (startTimeMillis == null || now < startTimeMillis)
    }

    // 4. Missed / Live Ended State Detection
    val isMissed = remember(isLive, isUpcoming, isCompleted, state, info?.is_missed, endTimeMillis, now) {
        if (isLive || isUpcoming || isCompleted) return@remember false
        (endTimeMillis != null && now > endTimeMillis) || state == "MISSED" || info?.is_missed == true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = info?.title ?: lessonTitle ?: tr("Exam Details", "পরীক্ষার বিবরণ"),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = tr("Back", "পেছনে"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Button(
                        onClick = onNavigateHome,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("Back to Home", "হোমে ফিরে যান"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        if (uiState.isInfoLoading && info == null) {
            Box(modifier = Modifier.padding(innerPadding)) {
                ModelTestDetailSkeleton()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Live Countdown or Missed/Completed Banner
                val isDark = isAppInDarkTheme()
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isLive -> if (isDark) Color(0xFF7F1D1D).copy(alpha = 0.28f) else Color(0xFFFEF2F2)
                            isCompleted -> if (isDark) Color(0xFF064E3B).copy(alpha = 0.28f) else Color(0xFFF0FDF4)
                            isMissed -> MaterialTheme.colorScheme.surface
                            else -> if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.25f) else Color(0xFFEFF6FF)
                        }
                    ),
                    border = BorderStroke(
                        1.2.dp,
                        when {
                            isLive -> if (isDark) Color(0xFFEF4444).copy(alpha = 0.5f) else Color(0xFFFCA5A5)
                            isCompleted -> if (isDark) Color(0xFF22C55E).copy(alpha = 0.5f) else Color(0xFF86EFAC)
                            isMissed -> MaterialTheme.colorScheme.outlineVariant
                            else -> if (isDark) Color(0xFF3B82F6).copy(alpha = 0.5f) else Color(0xFFBFDBFE)
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        when {
                            isLive -> {
                                // 🔴 LIVE EXAM IN PROGRESS
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFFDC2626),
                                        modifier = Modifier.size(10.dp)
                                    ) {}
                                    Text(
                                        text = tr("🔴 Live Exam Active!", "🔴 লাইভ পরীক্ষা চলছে!"),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFFFCA5A5) else Color(0xFFDC2626)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = tr(
                                        "Complete the live test within time. CQ sheets auto-submit when time ends.",
                                        "নির্ধারিত সময়ে লাইভ টেস্টটি সম্পন্ন করুন। সময় শেষ হলে CQ উত্তরপত্র স্বয়ংক্রিয়ভাবে জমা হবে।"
                                    ),
                                    fontSize = 13.5.sp,
                                    color = if (isDark) Color(0xFFFECACA) else Color(0xFF7F1D1D),
                                    textAlign = TextAlign.Center
                                )

                                if (endTimeMillis != null && endTimeMillis > now) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = tr("Time left before exam ends", "লাইভ পরীক্ষা শেষ হতে বাকি"),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isDark) Color(0xFFFCA5A5) else Color(0xFF991B1B)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    ModelTestCountdownTimer(
                                        targetEpochMillis = endTimeMillis,
                                        onTimerFinished = { /* Live window ends */ }
                                    )
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Button(
                                    onClick = {
                                        viewModel.startExamSession(
                                            modelTestId = modelTestId,
                                            isPractice = false,
                                            lessonId = lessonId,
                                            onSessionReady = onStartExam
                                        )
                                    },
                                    enabled = !uiState.isCreatingSession,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    if (uiState.isCreatingSession && !uiState.isPracticeSession) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(tr("Preparing live session...", "লাইভ সেশন প্রস্তুত হচ্ছে..."))
                                    } else {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("🔴 Start Live Test", "🔴 লাইভ টেস্ট শুরু করুন"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    }
                                }
                            }
                            isCompleted -> {
                                Text(
                                    text = tr("✅ Exam Completed", "✅ পরীক্ষা সম্পন্ন হয়েছে"),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isDark) Color(0xFF4ADE80) else Color(0xFF16A34A)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = tr(
                                        "You already attended this live exam. View your result & MCQ answers below, or take a practice test anytime.",
                                        "আপনি ইতিমধ্যে এই লাইভ পরীক্ষায় অংশ নিয়েছেন। নিচে ফলাফল ও MCQ সমাধান দেখুন বা প্র্যাকটিস টেস্ট দিন।"
                                    ),
                                    fontSize = 13.5.sp,
                                    color = if (isDark) Color(0xFFBBF7D0) else Color(0xFF14532D),
                                    textAlign = TextAlign.Center
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                // View Overall Result Button
                                Button(
                                    onClick = { onViewResult(modelTestId) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr("View Overall Result", "সার্বিক ফলাফল দেখুন"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                // View Feedback / Solution Button
                                OutlinedButton(
                                    onClick = {
                                        val fid = uiState.currentSessionId.ifBlank { modelTestId }
                                        onViewFeedback(fid)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = if (isDark) Color(0xFF4ADE80) else Color(0xFF15803D)
                                    ),
                                    border = BorderStroke(1.2.dp, if (isDark) Color(0xFF22C55E).copy(alpha = 0.6f) else Color(0xFF86EFAC)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.FactCheck, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(tr("MCQ Answers & Solutions", "MCQ উত্তর ও ব্যাখ্যা"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                            isMissed -> {
                                Text(
                                    text = tr("Live Exam Ended", "লাইভ পরীক্ষার সময় শেষ"),
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = tr(
                                        "Missed the live test? No worries — practice unlimited times below.",
                                        "লাইভ টেস্ট মিস করলেও চিন্তা নেই! নিচে আনলিমিটেড প্র্যাকটিস টেস্ট দিন।"
                                    ),
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                            else -> {
                                Text(
                                    text = tr("Starts In", "পরীক্ষা শুরু হতে বাকি"),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E40AF)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                if (startTimeMillis != null) {
                                    ModelTestCountdownTimer(
                                        targetEpochMillis = startTimeMillis,
                                        onTimerFinished = { viewModel.onMainExamCountdownFinished() }
                                    )
                                } else {
                                    Text(
                                        text = tr("Schedule will be announced soon", "পরীক্ষার সময়সূচি শীঘ্রই জানানো হবে"),
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            Icons.Default.AccessTime,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            tr("Waiting for exam to start", "পরীক্ষা শুরুর অপেক্ষায়"),
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Exam Rules & Instructions Section (shown when upcoming/active)
                if (!isMissed) {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            val defaultRules = listOf(
                                tr("The live exam can only be taken once.", "পরীক্ষা শুধুমাত্র একবারই দেওয়া যাবে।"),
                                tr("Extra time is provided to upload CQ answer sheet photos.", "CQ পরীক্ষার উত্তরের ছবি আপলোডের জন্য অতিরিক্ত সময় পাওয়া যাবে।")
                            )
                            val rulesToDisplay = info?.instructions?.ifEmpty { defaultRules } ?: defaultRules

                            rulesToDisplay.forEach { rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Text(
                                        text = "•",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF2563EB),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                    Text(
                                        text = rule,
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 19.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. MCQ & CQ Info Cards with Distinct Master Solution Buttons
                val mcqMinutes = info?.mcq_duration_minutes ?: 30
                val cqMinutes = info?.cq_duration_minutes ?: 100
                val cqDurationFormatted = if (cqMinutes >= 60) {
                    val hours = cqMinutes / 60
                    val mins = cqMinutes % 60
                    if (mins > 0) tr("${hours}h ${mins}m", "${toBengaliDigits(hours.toString())} ঘণ্টা ${toBengaliDigits(mins.toString())} মিনিট")
                    else tr("${hours}h", "${toBengaliDigits(hours.toString())} ঘণ্টা")
                } else {
                    tr("${cqMinutes} min", "${toBengaliDigits(cqMinutes.toString())} মিনিট")
                }

                // MCQ Card
                ExamPartBlockCard(
                    title = "MCQ",
                    count = tr("${info?.mcq_count ?: 30} Questions", "${toBengaliDigits((info?.mcq_count ?: 30).toString())}টি প্রশ্ন"),
                    duration = tr("${mcqMinutes} min", "সময় ${toBengaliDigits(mcqMinutes.toString())} মিনিট"),
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                    iconBg = if (isDark) Color(0xFF0C4A6E).copy(alpha = 0.55f) else Color(0xFFE0F2FE),
                    iconTint = if (isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                    showMasterSolution = !uiState.mcqMasterSolutionUrl.isNullOrBlank(),
                    onMasterSolutionClick = {
                        uiState.mcqMasterSolutionUrl?.let { url ->
                            activePdfUrl = url
                            activePdfTitle = "${info?.title ?: AppLang.tr("Model Test", "মডেল টেস্ট")} - ${AppLang.tr("MCQ Solution", "বহুনির্বাচনি সমাধান")}"
                        }
                    }
                )

                // CQ Card
                ExamPartBlockCard(
                    title = "CQ",
                    count = tr("${info?.cq_count ?: 2} Questions", "${toBengaliDigits((info?.cq_count ?: 2).toString())}টি প্রশ্ন"),
                    duration = tr(cqDurationFormatted, "সময় $cqDurationFormatted"),
                    icon = Icons.Default.EditNote,
                    iconBg = if (isDark) Color(0xFF78350F).copy(alpha = 0.55f) else Color(0xFFFEF3C7),
                    iconTint = if (isDark) Color(0xFFFCD34D) else Color(0xFFD97706),
                    showMasterSolution = !uiState.cqMasterSolutionUrl.isNullOrBlank(),
                    onMasterSolutionClick = {
                        uiState.cqMasterSolutionUrl?.let { url ->
                            activePdfUrl = url
                            activePdfTitle = "${info?.title ?: AppLang.tr("Model Test", "মডেল টেস্ট")} - ${AppLang.tr("CQ Solution", "সৃজনশীল সমাধান")}"
                        }
                    }
                )

                // 4. Subject & Chapter Expandable Card
                val subjectName = info?.subject_name 
                    ?: info?.subjects?.firstOrNull()?.display_bn 
                    ?: (info?.title?.split(" ")?.firstOrNull() ?: tr("Subject", "বিষয়"))
                
                val chapterItems = info?.hierarchy?.firstOrNull()?.chapters ?: emptyList()
                val chapterCount = if (chapterItems.isNotEmpty()) chapterItems.size else 1
                val subjectCount = info?.subjects?.size?.takeIf { it > 0 } ?: 1

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isSyllabusExpanded = !isSyllabusExpanded }
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Book 3D-styled Icon
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.3f) else Color(0xFFEFF6FF),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoStories,
                                        contentDescription = null,
                                        tint = Color(0xFF3B82F6),
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(16.dp))

                            // Subject Count
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Subjects", "বিষয়"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tr("$subjectCount", "${toBengaliDigits(subjectCount.toString())}টি"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Vertical Divider
                            Box(
                                modifier = Modifier
                                    .height(28.dp)
                                    .width(1.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant)
                            )

                            Spacer(modifier = Modifier.width(16.dp))

                            // Chapter Count
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("Chapters", "অধ্যায়"),
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = tr("$chapterCount", "${toBengaliDigits(chapterCount.toString())}টি"),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            // Expand Arrow
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(32.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSyllabusExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = if (isSyllabusExpanded) "Collapse" else "Expand",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // Expanded Subject & Chapter details
                        AnimatedVisibility(
                            visible = isSyllabusExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(modifier = Modifier.padding(top = 16.dp)) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                Spacer(modifier = Modifier.height(12.dp))

                                Text(
                                    text = tr("Included Syllabus:", "অন্তর্ভুক্ত সিলেবাস:"),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "📖 $subjectName",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )

                                        if (chapterItems.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            chapterItems.forEach { chap ->
                                                Text(
                                                    text = "• ${chap.name ?: tr("Chapter ${chap.no}", "অধ্যায় ${chap.no}")}",
                                                    fontSize = 12.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(vertical = 2.dp)
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = tr("• Chapter-wise full model test", "• অধ্যায়ভিত্তিক পূর্ণাঙ্গ মডেল টেস্ট"),
                                                fontSize = 12.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Practice Test Section (প্র্যাকটিস টেস্ট)
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Practice Test", "প্র্যাকটিস টেস্ট"),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E3A8A),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = tr("Take unlimited practice attempts anytime", "যতবার খুশি প্র্যাকটিস টেস্ট দিতে পারবেন (আনলিমিটেড)"),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF16A34A)
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Button to Start Practice Test
                        Button(
                            onClick = {
                                viewModel.startExamSession(
                                    modelTestId = modelTestId,
                                    isPractice = true,
                                    lessonId = lessonId,
                                    onSessionReady = onStartExam
                                )
                            },
                            enabled = !uiState.isPracticeLimitReached && !uiState.isCreatingSession,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            if (uiState.isCreatingSession && uiState.isPracticeSession) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Starting practice...", "প্র্যাকটিস সেশন তৈরি হচ্ছে..."))
                            } else {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("Start Practice Test", "প্র্যাকটিস টেস্ট শুরু করুন"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Notice Card (Yellow highlight)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) Color(0xFF78350F).copy(alpha = 0.28f) else Color(0xFFFFFBEB),
                            border = BorderStroke(1.dp, if (isDark) Color(0xFFF59E0B).copy(alpha = 0.45f) else Color(0xFFFDE68A)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFF59E0B),
                                    modifier = Modifier.size(18.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "i",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(
                                        "Practice tests include MCQ with instant feedback. Join the scheduled live test for CQ submission and review.",
                                        "প্র্যাকটিস টেস্টে শুধু MCQ ও ফিডব্যাক পাবেন। CQ উত্তরপত্র জমা ও রিভিউয়ের জন্য নির্ধারিত সময়ে লাইভ টেস্ট দিন।"
                                    ),
                                    fontSize = 12.5.sp,
                                    color = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E),
                                    lineHeight = 18.sp
                                )
                            }
                        }

                        // Practice Test History & feedback buttons
                        val practiceSessions = uiState.retakeContainer?.sessions ?: emptyList()
                        val effectiveSessions = if (practiceSessions.isNotEmpty()) {
                            practiceSessions
                        } else if (uiState.attemptedPracticeCount > 0) {
                            (1..uiState.attemptedPracticeCount).map { 
                                com.example.modeltest.data.RetakeSessionItem(
                                    session_id = "${modelTestId}_practice_$it",
                                    attempt_number = it,
                                    is_completed = true
                                )
                            }
                        } else emptyList()

                        if (effectiveSessions.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            Spacer(modifier = Modifier.height(14.dp))

                            effectiveSessions.forEachIndexed { index, session ->
                                val attemptNum = session.attempt_number ?: (index + 1)
                                val sid = session.session_id ?: "${modelTestId}_practice_${attemptNum}"

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp)
                                ) {
                                    Text(
                                        text = tr("Practice Test $attemptNum", "প্র্যাকটিস টেস্ট ${toBengaliDigits(attemptNum.toString())}"),
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color(0xFF93C5FD) else Color(0xFF1E3A8A)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Button(
                                        onClick = { onViewFeedback(sid) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (isDark) Color(0xFF1E3A8A).copy(alpha = 0.35f) else Color(0xFFEFF6FF),
                                            contentColor = if (isDark) Color(0xFF93C5FD) else Color(0xFF1D4ED8)
                                        ),
                                        border = BorderStroke(1.dp, if (isDark) Color(0xFF3B82F6).copy(alpha = 0.5f) else Color(0xFFDBEAFE)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp)
                                    ) {
                                        Text(
                                            text = tr("View Feedback", "ফিডব্যাক দেখুন"),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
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

    // In-app Master Solution PDF Viewer Dialog
    activePdfUrl?.let { pdfUrl ->
        SlideViewerDialog(
            slideUrl = pdfUrl,
            title = activePdfTitle,
            onDismiss = { activePdfUrl = null }
        )
    }
}

@Composable
private fun ExamPartBlockCard(
    title: String,
    count: String,
    duration: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    iconBg: Color,
    iconTint: Color,
    showMasterSolution: Boolean = true,
    onMasterSolutionClick: () -> Unit = {}
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = iconBg,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(text = title, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(text = count, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }

                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(1.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1.2f)) {
                    Text(text = duration, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            if (showMasterSolution) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onMasterSolutionClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFEFF6FF),
                        contentColor = Color(0xFF1D4ED8)
                    ),
                    border = BorderStroke(1.dp, Color(0xFFDBEAFE)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                ) {
                    Text(tr("Master Solution", "মাস্টার সল্যুশন"), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
