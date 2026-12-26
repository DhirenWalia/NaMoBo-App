package com.example.ui.parent

import com.example.Features
import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import com.example.BuildConfig
import com.example.R
import com.example.data.db.entity.ChildProfileEntity
import com.example.data.db.entity.ConsentRecordEntity
import com.example.data.db.entity.LevelRecordEntity
import com.example.data.prefs.AppPrefs
import com.example.data.repo.AppUsageRow
import com.example.data.repo.ChildDailySummary
import com.example.data.repo.SessionSummary
import com.example.engine.breaks.BreakScheduler
import com.example.engine.config.ItemKind
import com.example.kidmode.PermissionSnapshot
import com.example.ui.components.*
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors
import kotlin.math.roundToInt

/**
 * Shared Kolam bottom navigation bar for Parent Hub (`HOME`), Choose Apps (`APPS`), and Settings (`SETTINGS`).
 */
@Composable
fun ParentBottomNav(
    current: String,
    onHome: () -> Unit,
    onApps: () -> Unit,
    onSettings: () -> Unit
) {
    Surface(
        color = NamoboColors.SurfaceWhite,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(thickness = 1.5.dp, color = NamoboColors.CardBorder)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ParentNavItem(
                    selected = current == "HOME",
                    icon = Icons.Default.Home,
                    label = stringResource(R.string.nav_home),
                    testTag = "nav_home",
                    onClick = onHome,
                    modifier = Modifier.weight(1f)
                )
                ParentNavItem(
                    selected = current == "APPS",
                    icon = Icons.Default.Apps,
                    label = stringResource(R.string.nav_apps),
                    testTag = "nav_apps",
                    onClick = onApps,
                    modifier = Modifier.weight(1f)
                )
                ParentNavItem(
                    selected = current == "SETTINGS",
                    icon = Icons.Default.Settings,
                    label = stringResource(R.string.nav_settings),
                    testTag = "nav_settings",
                    onClick = onSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ParentNavItem(
    selected: Boolean,
    icon: ImageVector,
    label: String,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (selected) NamoboColors.TealTint else Color.Transparent
    val fg = if (selected) NamoboColors.TealDeep else NamoboColors.InkMuted
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
        Text(
            text = label,
            fontFamily = Baloo2Family,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            fontSize = 12.sp,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * P1 · Parent Hub Home.
 * Add Child button is intentionally ONLY on Settings (P6) per user instruction.
 */
@Composable
fun ParentHomeScreen(
    prefs: AppPrefs,
    children: List<ChildProfileEntity>,
    summaries: Map<String, ChildDailySummary>,
    permissions: PermissionSnapshot,
    popupIntervalForChild: (ChildProfileEntity) -> Int,
    onOpenReport: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenSettings: () -> Unit,
    onEndKidMode: () -> Unit
) {
    Scaffold(
        containerColor = NamoboColors.Cream,
        bottomBar = { ParentBottomNav("HOME", {}, onOpenApps, onOpenSettings) }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            JaaliPatternBackground(
                modifier = Modifier.fillMaxWidth().height(170.dp),
                alpha = 0.16f
            )
            Column(modifier = Modifier.fillMaxSize()) {
                if (prefs.demoMode) DemoModeBanner()
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.parent_home_title),
                                fontFamily = Baloo2Family,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 30.sp,
                                color = NamoboColors.Ink
                            )
                            KolamLoopIcon(size = 42.dp)
                        }
                    }

                    if (!permissions.requiredReady) {
                        item {
                            val missingName = if (!permissions.usageAccessGranted) {
                                stringResource(R.string.perm_usage_title)
                            } else {
                                stringResource(R.string.perm_overlay_title)
                            }
                            TactileSurface(
                                onClick = onOpenPermissions,
                                containerColor = NamoboColors.GentleCoralLight,
                                borderColor = NamoboColors.GentleCoral,
                                shadowOffset = 3.dp,
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth().testTag("missing_perm_banner")
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = NamoboColors.GentleCoral)
                                    Text(
                                        text = stringResource(R.string.banner_missing_perm, missingName),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NamoboColors.Ink,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NamoboColors.GentleCoral)
                                }
                            }
                        }
                    }

                    if (prefs.kidModeActive) {
                        item {
                            TactilePrimaryButton(
                                text = stringResource(R.string.parent_end_kid_mode),
                                containerColor = NamoboColors.Terracotta,
                                onClick = onEndKidMode,
                                modifier = Modifier.fillMaxWidth().testTag("end_kid_mode_btn")
                            )
                        }
                    }

                    if (prefs.kidModeActive) item {
                        InfoCard(
                            containerColor = NamoboColors.SurfaceWhite.copy(alpha = 0.92f),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            cornerRadius = 16.dp
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(18.dp))
                                Text(
                                    text = stringResource(R.string.parent_exit_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NamoboColors.InkMuted
                                )
                            }
                        }
                    }

                    item { KolamDotDivider() }

                    items(children, key = { it.id }) { child ->
                        val sum = summaries[child.id]
                        val gapMin = popupIntervalForChild(child)
                        val appMin = (sum?.funMinutesToday ?: 0) + (sum?.learningAppMinutesToday ?: 0)
                        val learnMin = (sum?.learningAppMinutesToday ?: 0) + (sum?.namoboLearningMinutesToday ?: 0)
                        val stars = sum?.totalStars ?: 0

                        InfoCard(
                            modifier = Modifier.testTag("child_card_${child.id}"),
                            contentPadding = PaddingValues(18.dp),
                            cornerRadius = 24.dp
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AvatarBadge(child.avatarId, size = 58.dp, haldiRing = true)
                                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = child.nickname,
                                            fontFamily = Baloo2Family,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 22.sp,
                                            color = NamoboColors.Ink,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = formatClassLabel(child.classLevel),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NamoboColors.InkMuted
                                        )
                                        Text(
                                            text = stringResource(R.string.popup_freq_short, gapMin, sum?.popupsToday ?: 0),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NamoboColors.TealDeep
                                        )
                                    }
                                    LevelBadge(child.currentLevel)
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    MiniHubStatTile(
                                        label = stringResource(R.string.hub_stat_apps),
                                        value = "${appMin}m",
                                        valueColor = NamoboColors.Terracotta,
                                        bgColor = NamoboColors.TerracottaTint.copy(alpha = 0.55f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniHubStatTile(
                                        label = stringResource(R.string.hub_stat_learning),
                                        value = "${learnMin}m",
                                        valueColor = NamoboColors.SuccessGreen,
                                        bgColor = NamoboColors.SuccessGreenLight.copy(alpha = 0.65f),
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniHubStatTile(
                                        label = stringResource(R.string.hub_stat_stars),
                                        value = "$stars",
                                        valueColor = NamoboColors.StarInk,
                                        bgColor = NamoboColors.StarYellowLight,
                                        showStar = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                TactilePrimaryButton(
                                    text = stringResource(R.string.report_and_analysis),
                                    onClick = { onOpenReport(child.id) },
                                    leading = { Icon(Icons.Default.BarChart, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp)) },
                                    modifier = Modifier.fillMaxWidth().testTag("report_analysis_btn_${child.id}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniHubStatTile(
    label: String,
    value: String,
    valueColor: Color,
    bgColor: Color,
    showStar: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .border(1.5.dp, NamoboColors.CardBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = NamoboColors.InkMuted,
            maxLines = 1
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (showStar) {
                Icon(Icons.Default.Star, contentDescription = null, tint = NamoboColors.Marigold, modifier = Modifier.size(15.dp))
            }
            Text(
                text = value,
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

/** P2 / P3 · Combined Usage Report + Improvement Score ring card. */
@Composable
fun ChildReportScreen(
    summary: ChildDailySummary?,
    popupIntervalMin: Int,
    onOpenImprovementStats: () -> Unit,
    onBack: () -> Unit
) {
    if (summary == null) {
        Box(Modifier.fillMaxSize().background(NamoboColors.Cream), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = NamoboColors.Teal)
        }
        return
    }
    var tab by remember { mutableIntStateOf(0) }
    var showAppBreakdown by remember { mutableStateOf(false) }
    val improvementScore = (100 - summary.child.currentScore.roundToInt()).coerceIn(0, 100)
    val levelColor = NamoboColors.forLevel(summary.child.currentLevel)
    val activeBreakdown = if (tab == 0) summary.appBreakdownToday else summary.appBreakdownWeek
    val totalWeekAppMin = remember(summary.appBreakdownWeek) { summary.appBreakdownWeek.sumOf { it.seconds } / 60 }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileBackButton(onClick = onBack, testTag = "report_back_btn")
            AvatarBadge(summary.child.avatarId, size = 48.dp, haldiRing = true)
            Text(
                text = stringResource(R.string.report_title, summary.child.nickname),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                color = NamoboColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            LevelBadge(summary.child.currentLevel)
        }

        Spacer(Modifier.height(14.dp))

        // Clickable Improvement Score card with circular progress ring
        TactileSurface(
            onClick = onOpenImprovementStats,
            containerColor = NamoboColors.SurfaceWhite,
            borderColor = NamoboColors.Kajal,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth().testTag("improvement_score_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ScoreRing(score = improvementScore, color = levelColor, size = 66.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.improvement_score_title),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = NamoboColors.Ink
                    )
                    Text(
                        text = "$improvementScore / 100 · " + stringResource(R.string.improvement_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = NamoboColors.InkMuted
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NamoboColors.TealDeep)
            }
        }

        Spacer(Modifier.height(14.dp))

        // Tactile segmented toggle: Today | This week
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(NamoboColors.SurfaceWhite)
                .border(1.5.dp, NamoboColors.CardBorder, RoundedCornerShape(18.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SegmentedTogglePill(
                label = stringResource(R.string.tab_today),
                selected = tab == 0,
                onClick = { tab = 0; showAppBreakdown = false },
                modifier = Modifier.weight(1f).testTag("tab_today")
            )
            SegmentedTogglePill(
                label = stringResource(R.string.tab_week),
                selected = tab == 1,
                onClick = { tab = 1; showAppBreakdown = false },
                modifier = Modifier.weight(1f).testTag("tab_week")
            )
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (tab == 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = stringResource(R.string.report_fun_time),
                        value = "${summary.funMinutesToday + summary.learningAppMinutesToday} min",
                        accent = NamoboColors.Terracotta,
                        hint = stringResource(R.string.report_tap_apps_hint),
                        expanded = showAppBreakdown,
                        onClick = { showAppBreakdown = !showAppBreakdown },
                        modifier = Modifier.weight(1f).testTag("overall_app_time_tile")
                    )
                    StatTile(
                        label = stringResource(R.string.report_learning_time),
                        value = "${summary.learningAppMinutesToday + summary.namoboLearningMinutesToday} min",
                        accent = NamoboColors.SuccessGreen,
                        modifier = Modifier.weight(1f)
                    )
                }
                AnimatedVisibility(visible = showAppBreakdown) {
                    AppUsageBreakdownCard(rows = activeBreakdown)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = stringResource(R.string.report_popups_today),
                        value = summary.popupsToday.toString(),
                        accent = NamoboColors.TealDeep,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = stringResource(R.string.report_interval_now),
                        value = "${popupIntervalMin}m",
                        accent = NamoboColors.SubjectMaths,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                StatTile(
                    label = stringResource(R.string.report_fun_time),
                    value = "$totalWeekAppMin min",
                    accent = NamoboColors.Terracotta,
                    hint = stringResource(R.string.report_tap_apps_hint),
                    expanded = showAppBreakdown,
                    onClick = { showAppBreakdown = !showAppBreakdown },
                    modifier = Modifier.fillMaxWidth().testTag("overall_app_time_week_tile")
                )
                AnimatedVisibility(visible = showAppBreakdown) {
                    AppUsageBreakdownCard(rows = activeBreakdown)
                }
                InfoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.report_fun_time),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = NamoboColors.Ink
                        )
                        SimpleBarChart(summary.weekFunMinutes, NamoboColors.Terracotta)
                    }
                }
                InfoCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            stringResource(R.string.report_learning_time),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = NamoboColors.Ink
                        )
                        SimpleBarChart(summary.weekLearningMinutes, NamoboColors.Teal)
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = stringResource(R.string.report_first_try),
                        value = "${summary.firstTryRateWeek}%",
                        accent = NamoboColors.TealDeep,
                        modifier = Modifier.weight(1f)
                    )
                    if (Features.READING_LAB) {
                        StatTile(
                            label = stringResource(R.string.report_read_aloud),
                            value = "${summary.readAloudAvgWeek}%",
                            accent = NamoboColors.SuccessGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ScoreRing(score: Int, color: Color, size: androidx.compose.ui.unit.Dp = 66.dp) {
    val sweep = (score.coerceIn(0, 100) / 100f) * 360f
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 8.dp.toPx()
            val inset = strokeW / 2f
            val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
            drawArc(
                color = NamoboColors.CardBorder.copy(alpha = 0.7f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round)
            )
        }
        Text(
            text = score.toString(),
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 20.sp,
            color = NamoboColors.Ink
        )
    }
}

@Composable
private fun SegmentedTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) NamoboColors.Teal else Color.Transparent)
            .border(
                width = if (selected) 2.dp else 0.dp,
                color = if (selected) NamoboColors.Kajal else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = if (selected) Color.White else NamoboColors.InkMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun AppUsageBreakdownCard(rows: List<AppUsageRow>) {
    val context = LocalContext.current
    val maxSec = (rows.maxOfOrNull { it.seconds } ?: 1).coerceAtLeast(1)

    InfoCard(modifier = Modifier.testTag("per_app_breakdown_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(R.string.report_per_app_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp,
                color = NamoboColors.Ink
            )
            if (rows.isEmpty()) {
                Text(
                    stringResource(R.string.report_no_app_usage),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NamoboColors.InkMuted
                )
            } else {
                rows.forEachIndexed { idx, row ->
                    val barColor = NamoboColors.AppBarPalette[idx % NamoboColors.AppBarPalette.size]
                    val ratio = (row.seconds.toFloat() / maxSec.toFloat()).coerceIn(0.06f, 1f)
                    val iconBitmap: Bitmap? = remember(row.packageName) {
                        runCatching {
                            context.packageManager.getApplicationIcon(row.packageName).toBitmap(192, 192)
                        }.getOrNull()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap.asImageBitmap(),
                                contentDescription = row.label,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.5.dp, NamoboColors.Kajal, RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(NamoboColors.TealTint)
                                    .border(1.5.dp, NamoboColors.Kajal, RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(row.label.take(1).uppercase(), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
                            }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(row.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = NamoboColors.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                val timeText = if (row.minutes >= 1) "${row.minutes} min" else stringResource(R.string.report_less_than_min)
                                Text(timeText, fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = barColor)
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(NamoboColors.Cream)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(ratio)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    hint: String? = null,
    expanded: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    if (onClick != null) {
        TactileSurface(
            onClick = onClick,
            containerColor = NamoboColors.SurfaceWhite,
            borderColor = NamoboColors.Kajal,
            borderWidth = 2.dp,
            shadowOffset = 3.dp,
            shape = RoundedCornerShape(18.dp),
            modifier = modifier
        ) {
            StatTileContent(label, value, accent, hint, showChevron = true, expanded = expanded)
        }
    } else {
        InfoCard(
            cornerRadius = 18.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = modifier
        ) {
            StatTileContent(label, value, accent, hint, showChevron = false, expanded = false)
        }
    }
}

@Composable
private fun StatTileContent(
    label: String,
    value: String,
    accent: Color,
    hint: String?,
    showChevron: Boolean,
    expanded: Boolean
) {
    Column(
        modifier = if (showChevron) Modifier.fillMaxWidth().padding(14.dp) else Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = NamoboColors.InkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (showChevron) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = NamoboColors.TealDeep,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Text(
            text = value,
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            color = accent
        )
        if (hint != null) {
            Text(hint, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
        }
    }
}

/** P4 · Detailed stats & adaptive colour-grading guide. */
@Composable
fun ImprovementStatsScreen(
    summary: ChildDailySummary?,
    gapMinutes: Int,
    levels: List<LevelRecordEntity>,
    onBack: () -> Unit
) {
    if (summary == null) return
    val child = summary.child
    val improvementScore = (100 - child.currentScore.roundToInt()).coerceIn(0, 100)
    val levelColor = NamoboColors.forLevel(child.currentLevel)
    val tipRes = when (child.currentLevel.uppercase()) {
        "GREEN" -> R.string.tip_green
        "YELLOW" -> R.string.tip_yellow
        "ORANGE" -> R.string.tip_orange
        else -> R.string.tip_red
    }
    val trackedDays = remember(summary.weekFunMinutes) {
        summary.weekFunMinutes.count { it.second > 0 }.coerceAtLeast(1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileBackButton(onClick = onBack, testTag = "improvement_back_btn")
            Text(
                stringResource(R.string.improvement_stats_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                color = NamoboColors.Ink
            )
        }

        InfoCard(cornerRadius = 22.dp, contentPadding = PaddingValues(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LevelBadge(child.currentLevel)
                    Text(
                        text = "$improvementScore / 100",
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 26.sp,
                        color = levelColor
                    )
                }
                Text(
                    text = stringResource(R.string.level_gap_info, gapMinutes),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = NamoboColors.TealDeep
                )
                Text(
                    text = stringResource(R.string.report_popups_week_summary, summary.popupsToday, summary.popupsWeek),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NamoboColors.InkMuted
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(NamoboColors.Cream)
                        .border(1.dp, NamoboColors.CardBorder, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                ) {
                    Text(stringResource(tipRes), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = NamoboColors.Ink)
                }
                Text(stringResource(R.string.level_guide_note), style = MaterialTheme.typography.bodySmall, color = NamoboColors.InkMuted)
            }
        }

        InfoCard(cornerRadius = 22.dp) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(R.string.color_matrix_title),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = NamoboColors.Ink
                )
                val bands = listOf(
                    Triple("GREEN", R.string.level_green, R.string.color_band_green),
                    Triple("YELLOW", R.string.level_yellow, R.string.color_band_yellow),
                    Triple("ORANGE", R.string.level_orange, R.string.color_band_orange),
                    Triple("RED", R.string.level_red, R.string.color_band_red)
                )
                bands.forEach { (key, nameRes, descRes) ->
                    val isCurrent = child.currentLevel.equals(key, ignoreCase = true)
                    val bandColor = NamoboColors.forLevel(key)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isCurrent) bandColor.copy(alpha = 0.16f) else NamoboColors.Cream.copy(alpha = 0.5f))
                            .border(if (isCurrent) 2.dp else 1.dp, if (isCurrent) bandColor else NamoboColors.CardBorder, RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.size(12.dp).clip(CircleShape).background(bandColor))
                        Text(
                            stringResource(nameRes),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = NamoboColors.Ink,
                            modifier = Modifier.width(68.dp)
                        )
                        Text(
                            stringResource(descRes),
                            style = MaterialTheme.typography.bodySmall,
                            color = NamoboColors.InkMuted,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatTile(stringResource(R.string.report_first_try), "${summary.firstTryRateWeek}%", NamoboColors.TealDeep, modifier = Modifier.weight(1f))
            StatTile(stringResource(R.string.report_read_aloud), "${summary.readAloudAvgWeek}%", NamoboColors.SuccessGreen, modifier = Modifier.weight(1f))
        }

        // Early estimate pill
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(NamoboColors.StarYellowLight)
                .border(1.5.dp, NamoboColors.Kajal, CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Default.Schedule, contentDescription = null, tint = NamoboColors.StarInk, modifier = Modifier.size(15.dp))
            Text(
                text = stringResource(R.string.hub_early_estimate, trackedDays),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = NamoboColors.StarInk
            )
        }

        if (levels.isNotEmpty()) {
            levels.forEach { rec ->
                InfoCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(rec.reason, fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NamoboColors.Ink)
                            Text("${rec.windowStart} → ${rec.windowEnd}", style = MaterialTheme.typography.labelSmall, color = NamoboColors.InkMuted)
                        }
                        LevelBadge(rec.level)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

/**
 * P6 · Settings:
 * - Child profiles (with `+ Add child` ONLY here, not on P1) + Edit profile sheet (P7)
 * - Shared Popup frequency
 * - NEW: Popup priority order drag-to-reorder ranker (Quiz, Puzzle, Read Aloud, Drawing -> 50/30/10/10%)
 * - Labs toggles (hides tiles on Kid Mode Home only; popups still use them)
 * - 3-part Language switcher (हिन्दी | English | Hinglish)
 * - Opening the Parent Hub info card
 * - Permissions, Change passkey, Privacy, and 7-tap version Demo Panel trigger
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: AppPrefs,
    children: List<ChildProfileEntity>,
    availableTopics: List<com.example.data.repo.NamoboRepository.TopicOption>,
    primaryChild: ChildProfileEntity?,
    primarySummary: ChildDailySummary?,
    effectivePopupMin: Int,
    onLanguage: (String) -> Unit,
    onPopupIntervalChange: (Int) -> Unit,
    onPopupCategoryOrderChange: (List<ItemKind>) -> Unit,
    onToggleMathsLab: (Boolean) -> Unit,
    onToggleReadingLab: (Boolean) -> Unit,
    micGranted: Boolean,
    onToggleSpeakAnswers: (Boolean) -> Unit,
    onAddChild: () -> Unit,
    onUpdateChildProfile: (String, String, Int, Int, Int, Int, Set<String>, Set<String>) -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onChangePasskey: () -> Unit,
    onOpenDemoGate: () -> Unit,
    onOpenHome: () -> Unit,
    webLink: com.example.data.sync.WebLink
) {
    var versionTaps by remember { mutableIntStateOf(0) }
    val speechContext = androidx.compose.ui.platform.LocalContext.current
    var editingChild by remember { mutableStateOf<ChildProfileEntity?>(null) }
    val categoryOrder = remember(prefs.popupCategoryOrderCsv) {
        BreakScheduler.parseCategoryOrder(prefs.popupCategoryOrderCsv)
    }

    editingChild?.let { child ->
        EditChildProfileSheet(
            child = child,
            availableTopics = availableTopics,
            appLang = prefs.appLanguage,
            onDismiss = { editingChild = null },
            onSave = { name, avatarId, year, month, classLvl, subjects, topics ->
                onUpdateChildProfile(child.id, name, avatarId, year, month, classLvl, subjects, topics)
                editingChild = null
            }
        )
    }

    Scaffold(
        containerColor = NamoboColors.Cream,
        bottomBar = { ParentBottomNav("SETTINGS", onOpenHome, onOpenApps, {}) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (prefs.demoMode) DemoModeBanner()
            Text(
                text = stringResource(R.string.settings_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 30.sp,
                color = NamoboColors.Ink
            )

            // Child Profiles card (Add child lives ONLY here on P6)
            InfoCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.settings_profiles_title),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = NamoboColors.Ink
                        )
                        if (children.size < 3) {
                            TactilePillChip(
                                label = "+ " + stringResource(R.string.add_another_child),
                                selected = true,
                                containerColor = NamoboColors.Teal,
                                borderColor = NamoboColors.Kajal,
                                contentColor = Color.White,
                                onClick = onAddChild,
                                modifier = Modifier.testTag("settings_add_child_btn")
                            )
                        }
                    }
                    children.forEach { child ->
                        TactileSurface(
                            onClick = { editingChild = child },
                            containerColor = NamoboColors.Cream,
                            borderColor = NamoboColors.CardBorder,
                            borderWidth = 1.5.dp,
                            shadowOffset = 2.dp,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().testTag("edit_child_${child.id}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AvatarBadge(child.avatarId, size = 48.dp, haldiRing = true)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        child.nickname,
                                        fontFamily = Baloo2Family,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 17.sp,
                                        color = NamoboColors.Ink
                                    )
                                    val classText = formatClassLabel(child.classLevel)
                                    val ageDisplay = if (child.birthYear > 0 && child.birthMonth in 1..12) {
                                        "${computeAgeFromBirth(child.birthYear, child.birthMonth)}y · $classText"
                                    } else {
                                        "${child.age}y · $classText"
                                    }
                                    Text(ageDisplay, style = MaterialTheme.typography.bodySmall, color = NamoboColors.InkMuted)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(NamoboColors.TealTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.settings_edit_profile),
                                        tint = NamoboColors.TealDeep,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Shared Popup Frequency card
            InfoCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        stringResource(R.string.settings_popup_freq_title),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NamoboColors.Ink
                    )
                    val modeLabel = if (prefs.popupIntervalOverrideMinutes == 0) {
                        stringResource(R.string.settings_popup_auto_desc, effectivePopupMin)
                    } else {
                        stringResource(R.string.settings_popup_manual_desc, effectivePopupMin)
                    }
                    Text(
                        modeLabel,
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = NamoboColors.TealDeep
                    )
                    Text(
                        text = stringResource(R.string.settings_popup_common_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = NamoboColors.InkMuted
                    )
                    Text(
                        text = stringResource(R.string.report_popups_week_summary, primarySummary?.popupsToday ?: 0, primarySummary?.popupsWeek ?: 0),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = NamoboColors.InkMuted
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0 to R.string.interval_auto,
                            1 to R.string.interval_1m,
                            5 to R.string.interval_5m,
                            10 to R.string.interval_10m,
                            15 to R.string.interval_15m,
                            20 to R.string.interval_20m,
                            30 to R.string.interval_30m
                        ).forEach { (mins, res) ->
                            val selected = prefs.popupIntervalOverrideMinutes == mins
                            TactilePillChip(
                                label = stringResource(res),
                                selected = selected,
                                containerColor = if (selected) NamoboColors.Teal else NamoboColors.PureWhite,
                                borderColor = NamoboColors.Kajal,
                                contentColor = if (selected) Color.White else NamoboColors.Ink,
                                onClick = { onPopupIntervalChange(mins) },
                                modifier = Modifier.testTag("interval_chip_${mins}m")
                            )
                        }
                    }
                }
            }

            WebLinkCard(prefs = prefs, webLink = webLink)

            // Popup Priority Order drag-to-reorder ranker
            PopupPriorityRankerCard(
                order = categoryOrder.filter { Features.READING_LAB || it != ItemKind.READ_ALOUD },
                onOrderChange = onPopupCategoryOrderChange
            )

            // Labs card (only hides tiles on Kid Mode Home; timed popups still use all labs)
            InfoCard(cornerRadius = 22.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(R.string.settings_labs_title),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = NamoboColors.Ink
                    )
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.tile_learning_lab), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.Ink)
                        Switch(
                            checked = prefs.showMathsLab,
                            onCheckedChange = onToggleMathsLab,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NamoboColors.Teal
                            )
                        )
                    }
                    HorizontalDivider(color = NamoboColors.CardBorder)
                    val canListen = remember { com.example.speech.isPrivateSpeechAvailable(speechContext) }
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.settings_speak_answers), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.Ink)
                            Text(
                                stringResource(
                                    when {
                                        !canListen -> R.string.settings_speak_answers_missing
                                        prefs.speakAnswers && !micGranted -> R.string.settings_speak_answers_blocked
                                        else -> R.string.settings_speak_answers_desc
                                    }
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = NamoboColors.InkMuted
                            )
                        }
                        Switch(
                            checked = canListen && micGranted && prefs.speakAnswers,
                            enabled = canListen,
                            onCheckedChange = onToggleSpeakAnswers,
                            modifier = Modifier.testTag("speak_answers_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NamoboColors.Teal
                            )
                        )
                    }
                    if (Features.READING_LAB) {
                        HorizontalDivider(color = NamoboColors.CardBorder)
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(stringResource(R.string.tile_reading_lab), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.Ink)
                            Switch(
                                checked = prefs.showReadingLab,
                                onCheckedChange = onToggleReadingLab,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = NamoboColors.Teal
                                )
                            )
                        }
                    }
                }
            }

            if (Features.HINDI) {
                // Language 3-part segmented switcher (HI | EN | Hinglish)
                InfoCard(cornerRadius = 22.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Language, contentDescription = null, tint = NamoboColors.TealDeep)
                            Text(
                                stringResource(R.string.settings_language),
                                fontFamily = Baloo2Family,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = NamoboColors.Ink
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(NamoboColors.Cream)
                                .border(1.5.dp, NamoboColors.CardBorder, RoundedCornerShape(16.dp))
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            SegmentedTogglePill(
                                label = "हिन्दी",
                                selected = prefs.appLanguage == "hi",
                                onClick = { onLanguage("hi") },
                                modifier = Modifier.weight(1f).testTag("settings_lang_hi")
                            )
                            SegmentedTogglePill(
                                label = "English",
                                selected = prefs.appLanguage == "en",
                                onClick = { onLanguage("en") },
                                modifier = Modifier.weight(1f).testTag("settings_lang_en")
                            )
                            SegmentedTogglePill(
                                label = stringResource(R.string.lang_hinglish),
                                selected = prefs.appLanguage == "hinglish",
                                onClick = { onLanguage("hinglish") },
                                modifier = Modifier.weight(1f).testTag("settings_lang_hinglish")
                            )
                        }
                    }
                }
            }

            // Opening the Parent Hub tip card
            InfoCard(
                containerColor = NamoboColors.TealTint.copy(alpha = 0.55f),
                borderColor = NamoboColors.Teal.copy(alpha = 0.45f),
                cornerRadius = 20.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KolamLoopIcon(size = 38.dp)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            stringResource(R.string.gate_settings_title),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = NamoboColors.Ink
                        )
                        Text(
                            stringResource(R.string.gate_settings_sub),
                            style = MaterialTheme.typography.bodySmall,
                            color = NamoboColors.InkMuted
                        )
                    }
                }
            }

            SettingsLinkCard(Icons.Default.Security, stringResource(R.string.settings_permissions), onOpenPermissions)
            SettingsLinkCard(Icons.Default.Lock, stringResource(R.string.passkey_create_title), onChangePasskey)
            SettingsLinkCard(Icons.Default.PrivacyTip, stringResource(R.string.settings_privacy), onOpenPrivacy)

            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodyMedium,
                color = NamoboColors.InkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        versionTaps++
                        if (versionTaps >= 7) {
                            versionTaps = 0
                            onOpenDemoGate()
                        }
                    }
                    .padding(vertical = 14.dp)
                    .testTag("settings_version_tap")
            )
        }
    }
}

/**
 * Interactive drag-to-reorder priority ranker for popup categories.
 * Supports both touch drag gestures on the row handle and accessible 48dp Up/Down buttons.
 */
@Composable
private fun PopupPriorityRankerCard(
    order: List<ItemKind>,
    onOrderChange: (List<ItemKind>) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val rowStepPx = with(density) { 96.dp.toPx() }

    var localOrder by remember(order) { mutableStateOf(order) }
    var draggedKind by remember { mutableStateOf<ItemKind?>(null) }
    var dragAccumY by remember { mutableFloatStateOf(0f) }

    InfoCard(cornerRadius = 22.dp, modifier = Modifier.testTag("popup_priority_card")) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.settings_popup_priority_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = NamoboColors.Ink
            )
            Text(
                text = stringResource(R.string.settings_popup_priority_sub),
                style = MaterialTheme.typography.bodySmall,
                color = NamoboColors.InkMuted
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                localOrder.forEachIndexed { idx, kind ->
                    key(kind) {
                        val isDragging = draggedKind == kind
                        val elevation by animateDpAsState(if (isDragging) 6.dp else 0.dp, label = "drag_elev")
                        // With Read Aloud hidden, its share goes to the top choice.
                        val weightPct = BreakScheduler.weightPercentForRank(idx) + if (idx == 0 && !Features.READING_LAB) 10 else 0
                        val (labelRes, icon, tint) = when (kind) {
                            ItemKind.QUIZ -> Triple(R.string.cat_quiz, Icons.Default.Quiz, NamoboColors.SubjectMaths)
                            ItemKind.PUZZLE -> Triple(R.string.cat_puzzle, Icons.Default.Extension, NamoboColors.Terracotta)
                            ItemKind.READ_ALOUD -> Triple(R.string.cat_read_aloud, Icons.AutoMirrored.Filled.MenuBook, NamoboColors.SubjectHindi)
                            ItemKind.DRAWING -> Triple(R.string.cat_drawing, Icons.Default.Brush, NamoboColors.SubjectDrawing)
                        }
                        val rankBg = if (idx == 0) NamoboColors.Teal else NamoboColors.Cream
                        val rankFg = if (idx == 0) Color.White else NamoboColors.Ink
                        val rowBg = if (isDragging) NamoboColors.TealTint else NamoboColors.PureWhite
                        val rowBorder = if (isDragging || idx == 0) NamoboColors.Teal else NamoboColors.CardBorder

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .zIndex(if (isDragging) 2f else 0f)
                                .graphicsLayer {
                                    if (isDragging) {
                                        translationY = dragAccumY
                                        scaleX = 1.02f
                                        scaleY = 1.02f
                                        shadowElevation = elevation.toPx()
                                    }
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(rowBg)
                                .border(if (isDragging || idx == 0) 2.dp else 1.5.dp, rowBorder, RoundedCornerShape(16.dp))
                                .testTag("priority_row_${kind.name}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .pointerInput(kind) {
                                        detectVerticalDragGestures(
                                            onDragStart = {
                                                draggedKind = kind
                                                dragAccumY = 0f
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            },
                                            onVerticalDrag = { change, dragAmount ->
                                                change.consume()
                                                if (draggedKind != kind) return@detectVerticalDragGestures
                                                val curIdx = localOrder.indexOf(kind)
                                                if (curIdx == -1) return@detectVerticalDragGestures
                                                dragAccumY += dragAmount
                                                if (dragAccumY > rowStepPx * 0.55f && curIdx < localOrder.lastIndex) {
                                                    val mutable = localOrder.toMutableList()
                                                    val moved = mutable.removeAt(curIdx)
                                                    mutable.add(curIdx + 1, moved)
                                                    localOrder = mutable
                                                    dragAccumY -= rowStepPx
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                } else if (dragAccumY < -rowStepPx * 0.55f && curIdx > 0) {
                                                    val mutable = localOrder.toMutableList()
                                                    val moved = mutable.removeAt(curIdx)
                                                    mutable.add(curIdx - 1, moved)
                                                    localOrder = mutable
                                                    dragAccumY += rowStepPx
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                }
                                            },
                                            onDragEnd = {
                                                draggedKind = null
                                                dragAccumY = 0f
                                                onOrderChange(localOrder)
                                            },
                                            onDragCancel = {
                                                draggedKind = null
                                                dragAccumY = 0f
                                                localOrder = order
                                            }
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    Icons.Default.DragIndicator,
                                    contentDescription = stringResource(R.string.settings_popup_priority_sub),
                                    tint = NamoboColors.InkMuted,
                                    modifier = Modifier.size(22.dp)
                                )

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(rankBg)
                                        .border(1.5.dp, NamoboColors.Kajal, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${idx + 1}",
                                        fontFamily = Baloo2Family,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = rankFg
                                    )
                                }

                                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))

                                Text(
                                    text = stringResource(labelRes),
                                    fontFamily = Baloo2Family,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = NamoboColors.Ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )

                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(if (idx == 0) NamoboColors.StarYellowLight else NamoboColors.Cream)
                                        .border(1.dp, if (idx == 0) NamoboColors.Marigold else NamoboColors.CardBorder, CircleShape)
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.cat_weight_pct, weightPct),
                                        fontFamily = Baloo2Family,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 12.sp,
                                        color = if (idx == 0) NamoboColors.StarInk else NamoboColors.InkMuted
                                    )
                                }
                            }

                            HorizontalDivider(color = NamoboColors.CardBorder.copy(alpha = 0.6f))

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        val curIdx = localOrder.indexOf(kind)
                                        if (curIdx > 0) {
                                            val next = localOrder.toMutableList()
                                            val item = next.removeAt(curIdx)
                                            next.add(curIdx - 1, item)
                                            localOrder = next
                                            onOrderChange(next)
                                        }
                                    },
                                    enabled = idx > 0,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("priority_up_${kind.name}")
                                ) {
                                    Icon(
                                        Icons.Default.KeyboardArrowUp,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = stringResource(R.string.cat_move_up),
                                        fontFamily = Baloo2Family,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        val curIdx = localOrder.indexOf(kind)
                                        if (curIdx in 0 until localOrder.lastIndex) {
                                            val next = localOrder.toMutableList()
                                            val item = next.removeAt(curIdx)
                                            next.add(curIdx + 1, item)
                                            localOrder = next
                                            onOrderChange(next)
                                        }
                                    },
                                    enabled = idx < localOrder.lastIndex,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("priority_down_${kind.name}")
                                ) {
                                    Icon(
                                        Icons.Default.KeyboardArrowDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(2.dp))
                                    Text(
                                        text = stringResource(R.string.cat_move_down),
                                        fontFamily = Baloo2Family,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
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

/**
 * P7 · Edit child profile modal bottom sheet with scrollable form and sticky Cancel / Save buttons.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun EditChildProfileSheet(
    child: ChildProfileEntity,
    availableTopics: List<com.example.data.repo.NamoboRepository.TopicOption>,
    appLang: String,
    onDismiss: () -> Unit,
    onSave: (String, Int, Int, Int, Int, Set<String>, Set<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val currentYear = remember { java.time.LocalDate.now().year }
    var name by remember(child.id) { mutableStateOf(child.nickname) }
    var avatarId by remember(child.id) { mutableIntStateOf(child.avatarId) }
    var birthYear by remember(child.id) {
        mutableIntStateOf(if (child.birthYear > 0) child.birthYear else (currentYear - child.age.coerceIn(1, 18)))
    }
    var birthMonth by remember(child.id) {
        mutableIntStateOf(if (child.birthMonth in 1..12) child.birthMonth else 1)
    }
    var classLevel by remember(child.id) { mutableIntStateOf(child.classLevel.coerceIn(0, 8)) }
    var selectedSubjects by remember(child.id) {
        mutableStateOf(child.weakSubjectsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }
    var selectedTopics by remember(child.id) {
        mutableStateOf(child.topicsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet())
    }
    var classExpanded by remember { mutableStateOf(false) }

    val allSubjects = Features.subjects(listOf(
        "MATHS" to R.string.subj_maths,
        "ENGLISH" to R.string.subj_english,
        "HINDI" to R.string.subj_hindi,
        "EVS" to R.string.subj_evs
    ))
    val visibleTopics = remember(selectedSubjects, availableTopics) {
        availableTopics.filter { it.subject in selectedSubjects }
    }
    val canSave = name.isNotBlank() && birthYear > 0 && birthMonth in 1..12

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = NamoboColors.Cream,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .width(44.dp)
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(NamoboColors.CardBorder)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    stringResource(R.string.settings_edit_profile),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 22.sp,
                    color = NamoboColors.Ink
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_cancel), tint = NamoboColors.InkMuted)
                }
            }

            HorizontalDivider(color = NamoboColors.CardBorder)

            // Scrollable form body
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { v -> name = v.filter { it.isLetter() || it == ' ' }.take(24) },
                    label = { Text(stringResource(R.string.child_name)) },
                    placeholder = { Text(stringResource(R.string.child_name_placeholder)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_child_name_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NamoboColors.PureWhite,
                        unfocusedContainerColor = NamoboColors.PureWhite,
                        focusedBorderColor = NamoboColors.Teal,
                        unfocusedBorderColor = NamoboColors.CardBorder
                    )
                )

                Text(
                    stringResource(R.string.child_avatar),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = NamoboColors.Ink
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KID_AVATARS.indices.forEach { idx ->
                        AvatarBadge(
                            avatarId = idx,
                            size = 50.dp,
                            selected = avatarId == idx,
                            haldiRing = avatarId == idx
                        ) { avatarId = idx }
                    }
                }

                Text(
                    stringResource(R.string.child_dob_label),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = NamoboColors.Ink
                )
                BirthYearMonthPicker(
                    birthYear = birthYear,
                    birthMonth = birthMonth,
                    onYearChange = { birthYear = it },
                    onMonthChange = { birthMonth = it }
                )

                ExposedDropdownMenuBox(expanded = classExpanded, onExpandedChange = { classExpanded = !classExpanded }) {
                    OutlinedTextField(
                        value = formatClassLabel(classLevel),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.child_class)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NamoboColors.PureWhite,
                            unfocusedContainerColor = NamoboColors.PureWhite,
                            focusedBorderColor = NamoboColors.Teal,
                            unfocusedBorderColor = NamoboColors.CardBorder
                        )
                    )
                    ExposedDropdownMenu(expanded = classExpanded, onDismissRequest = { classExpanded = false }) {
                        CLASS_LEVEL_OPTIONS.forEach { cls ->
                            DropdownMenuItem(
                                text = { Text(formatClassLabel(cls)) },
                                onClick = {
                                    classLevel = cls
                                    classExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    stringResource(R.string.settings_subjects_to_focus),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = NamoboColors.Ink
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    allSubjects.forEach { (key, res) ->
                        val active = key in selectedSubjects
                        TactilePillChip(
                            label = stringResource(res),
                            selected = active,
                            containerColor = if (active) NamoboColors.Teal else NamoboColors.PureWhite,
                            borderColor = NamoboColors.Kajal,
                            contentColor = if (active) Color.White else NamoboColors.Ink,
                            onClick = {
                                val nextSubj = if (active) selectedSubjects - key else selectedSubjects + key
                                selectedSubjects = nextSubj
                                selectedTopics = selectedTopics.filter { code ->
                                    availableTopics.any { it.code == code && it.subject in nextSubj }
                                }.toSet()
                            }
                        )
                    }
                }

                if (visibleTopics.isNotEmpty()) {
                    Text(
                        stringResource(R.string.settings_things_to_focus),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = NamoboColors.Ink
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleTopics.forEach { topic ->
                            val active = topic.code in selectedTopics
                            val label = if (appLang == "hi") topic.nameHi else topic.nameEn
                            TactilePillChip(
                                label = label,
                                selected = active,
                                containerColor = if (active) NamoboColors.TealTint else NamoboColors.PureWhite,
                                borderColor = if (active) NamoboColors.Teal else NamoboColors.CardBorder,
                                contentColor = if (active) NamoboColors.TealDeep else NamoboColors.Ink,
                                onClick = {
                                    selectedTopics = if (active) selectedTopics - topic.code else selectedTopics + topic.code
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }

            // Sticky Cancel / Save footer
            Surface(color = NamoboColors.SurfaceWhite) {
                Column {
                    HorizontalDivider(color = NamoboColors.CardBorder)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TactileOutlinedButton(
                            text = stringResource(R.string.action_cancel),
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f)
                        )
                        TactilePrimaryButton(
                            text = stringResource(R.string.action_save),
                            enabled = canSave,
                            onClick = {
                                if (canSave) {
                                    onSave(name.trim(), avatarId, birthYear, birthMonth, classLevel, selectedSubjects, selectedTopics)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("edit_child_save_btn")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsLinkCard(icon: ImageVector, label: String, onClick: () -> Unit) {
    TactileSurface(
        onClick = onClick,
        containerColor = NamoboColors.SurfaceWhite,
        borderColor = NamoboColors.Kajal,
        borderWidth = 2.dp,
        shadowOffset = 3.dp,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NamoboColors.TealTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(20.dp))
                }
                Text(label, fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NamoboColors.Ink)
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = NamoboColors.InkMuted)
        }
    }
}

/** P8 · Privacy & data screen. */
@Composable
fun PrivacyScreen(consent: ConsentRecordEntity?, onDeleteAll: () -> Unit, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TactileBackButton(onClick = onBack, testTag = "privacy_back_btn")
                Text(
                    stringResource(R.string.privacy_title),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = NamoboColors.Ink
                )
            }

            InfoCard(
                containerColor = NamoboColors.SuccessGreenLight.copy(alpha = 0.45f),
                borderColor = NamoboColors.SuccessGreen.copy(alpha = 0.5f),
                cornerRadius = 22.dp
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(NamoboColors.SuccessGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.privacy_collected_title),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = NamoboColors.Ink
                        )
                        Text(
                            stringResource(R.string.privacy_collected_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NamoboColors.InkMuted
                        )
                    }
                }
            }

            InfoCard(
                containerColor = NamoboColors.GentleCoralLight.copy(alpha = 0.5f),
                borderColor = NamoboColors.GentleCoral.copy(alpha = 0.45f),
                cornerRadius = 22.dp
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(CircleShape).background(NamoboColors.GentleCoral),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            stringResource(R.string.privacy_never_title),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = NamoboColors.Ink
                        )
                        Text(
                            stringResource(R.string.privacy_never_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NamoboColors.InkMuted
                        )
                    }
                }
            }

            if (consent != null) {
                InfoCard(cornerRadius = 16.dp, contentPadding = PaddingValues(14.dp)) {
                    Text(
                        stringResource(R.string.privacy_consent_line, "${consent.parentName} (${consent.relationship})", consent.version),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = NamoboColors.InkMuted
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 12.dp)) {
            Text(
                stringResource(R.string.privacy_delete_warn),
                style = MaterialTheme.typography.bodySmall,
                color = NamoboColors.GentleCoral,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
            TactilePrimaryButton(
                text = stringResource(R.string.privacy_delete_btn),
                containerColor = NamoboColors.GentleCoral,
                onClick = onDeleteAll,
                modifier = Modifier.fillMaxWidth().testTag("privacy_delete_btn")
            )
        }
    }
}

@Composable
fun DemoPanelScreen(
    onFastGap: () -> Unit,
    onSeedData: () -> Unit,
    onAdvance7: () -> Unit,
    onResetClock: () -> Unit,
    onPreviewBreak: () -> Unit,
    onPreviewReadAloud: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TactileBackButton(onClick = onBack, testTag = "demo_back_btn")
            Text(
                stringResource(R.string.demo_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 24.sp,
                color = NamoboColors.Ink
            )
        }
        DemoModeBanner()
        TactilePrimaryButton(text = stringResource(R.string.demo_fast_gap), onClick = onFastGap, modifier = Modifier.fillMaxWidth())
        TactilePrimaryButton(text = stringResource(R.string.demo_seed_data), onClick = onSeedData, modifier = Modifier.fillMaxWidth())
        TactilePrimaryButton(text = stringResource(R.string.demo_advance_7), onClick = onAdvance7, modifier = Modifier.fillMaxWidth())
        TactileOutlinedButton(text = stringResource(R.string.demo_reset_clock), onClick = onResetClock, modifier = Modifier.fillMaxWidth())
        KolamDotDivider()
        TactilePrimaryButton(
            text = stringResource(R.string.demo_open_break),
            containerColor = NamoboColors.SuccessGreen,
            onClick = onPreviewBreak,
            modifier = Modifier.fillMaxWidth()
        )
        if (Features.READING_LAB) {
            TactilePrimaryButton(
                text = stringResource(R.string.demo_open_read),
                containerColor = NamoboColors.StarYellow,
                contentColor = NamoboColors.StarInk,
                onClick = onPreviewReadAloud,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun SessionSummaryScreen(summary: SessionSummary, onDone: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(16.dp))
            TaraMascot(pose = TaraPose.CHEER, size = 112.dp)
            Text(
                stringResource(R.string.summary_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                color = NamoboColors.Ink
            )
            InfoCard(cornerRadius = 22.dp, contentPadding = PaddingValues(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.summary_duration, summary.durationMinutes), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = NamoboColors.Ink)
                    Text(stringResource(R.string.summary_fun, summary.funMinutes), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.InkMuted)
                    Text(stringResource(R.string.summary_learning, summary.learningMinutes), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.SuccessGreen, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.summary_correct, summary.correctAnswers, summary.totalAnswered), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.Ink)
                    StarPill(count = summary.starsEarned, prefix = "+")
                }
            }
        }
        TactilePrimaryButton(
            text = stringResource(R.string.action_done),
            onClick = onDone,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
