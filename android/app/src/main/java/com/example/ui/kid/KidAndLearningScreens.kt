package com.example.ui.kid

import com.example.Features
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.db.entity.AppRuleEntity
import com.example.data.db.entity.ChildProfileEntity
import com.example.engine.config.ItemKind
import com.example.engine.drawing.TracingScorer
import com.example.engine.drawing.TracingTemplates
import com.example.ui.BreakUiState
import com.example.ui.ReadAloudUiState
import com.example.ui.components.*
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors
import kotlinx.coroutines.delay

/**
 * K1 · Who is using the phone?
 * Terracotta Kolam header + toran, overlapping tactile child cards, Both Together kept when 2+ kids,
 * NO Settings/grown-up buttons, hidden 3-second hold NaMoBo logo door at bottom (ring only).
 */
@Composable
fun KidPickerScreen(
    children: List<ChildProfileEntity>,
    onSelectChild: (String, Boolean) -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
    ) {
        JaaliPatternBackground(
            modifier = Modifier.fillMaxSize(),
            alpha = 0.10f
        )

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                KolamHeader(height = 248.dp, showToran = true) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 56.dp, start = 24.dp, end = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.picker_title),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            color = NamoboColors.PureWhite,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = stringResource(R.string.picker_subtitle),
                            style = MaterialTheme.typography.bodyLarge,
                            color = NamoboColors.PureWhite.copy(alpha = 0.90f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Profile cards overlapping bottom curve of KolamHeader
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 196.dp, start = 20.dp, end = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (children.size <= 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            children.forEach { child ->
                                PickerChildTile(
                                    child = child,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSelectChild(child.id, false) }
                                )
                            }
                        }
                    } else {
                        children.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                pair.forEach { child ->
                                    PickerChildTile(
                                        child = child,
                                        modifier = Modifier.weight(1f),
                                        onClick = { onSelectChild(child.id, false) }
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    if (children.size >= 2) {
                        TactilePrimaryButton(
                            text = stringResource(R.string.picker_both_together),
                            containerColor = NamoboColors.Teal,
                            onClick = { onSelectChild(children.first().id, true) },
                            leading = { Icon(Icons.Default.People, contentDescription = null, tint = Color.White) },
                            modifier = Modifier.fillMaxWidth().testTag("pick_both_kids")
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))
            HiddenParentLogoDoor(
                onUnlocked = onOpenSettings,
                modifier = Modifier.navigationBarsPadding().padding(bottom = 18.dp)
            )
        }
    }
}

@Composable
private fun PickerChildTile(
    child: ChildProfileEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileSurface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        containerColor = NamoboColors.PureWhite,
        borderWidth = 2.5.dp,
        shadowOffset = 4.dp,
        modifier = modifier.testTag("pick_child_${child.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AvatarBadge(child.avatarId, size = 70.dp, haldiRing = true)
            Text(
                text = child.nickname,
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 20.sp,
                color = NamoboColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = formatClassLabel(child.classLevel),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = NamoboColors.InkMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * K2 · Kid Mode Home:
 * - Curved terracotta KolamHeader with toran, avatar, "Hello, <name>!" and StarPill.
 * - Overlapping NEXT STAR BREAK card with hatched progress bar & Tara.
 * - NaMoBo labs (Learning Lab teal & Reading Lab terracotta) — hidden cleanly when toggled off in Settings.
 * - Your apps 4-column grid of real Android icons inside 62dp tactile outlined tiles.
 * - NO Settings button anywhere. Hidden 3s hold NaMoBo logo door at bottom (ring only).
 * - Press Back 4 times quickly to exit Kid Mode to the phone launcher.
 */
@Composable
fun KidHomeScreen(
    child: ChildProfileEntity?,
    totalStars: Int,
    nextBreakMinutes: Int,
    breakProgress: Float,
    apps: List<AppRuleEntity>,
    showMathsLab: Boolean,
    showReadingLab: Boolean,
    onLaunchApp: (String) -> Unit,
    onOpenMathsLab: () -> Unit,
    onOpenReadingLab: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current

    // Back does nothing here. Only a parent can end Kid Mode, from the Parent Hub.
    BackHandler { }

    val realApps = remember(apps) {
        apps.filter {
            (it.rule == "FUN" || it.rule == "LEARNING") &&
                it.packageName != "com.android.vending" &&
                it.packageName != context.packageName
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(NamoboColors.Cream)) {
        JaaliPatternBackground(
            modifier = Modifier.fillMaxSize(),
            alpha = 0.09f
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    KolamHeader(height = 178.dp, showToran = true) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp, start = 20.dp, end = 20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AvatarBadge(child?.avatarId ?: 0, size = 50.dp, haldiRing = true)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.kid_hello),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = NamoboColors.PureWhite.copy(alpha = 0.90f)
                                )
                                Text(
                                    text = "${child?.nickname ?: "Star"}!",
                                    fontFamily = Baloo2Family,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 24.sp,
                                    color = NamoboColors.PureWhite,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            StarPill(count = totalStars)
                        }
                    }

                    // Overlapping NEXT STAR BREAK card
                    if (nextBreakMinutes > 0) {
                        InfoCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 134.dp, start = 20.dp, end = 20.dp),
                            containerColor = NamoboColors.PureWhite,
                            borderColor = NamoboColors.CardBorder,
                            borderWidth = 1.5.dp,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    KolamEyebrow(text = stringResource(R.string.kid_next_break_eyebrow))
                                    Text(
                                        text = if (nextBreakMinutes <= 1) {
                                            stringResource(R.string.kid_break_soon)
                                        } else {
                                            stringResource(R.string.kid_break_in_mins, nextBreakMinutes)
                                        },
                                        fontFamily = Baloo2Family,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 21.sp,
                                        color = NamoboColors.Ink
                                    )
                                    HatchedProgressBar(progress = breakProgress, modifier = Modifier.fillMaxWidth())
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.AutoAwesome,
                                            contentDescription = null,
                                            tint = NamoboColors.Teal,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.kid_play_lab_hint),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = NamoboColors.InkMuted
                                        )
                                    }
                                }
                                TaraMascot(pose = TaraPose.HAPPY, size = 72.dp)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // NaMoBo labs section (only shown if at least one lab toggle is ON)
                    if (showMathsLab || showReadingLab) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderWithDots(title = stringResource(R.string.kid_labs_section))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(IntrinsicSize.Max),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (showMathsLab) {
                                    LabCardTile(
                                        title = stringResource(R.string.tile_learning_lab),
                                        subtitle = stringResource(R.string.kid_learning_lab_sub),
                                        backgroundColor = NamoboColors.Teal,
                                        icon = Icons.Default.AutoAwesome,
                                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("kid_learning_lab_tile"),
                                        onClick = onOpenMathsLab
                                    )
                                }
                                if (showReadingLab) {
                                    LabCardTile(
                                        title = stringResource(R.string.tile_reading_lab),
                                        subtitle = stringResource(R.string.kid_reading_lab_sub),
                                        backgroundColor = NamoboColors.Terracotta,
                                        icon = Icons.AutoMirrored.Filled.MenuBook,
                                        modifier = Modifier.weight(1f).fillMaxHeight().testTag("kid_reading_lab_tile"),
                                        onClick = onOpenReadingLab
                                    )
                                }
                            }
                        }
                    }

                    // Your apps 4-column grid
                    if (realApps.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeaderWithDots(title = stringResource(R.string.kid_your_apps_section))
                            realApps.chunked(4).forEach { rowApps ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowApps.forEach { app ->
                                        val bitmap: Bitmap? = remember(app.packageName) {
                                            runCatching {
                                                context.packageManager.getApplicationIcon(app.packageName).toBitmap(192, 192)
                                            }.getOrNull()
                                        }
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(16.dp))
                                                .clickable { onLaunchApp(app.packageName) }
                                                .padding(vertical = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            TactileSurface(
                                                onClick = { onLaunchApp(app.packageName) },
                                                shape = RoundedCornerShape(17.dp),
                                                containerColor = NamoboColors.PureWhite,
                                                borderColor = NamoboColors.CardBorder,
                                                borderWidth = 1.dp,
                                                shadowOffset = 2.dp,
                                                shadowColor = NamoboColors.Kajal.copy(alpha = 0.14f),
                                                modifier = Modifier.size(64.dp)
                                            ) {
                                                if (bitmap != null) {
                                                    Image(
                                                        bitmap = bitmap.asImageBitmap(),
                                                        contentDescription = app.label,
                                                        modifier = Modifier
                                                            .size(52.dp)
                                                            .clip(RoundedCornerShape(12.dp))
                                                    )
                                                } else {
                                                    Text(
                                                        text = app.label.take(1).uppercase(),
                                                        fontFamily = Baloo2Family,
                                                        fontSize = 24.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = NamoboColors.TealDeep
                                                    )
                                                }
                                            }
                                            Text(
                                                text = app.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NamoboColors.Ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                    repeat(4 - rowApps.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }

            // Hidden 3-second hold parent door (ring only!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                HiddenParentLogoDoor(onUnlocked = onOpenSettings)
            }
        }
    }
}

@Composable
private fun SectionHeaderWithDots(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = title,
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = NamoboColors.Ink
        )
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(4) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(NamoboColors.Terracotta.copy(alpha = 0.7f))
                )
            }
        }
    }
}

@Composable
private fun LabCardTile(
    title: String,
    subtitle: String,
    backgroundColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    TactileSurface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        containerColor = backgroundColor,
        borderColor = NamoboColors.Kajal.copy(alpha = 0.45f),
        borderWidth = 1.5.dp,
        shadowOffset = 3.dp,
        shadowColor = NamoboColors.Kajal.copy(alpha = 0.22f),
        contentAlignment = Alignment.TopStart,
        modifier = modifier.heightIn(min = 136.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            backgroundColor,
                            backgroundColor.copy(
                                red = (backgroundColor.red * 0.84f).coerceIn(0f, 1f),
                                green = (backgroundColor.green * 0.84f).coerceIn(0f, 1f),
                                blue = (backgroundColor.blue * 0.84f).coerceIn(0f, 1f)
                            )
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawKolamMotif(
                    center = Offset(size.width * 0.90f, size.height * 0.18f),
                    radius = size.minDimension * 0.44f,
                    color = Color.White.copy(alpha = 0.17f),
                    accentColor = NamoboColors.StarYellowLight.copy(alpha = 0.30f),
                    strokeScale = 0.95f
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.minDimension * 0.22f,
                    center = Offset(size.width * 0.96f, size.height * 0.94f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                )
            }
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                }
                Text(
                    text = title,
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.90f),
                    maxLines = 2
                )
            }
        }
    }
}

/** Compact Easy / Medium / Hard pill badge with crisp outline. */
@Composable
private fun DifficultyBadge(difficulty: Int, modifier: Modifier = Modifier) {
    val (labelRes, bgColor, fgColor) = when {
        difficulty <= 2 -> Triple(R.string.diff_easy, NamoboColors.TealTint, NamoboColors.TealDeep)
        difficulty == 3 -> Triple(R.string.diff_medium, NamoboColors.StarYellowLight, NamoboColors.StarInk)
        else -> Triple(R.string.diff_hard, NamoboColors.GentleCoralLight, NamoboColors.GentleCoral)
    }
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(bgColor)
            .border(1.5.dp, fgColor.copy(alpha = 0.45f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp)
            .testTag("difficulty_badge")
    ) {
        Text(
            text = stringResource(labelRes),
            fontFamily = Baloo2Family,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = fgColor
        )
    }
}

private data class DrawStroke(
    val color: Color,
    val points: List<Offset>
)

private val SKETCH_PALETTE: List<Pair<String, Color>> = listOf(
    "Black" to Color(0xFF2B1A10),
    "Red" to Color(0xFFC2412D),
    "Blue" to Color(0xFF2F4A9E),
    "Green" to Color(0xFF2E8B57),
    "Yellow" to Color(0xFFFFC531)
)

/** Subject selector dropdown pill matching L1/L2 (checkmark on active subject). */
@Composable
private fun SubjectSelectorChip(
    state: BreakUiState,
    subjectLabel: String,
    onSubjectFilterChange: (String?) -> Unit
) {
    var subjectMenuOpen by remember { mutableStateOf(false) }
    Box {
        TactilePillChip(
            label = if (state.subjectFilter == null) "${stringResource(R.string.subject_random)} · $subjectLabel" else subjectLabel,
            onClick = { subjectMenuOpen = true },
            trailing = {
                Icon(
                    imageVector = if (subjectMenuOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = null,
                    tint = NamoboColors.Ink,
                    modifier = Modifier.size(18.dp)
                )
            },
            modifier = Modifier.testTag("learning_subject_chip")
        )
        DropdownMenu(
            expanded = subjectMenuOpen,
            onDismissRequest = { subjectMenuOpen = false },
            containerColor = NamoboColors.PureWhite,
            shape = RoundedCornerShape(18.dp)
        ) {
            val options = buildList {
                add(null to R.string.subject_random)
                add("MATHS" to R.string.subj_maths)
                add("ENGLISH" to R.string.subj_english)
                if (Features.HINDI) add("HINDI" to R.string.subj_hindi)
                add("EVS" to R.string.subj_evs)
                if (state.classLevel <= 3) {
                    add("DRAWING" to R.string.subj_drawing)
                }
            }
            options.forEach { (code, res) ->
                val selected = state.subjectFilter == code
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) NamoboColors.TealTint else Color.Transparent)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(res),
                                fontFamily = Baloo2Family,
                                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                color = if (selected) NamoboColors.TealDeep else NamoboColors.Ink
                            )
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(18.dp))
                            }
                        }
                    },
                    onClick = {
                        subjectMenuOpen = false
                        onSubjectFilterChange(code)
                    }
                )
            }
        }
    }
}

/**
 * Kolam-themed Interactive 5-color Guided Tracing Sketch Pad (Pre-Prep to Class 3).
 * Preserves offline TracingScorer & 40 guided templates untouched.
 */
@Composable
private fun DrawingSketchPad(
    itemKey: String,
    prompt: String,
    answerKey: String,
    difficulty: Int,
    isLandscape: Boolean,
    isPractice: Boolean,
    subjectChip: @Composable () -> Unit,
    onSpeakPrompt: () -> Unit,
    onDone: (accuracyPercent: Int, stars: Int) -> Unit,
    onCloseBack: () -> Unit
) {
    var selectedColor by remember(itemKey) { mutableStateOf(SKETCH_PALETTE.first().second) }
    val strokes = remember(itemKey) { mutableStateListOf<DrawStroke>() }
    var activePoints by remember(itemKey) { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember(itemKey) { mutableStateOf(IntSize.Zero) }
    val template = remember(answerKey) { TracingTemplates.forAnswer(answerKey) }
    val canvasCd = stringResource(R.string.draw_canvas_cd)

    val computeScore: () -> com.example.engine.drawing.TracingScore = {
        TracingScorer.score(
            template = template,
            userStrokes = strokes.map { s -> s.points.map { p -> p.x to p.y } },
            canvasWidth = canvasSize.width.toFloat(),
            canvasHeight = canvasSize.height.toFloat()
        )
    }

    val liveScore = remember(itemKey, strokes.size, canvasSize) {
        if (strokes.isEmpty() || canvasSize.width <= 1 || canvasSize.height <= 1) null else computeScore()
    }

    val guideDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(18f, 14f), 0f) }

    val tracingPill: @Composable () -> Unit = {
        val sc = liveScore
        val (bg, fg, label) = if (sc == null || !sc.hasDrawing) {
            Triple(NamoboColors.TealTint, NamoboColors.TealDeep, stringResource(R.string.draw_trace_hint))
        } else {
            val pct = sc.accuracyPercent
            val colors = when {
                pct >= 90 -> NamoboColors.SuccessGreenLight to NamoboColors.SuccessGreen
                pct >= 75 -> NamoboColors.TealTint to NamoboColors.TealDeep
                pct >= 55 -> NamoboColors.StarYellowLight to NamoboColors.StarInk
                else -> NamoboColors.GentleCoralLight to NamoboColors.GentleCoral
            }
            Triple(
                colors.first,
                colors.second,
                "★".repeat(sc.stars.coerceIn(1, 5)) + "☆".repeat((5 - sc.stars).coerceIn(0, 4))
            )
        }
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(bg)
                .border(1.25.dp, fg.copy(alpha = 0.45f), CircleShape)
                .padding(horizontal = 10.dp, vertical = 4.dp)
                .testTag("tracing_score_pill")
        ) {
            Text(text = label, fontFamily = Baloo2Family, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1)
        }
    }

    val canvasCard: @Composable (Modifier) -> Unit = { mod ->
        Box(
            modifier = mod
                .clip(RoundedCornerShape(24.dp))
                .background(NamoboColors.PureWhite)
                .border(1.5.dp, NamoboColors.Kajal.copy(alpha = 0.50f), RoundedCornerShape(24.dp))
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { canvasSize = it }
                    .semantics { contentDescription = canvasCd }
                    .testTag("drawing_canvas")
                    .pointerInput(selectedColor, itemKey) {
                        detectTapGestures { pos ->
                            strokes.add(DrawStroke(selectedColor, listOf(pos, pos)))
                        }
                    }
                    .pointerInput(selectedColor, itemKey) {
                        detectDragGestures(
                            onDragStart = { start -> activePoints = listOf(start) },
                            onDrag = { change, _ ->
                                change.consume()
                                activePoints = activePoints + change.position
                            },
                            onDragEnd = {
                                if (activePoints.isNotEmpty()) strokes.add(DrawStroke(selectedColor, activePoints))
                                activePoints = emptyList()
                            },
                            onDragCancel = { activePoints = emptyList() }
                        )
                    }
            ) {
                // Warm Kolam dot-grid paper
                val step = 34f
                val dotColor = NamoboColors.CardBorder
                var gx = step * 0.5f
                while (gx < size.width) {
                    var gy = step * 0.5f
                    while (gy < size.height) {
                        drawCircle(color = dotColor, radius = 2.4f, center = Offset(gx, gy))
                        gy += step
                    }
                    gx += step
                }

                // Faint dashed guide outline
                val guideStroke = Stroke(width = 10f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = guideDashEffect)
                val guideColor = NamoboColors.Terracotta.copy(alpha = 0.35f)
                template.strokes.forEach { tStroke ->
                    if (tStroke.size >= 2) {
                        val path = Path().apply {
                            val (sx, sy) = TracingScorer.toCanvasCoords(tStroke.first(), size.width, size.height)
                            moveTo(sx, sy)
                            for (i in 1 until tStroke.size) {
                                val (px, py) = TracingScorer.toCanvasCoords(tStroke[i], size.width, size.height)
                                lineTo(px, py)
                            }
                        }
                        drawPath(path = path, color = guideColor, style = guideStroke)
                    }
                }

                // Start dot cue
                if (strokes.isEmpty() && activePoints.isEmpty()) {
                    val startPt = template.strokes.firstOrNull()?.firstOrNull()
                    if (startPt != null) {
                        val (sx, sy) = TracingScorer.toCanvasCoords(startPt, size.width, size.height)
                        drawCircle(color = NamoboColors.Teal.copy(alpha = 0.22f), radius = 22f, center = Offset(sx, sy))
                        drawCircle(color = NamoboColors.Teal, radius = 10f, center = Offset(sx, sy))
                    }
                }

                // Child's strokes
                val strokeStyle = Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                fun drawPoints(points: List<Offset>, color: Color) {
                    if (points.isEmpty()) return
                    if (points.size == 1 || (points.size == 2 && points[0] == points[1])) {
                        drawCircle(color = color, radius = 7f, center = points[0])
                    } else {
                        val path = Path().apply {
                            moveTo(points.first().x, points.first().y)
                            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
                        }
                        drawPath(path = path, color = color, style = strokeStyle)
                    }
                }
                strokes.forEach { drawPoints(it.points, it.color) }
                drawPoints(activePoints, selectedColor)
            }
        }
    }

    val colorSwatches: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SKETCH_PALETTE.forEach { (colorName, swatch) ->
                val isSelected = selectedColor == swatch
                val cd = stringResource(R.string.draw_color_cd, colorName)
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { selectedColor = swatch }
                        .semantics { contentDescription = cd }
                        .testTag("draw_color_${colorName.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isSelected) 40.dp else 32.dp)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) NamoboColors.Kajal else NamoboColors.Kajal.copy(alpha = 0.55f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = if (swatch == NamoboColors.StarYellow) NamoboColors.Kajal else Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    val toolActions: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TactileOutlinedButton(
                text = stringResource(R.string.draw_undo),
                enabled = strokes.isNotEmpty(),
                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                height = 48.dp,
                leading = { Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null, tint = if (strokes.isNotEmpty()) NamoboColors.Ink else NamoboColors.DisabledText, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f).testTag("draw_undo_btn")
            )
            TactileOutlinedButton(
                text = stringResource(R.string.draw_clear),
                enabled = strokes.isNotEmpty(),
                onClick = { strokes.clear() },
                height = 48.dp,
                leading = { Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = if (strokes.isNotEmpty()) NamoboColors.Ink else NamoboColors.DisabledText, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.weight(1f).testTag("draw_clear_btn")
            )
        }
    }

    val submitTracing: () -> Unit = {
        val result = computeScore()
        val stars = if (result.hasDrawing) result.stars.coerceIn(1, 5) else 1
        onDone(result.accuracyPercent, stars)
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            canvasCard(Modifier.weight(1.35f).fillMaxHeight())
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    subjectChip()
                    DifficultyBadge(difficulty)
                }
                tracingPill()
                Text(prompt, fontFamily = Baloo2Family, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = NamoboColors.Ink, textAlign = TextAlign.Center)
                TactilePillChip(
                    label = stringResource(R.string.break_listen),
                    onClick = onSpeakPrompt,
                    trailing = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(16.dp)) }
                )
                colorSwatches()
                toolActions()
                TactilePrimaryButton(
                    text = stringResource(R.string.draw_done),
                    enabled = strokes.isNotEmpty(),
                    onClick = submitTracing,
                    modifier = Modifier.fillMaxWidth().testTag("draw_done_btn")
                )
                if (isPractice) {
                    TextButton(onClick = onCloseBack, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.action_back), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                subjectChip()
                DifficultyBadge(difficulty)
            }
            Box(modifier = Modifier.fillMaxWidth()) {
                InfoCard(
                    modifier = Modifier.padding(top = 14.dp),
                    containerColor = NamoboColors.PureWhite,
                    borderWidth = 1.5.dp,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(prompt, fontFamily = Baloo2Family, fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = NamoboColors.Ink)
                            tracingPill()
                        }
                        TactilePillChip(
                            label = stringResource(R.string.break_listen),
                            onClick = onSpeakPrompt,
                            trailing = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
                TaraMascot(
                    pose = TaraPose.HAPPY,
                    size = 46.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp)
                )
            }
            canvasCard(Modifier.fillMaxWidth().weight(1f).heightIn(min = 210.dp))
            colorSwatches()
            toolActions()
            TactilePrimaryButton(
                text = stringResource(R.string.draw_done),
                enabled = strokes.isNotEmpty(),
                onClick = submitTracing,
                modifier = Modifier.fillMaxWidth().testTag("draw_done_btn")
            )
            if (isPractice) {
                TextButton(onClick = onCloseBack, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text(stringResource(R.string.action_back), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
                }
            }
        }
    }
}

/**
 * L1–L7 · Learning Lab Popup Quiz, Puzzle & Drawing screen.
 * Short/number options render in a 2×2 grid of 96dp cards; word options render in a vertical list of 62dp cards.
 */
@Composable
fun LearningBreakScreen(
    state: BreakUiState,
    micAllowed: Boolean,
    onSpeakPrompt: () -> Unit,
    onSpeakAnswer: () -> Unit,
    onSelectAnswer: (String) -> Unit,
    onNumberChange: (String) -> Unit,
    onSubjectFilterChange: (String?) -> Unit = {},
    onCompleteDrawing: (accuracyPercent: Int, stars: Int) -> Unit = { _, _ -> },
    onNextPractice: () -> Unit,
    onCloseBack: () -> Unit
) {
    BackHandler { if (state.isPractice || state.finished) onCloseBack() }
    val item = state.item ?: return
    val shakeOffset = remember { Animatable(0f) }
    var lastWrongOption by remember(item.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(state.wrongShakeTrigger) {
        if (state.wrongShakeTrigger > 0) {
            repeat(3) {
                shakeOffset.animateTo(12f, tween(45))
                shakeOffset.animateTo(-12f, tween(45))
            }
            shakeOffset.animateTo(0f, tween(45))
        }
    }

    // Back to the video once Tara has finished talking, or after 7 seconds if something goes wrong with the sound.
    LaunchedEffect(state.finished, state.isPractice, state.revealAnswer, state.reacting) {
        if (state.finished && !state.isPractice && !state.revealAnswer) {
            delay(if (state.reacting) 7000L else 1200L)
            onCloseBack()
        }
    }

    val subjectLabel = when {
        state.subjectFilter == "DRAWING" || item.kind == ItemKind.DRAWING -> stringResource(R.string.subj_drawing)
        (state.subjectFilter ?: item.subject.name) == "MATHS" -> stringResource(R.string.subj_maths)
        (state.subjectFilter ?: item.subject.name) == "ENGLISH" -> stringResource(R.string.subj_english)
        (state.subjectFilter ?: item.subject.name) == "HINDI" -> stringResource(R.string.subj_hindi)
        (state.subjectFilter ?: item.subject.name) == "EVS" -> stringResource(R.string.subj_evs)
        else -> item.subject.name
    }

    Box(modifier = Modifier.fillMaxSize().background(NamoboColors.Cream)) {
        JaaliPatternBackground(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.32f), alpha = 0.14f)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .offset(x = shakeOffset.value.dp)
        ) {
            val isLandscape = maxWidth > maxHeight

            if (state.finished) {
                val nextLabel = if (state.isPractice) stringResource(R.string.break_next_item) else stringResource(R.string.break_back_video)
                if (state.revealAnswer) {
                    // L6 · Good try! Let's learn it
                    val explanationText = item.explanation?.trim().orEmpty()
                    val hintText = item.hint?.trim().orEmpty()
                    val shortTip = when {
                        hintText.isNotBlank() && explanationText.isNotBlank() && !hintText.equals(explanationText, ignoreCase = true) ->
                            if (explanationText.length <= hintText.length && explanationText.length > item.answer.length + 4) {
                                "$explanationText\n$hintText"
                            } else hintText
                        hintText.isNotBlank() -> hintText
                        explanationText.isNotBlank() -> explanationText
                        else -> ""
                    }
                    val revealCard: @Composable () -> Unit = {
                        InfoCard(
                            modifier = Modifier.fillMaxWidth().testTag("break_answer_reveal_card"),
                            containerColor = NamoboColors.PureWhite,
                            borderColor = NamoboColors.CardBorder,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.break_correct_answer_label),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = NamoboColors.InkMuted
                                )
                                Text(
                                    text = item.answer,
                                    fontFamily = Baloo2Family,
                                    fontSize = 36.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = NamoboColors.TealDeep,
                                    textAlign = TextAlign.Center
                                )
                                if (shortTip.isNotBlank()) {
                                    KolamDotDivider()
                                    KolamEyebrow(text = stringResource(R.string.break_remember_tip_label))
                                    Text(
                                        text = shortTip,
                                        fontFamily = Baloo2Family,
                                        fontSize = 18.sp,
                                        lineHeight = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = NamoboColors.Ink,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1.2f).verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TaraMascot(pose = TaraPose.LIGHTBULB, size = 76.dp)
                                Text(state.reaction ?: stringResource(R.string.break_nice_try_title), fontFamily = Baloo2Family, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = NamoboColors.Ink, textAlign = TextAlign.Center)
                                revealCard()
                            }
                            Column(
                                modifier = Modifier.weight(0.8f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                StarPill(count = state.starsEarned, prefix = "+", suffix = " star")
                                TactilePrimaryButton(text = nextLabel, onClick = if (state.isPractice) onNextPractice else onCloseBack, modifier = Modifier.fillMaxWidth().testTag("break_continue_btn"))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                TaraMascot(pose = TaraPose.LIGHTBULB, size = 104.dp)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = state.reaction ?: stringResource(R.string.break_nice_try_title),
                                    fontFamily = Baloo2Family,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 26.sp,
                                    color = NamoboColors.Ink,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(18.dp))
                                revealCard()
                                Spacer(Modifier.height(16.dp))
                                StarPill(count = state.starsEarned, prefix = "+", suffix = if (state.starsEarned == 1) " star" else " stars")
                            }
                            Spacer(Modifier.height(12.dp))
                            TactilePrimaryButton(text = nextLabel, onClick = if (state.isPractice) onNextPractice else onCloseBack, modifier = Modifier.fillMaxWidth().testTag("break_continue_btn"))
                        }
                    }
                } else {
                    // L5 · Great job! Celebration Reward Scene
                    val drawAccuracy = state.drawingAccuracyPercent
                    val drawPraiseRes = when {
                        state.starsEarned >= 5 -> R.string.draw_stars_5
                        state.starsEarned == 4 -> R.string.draw_stars_4
                        state.starsEarned == 3 -> R.string.draw_stars_3
                        state.starsEarned == 2 -> R.string.draw_stars_2
                        else -> R.string.draw_stars_1
                    }
                    if (isLandscape) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RewardScene(modifier = Modifier.weight(1f), height = 210.dp, taraPose = TaraPose.CHEER)
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (drawAccuracy != null) stringResource(drawPraiseRes) else state.reaction ?: stringResource(R.string.break_done_title),
                                    fontFamily = Baloo2Family,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 30.sp,
                                    color = NamoboColors.Ink,
                                    textAlign = TextAlign.Center
                                )
                                if (drawAccuracy != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        repeat(5) { idx ->
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (idx < state.starsEarned) NamoboColors.StarYellow else NamoboColors.CardBorder,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }
                                } else if (state.tryNumber == 1) {
                                    Text(stringResource(R.string.break_first_try_praise), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.InkMuted)
                                }
                                StarPill(count = state.starsEarned, prefix = "+", suffix = if (state.starsEarned == 1) " star" else " stars")
                                Spacer(Modifier.height(6.dp))
                                TactilePrimaryButton(text = nextLabel, onClick = if (state.isPractice) onNextPractice else onCloseBack, modifier = Modifier.fillMaxWidth().testTag("break_continue_btn"))
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(Modifier.height(8.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                RewardScene(height = 240.dp, taraPose = TaraPose.CHEER)
                                Text(
                                    text = if (drawAccuracy != null) stringResource(drawPraiseRes) else state.reaction ?: stringResource(R.string.break_done_title),
                                    fontFamily = Baloo2Family,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 34.sp,
                                    color = NamoboColors.Ink,
                                    textAlign = TextAlign.Center
                                )
                                if (drawAccuracy != null) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        repeat(5) { idx ->
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = if (idx < state.starsEarned) NamoboColors.StarYellow else NamoboColors.CardBorder,
                                                modifier = Modifier.size(34.dp)
                                            )
                                        }
                                    }
                                } else if (state.tryNumber == 1) {
                                    Text(stringResource(R.string.break_first_try_praise), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.InkMuted)
                                }
                                StarPill(count = state.starsEarned, prefix = "+", suffix = if (state.starsEarned == 1) " star" else " stars")
                            }
                            TactilePrimaryButton(text = nextLabel, onClick = if (state.isPractice) onNextPractice else onCloseBack, modifier = Modifier.fillMaxWidth().testTag("break_continue_btn"))
                        }
                    }
                }
            } else if (item.kind == ItemKind.DRAWING) {
                DrawingSketchPad(
                    itemKey = item.id,
                    prompt = item.prompt,
                    answerKey = item.answer,
                    difficulty = item.difficulty,
                    isLandscape = isLandscape,
                    isPractice = state.isPractice,
                    subjectChip = { SubjectSelectorChip(state, subjectLabel, onSubjectFilterChange) },
                    onSpeakPrompt = onSpeakPrompt,
                    onDone = onCompleteDrawing,
                    onCloseBack = onCloseBack
                )
            } else {
                val isShortGrid = item.format.name != "NUMBER" &&
                    item.options.size == 4 &&
                    item.options.all { it.length <= 6 }

                val promptSection: @Composable () -> Unit = {
                    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SubjectSelectorChip(state, subjectLabel, onSubjectFilterChange)
                            DifficultyBadge(item.difficulty)
                        }

                        // Question card with Tara peeking over top-right corner
                        Box(modifier = Modifier.fillMaxWidth()) {
                            InfoCard(
                                modifier = Modifier.padding(top = 24.dp),
                                containerColor = NamoboColors.PureWhite,
                                borderColor = NamoboColors.CardBorder,
                                borderWidth = 1.5.dp,
                                cornerRadius = 22.dp,
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = if (isLandscape) 14.dp else 20.dp)
                            ) {
                                Column(
                                    Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = item.prompt,
                                        fontFamily = Baloo2Family,
                                        fontSize = if (item.format.name == "NUMBER") (if (isLandscape) 26.sp else 32.sp) else (if (isLandscape) 20.sp else 24.sp),
                                        lineHeight = if (isLandscape) 28.sp else 31.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = NamoboColors.Ink,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        TactilePillChip(
                                            label = stringResource(R.string.break_listen),
                                            onClick = onSpeakPrompt,
                                            trailing = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(16.dp)) }
                                        )
                                    }
                                }
                            }
                            TaraMascot(
                                pose = TaraPose.THINK,
                                size = if (isLandscape) 48.dp else 56.dp,
                                modifier = Modifier.align(Alignment.TopEnd).padding(end = 6.dp)
                            )
                        }

                        if (!state.optionsUnlocked) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.break_reading_question),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NamoboColors.TealDeep
                                )
                            }
                        } else if (state.heard != null && state.feedbackText == null) {
                            Text(
                                stringResource(R.string.break_heard, state.heard),
                                fontFamily = Baloo2Family, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep,
                                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().testTag("break_heard")
                            )
                        } else if (state.feedbackText != null) {
                            val fbStr = when (state.feedbackText) {
                                "RAPID" -> stringResource(R.string.break_take_time)
                                "NO_HEAR" -> stringResource(R.string.break_could_not_hear)
                                "SPEECH_NOT_READY" -> stringResource(R.string.break_speech_not_ready)
                                else -> state.reaction ?: stringResource(R.string.break_almost)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(NamoboColors.GentleCoralLight)
                                    .border(1.5.dp, NamoboColors.GentleCoral.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TaraMascot(pose = TaraPose.THINK, size = 34.dp)
                                Text(fbStr, fontFamily = Baloo2Family, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = NamoboColors.GentleCoral)
                            }
                        }
                    }
                }

                val speakButton: @Composable () -> Unit = {
                    if (micAllowed && item.speakable) {
                        val pulse by rememberInfiniteTransition(label = "mic").animateFloat(
                            1f, if (state.listening) 1.25f else 1f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "mic"
                        )
                        TactileSurface(
                            enabled = state.optionsUnlocked,
                            onClick = onSpeakAnswer,
                            shape = CircleShape,
                            containerColor = if (state.listening) NamoboColors.TerracottaTint else NamoboColors.StarYellowLight,
                            borderColor = if (state.listening) NamoboColors.Terracotta else NamoboColors.Kajal.copy(alpha = 0.50f),
                            borderWidth = 1.5.dp,
                            shadowOffset = 2.5.dp,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("break_speak_btn")
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Mic, contentDescription = null,
                                    tint = if (state.listening) NamoboColors.Terracotta else NamoboColors.TealDeep,
                                    modifier = Modifier.size(26.dp).graphicsLayer { scaleX = pulse; scaleY = pulse }
                                )
                                Text(
                                    stringResource(if (state.listening) R.string.break_listening else R.string.break_speak),
                                    fontFamily = Baloo2Family, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                                    color = if (state.optionsUnlocked) NamoboColors.Ink else NamoboColors.DisabledText
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                val answerSection: @Composable () -> Unit = {
                    if (item.format.name == "NUMBER") {
                        val keyHeight = if (isLandscape) 48.dp else 56.dp
                        val keyWidth = if (isLandscape) 78.dp else 92.dp
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = state.numberInput.ifEmpty { "—" },
                                fontFamily = Baloo2Family,
                                fontSize = if (isLandscape) 28.sp else 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = NamoboColors.TealDeep
                            )
                            listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("⌫", "0", "✓")).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    row.forEach { key ->
                                        TactileSurface(
                                            enabled = state.optionsUnlocked,
                                            onClick = {
                                                when (key) {
                                                    "⌫" -> onNumberChange(state.numberInput.dropLast(1))
                                                    "✓" -> if (state.numberInput.isNotEmpty()) onSelectAnswer(state.numberInput)
                                                    else -> onNumberChange(state.numberInput + key)
                                                }
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            containerColor = if (key == "✓") NamoboColors.SuccessGreen else NamoboColors.PureWhite,
                                            shadowOffset = 3.dp,
                                            modifier = Modifier.size(width = keyWidth, height = keyHeight)
                                        ) {
                                            Text(
                                                key,
                                                fontFamily = Baloo2Family,
                                                fontSize = if (isLandscape) 20.sp else 24.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = when {
                                                    !state.optionsUnlocked -> NamoboColors.DisabledText
                                                    key == "✓" -> Color.White
                                                    else -> NamoboColors.Ink
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (isShortGrid) {
                        // L3 / L7 · 2×2 grid of 96dp tall cards for short/number options
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            item.options.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    pair.forEach { opt ->
                                        val isWrong = (lastWrongOption == opt || state.heard == opt) && state.feedbackText in setOf("ALMOST", "RAPID")
                                        Box(modifier = Modifier.weight(1f)) {
                                            TactileSurface(
                                                enabled = state.optionsUnlocked,
                                                onClick = {
                                                    if (!opt.trim().equals(item.answer.trim(), ignoreCase = true)) lastWrongOption = opt
                                                    onSelectAnswer(opt)
                                                },
                                                shape = RoundedCornerShape(18.dp),
                                                containerColor = if (isWrong) NamoboColors.GentleCoralLight else NamoboColors.PureWhite,
                                                borderColor = if (isWrong) NamoboColors.GentleCoral else NamoboColors.Kajal.copy(alpha = 0.50f),
                                                borderWidth = 1.5.dp,
                                                shadowOffset = 2.5.dp,
                                                shadowColor = if (isWrong) NamoboColors.GentleCoral.copy(alpha = 0.25f) else NamoboColors.Kajal.copy(alpha = 0.18f),
                                                modifier = Modifier.fillMaxWidth().heightIn(min = if (isLandscape) 72.dp else 86.dp).testTag("break_option_$opt")
                                            ) {
                                                Text(
                                                    text = opt,
                                                    fontFamily = Baloo2Family,
                                                    fontSize = if (isLandscape) 22.sp else 26.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = when {
                                                        !state.optionsUnlocked -> NamoboColors.DisabledText
                                                        isWrong -> NamoboColors.GentleCoral
                                                        else -> NamoboColors.Ink
                                                    },
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                                )
                                            }
                                            if (isWrong) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .padding(top = 6.dp, end = 10.dp)
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(NamoboColors.GentleCoral),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // L1 · Vertical list of 62dp cards for word answers
                        Column(verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp), modifier = Modifier.fillMaxWidth()) {
                            item.options.forEach { opt ->
                                val isWrong = (lastWrongOption == opt || state.heard == opt) && state.feedbackText in setOf("ALMOST", "RAPID")
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    TactileSurface(
                                        enabled = state.optionsUnlocked,
                                        onClick = {
                                            if (!opt.trim().equals(item.answer.trim(), ignoreCase = true)) lastWrongOption = opt
                                            onSelectAnswer(opt)
                                        },
                                        shape = RoundedCornerShape(18.dp),
                                        containerColor = if (isWrong) NamoboColors.GentleCoralLight else NamoboColors.PureWhite,
                                        borderColor = if (isWrong) NamoboColors.GentleCoral else NamoboColors.Kajal.copy(alpha = 0.50f),
                                        borderWidth = 1.5.dp,
                                        shadowOffset = 2.5.dp,
                                        shadowColor = if (isWrong) NamoboColors.GentleCoral.copy(alpha = 0.25f) else NamoboColors.Kajal.copy(alpha = 0.18f),
                                        modifier = Modifier.fillMaxWidth().heightIn(min = if (isLandscape) 54.dp else 64.dp).testTag("break_option_$opt")
                                    ) {
                                        Text(
                                            text = opt,
                                            fontFamily = Baloo2Family,
                                            fontSize = if (isLandscape) 18.sp else 21.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = when {
                                                !state.optionsUnlocked -> NamoboColors.DisabledText
                                                isWrong -> NamoboColors.GentleCoral
                                                else -> NamoboColors.Ink
                                            },
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                        )
                                    }
                                    if (isWrong) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(top = 6.dp, end = 10.dp)
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .background(NamoboColors.GentleCoral),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Close, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1.05f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            promptSection()
                            if (state.isPractice) {
                                Spacer(Modifier.height(6.dp))
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                    TextButton(onClick = onCloseBack, modifier = Modifier.heightIn(min = 48.dp)) {
                                        Text(stringResource(R.string.action_back), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
                                    }
                                }
                            }
                        }
                        Column(
                            modifier = Modifier.weight(0.95f).fillMaxHeight().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            speakButton()
                            answerSection()
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        promptSection()
                        Spacer(Modifier.height(16.dp))
                        speakButton()
                        answerSection()
                        if (state.isPractice) {
                            TextButton(onClick = onCloseBack, modifier = Modifier.heightIn(min = 48.dp).padding(top = 6.dp)) {
                                Text(stringResource(R.string.action_back), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * R1–R4 · Reading Lab screen — Kolam theme, Tara mascot, animated sound waveform,
 * highlighted misread word buttons with dotted underline & speaker chips, golden stars & Continue.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadAloudScreen(
    state: ReadAloudUiState,
    onListenModel: () -> Unit,
    onRecord: () -> Unit,
    onSpeakTip: (String) -> Unit,
    onSwitchLanguage: (String) -> Unit = {},
    onRequestMic: () -> Unit = {},
    onSkip: () -> Unit = {},
    onNext: () -> Unit
) {
    val item = state.item ?: return
    var langMenuOpen by remember { mutableStateOf(false) }
    val activeLang = state.selectedLang.ifBlank { item.lang.code }

    Box(modifier = Modifier.fillMaxSize().background(NamoboColors.Cream)) {
        JaaliPatternBackground(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.30f), alpha = 0.14f)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            val isLandscape = maxWidth > maxHeight

            val topBar: @Composable () -> Unit = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!state.finished) {
                        TextButton(
                            onClick = onSkip,
                            modifier = Modifier.heightIn(min = 48.dp).testTag("ra_skip_btn")
                        ) {
                            Text(
                                text = stringResource(R.string.action_skip),
                                fontFamily = Baloo2Family,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = NamoboColors.InkMuted
                            )
                        }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DifficultyBadge(item.difficulty)
                        Box {
                            TactilePillChip(
                                label = if (activeLang == "hi") "हिं" else "EN",
                                onClick = { langMenuOpen = true },
                                trailing = {
                                    Icon(
                                        imageVector = if (langMenuOpen) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                        contentDescription = stringResource(R.string.settings_language),
                                        tint = NamoboColors.Ink,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                modifier = Modifier.testTag("ra_lang_switch")
                            )
                            DropdownMenu(
                                expanded = langMenuOpen,
                                onDismissRequest = { langMenuOpen = false },
                                containerColor = NamoboColors.PureWhite,
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                listOf("en" to R.string.lang_english, "hi" to R.string.lang_hindi).forEach { (code, res) ->
                                    val selected = activeLang == code
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) NamoboColors.TealTint else Color.Transparent)
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    stringResource(res),
                                                    fontFamily = Baloo2Family,
                                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold,
                                                    color = if (selected) NamoboColors.TealDeep else NamoboColors.Ink
                                                )
                                                if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(16.dp))
                                            }
                                        },
                                        onClick = {
                                            langMenuOpen = false
                                            if (activeLang != code) onSwitchLanguage(code)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val passageSection: @Composable (Modifier) -> Unit = { mod ->
                val fontSize = if (isLandscape) 24.sp else 30.sp
                val lineHeight = if (isLandscape) 34.sp else 42.sp
                Column(
                    modifier = mod.verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    if (!state.finished) {
                        TaraMascot(
                            pose = if (state.listening) TaraPose.THINK else TaraPose.HAPPY,
                            size = if (isLandscape) 72.dp else 94.dp
                        )
                        Spacer(Modifier.height(14.dp))
                    }
                    InfoCard(
                        modifier = Modifier.fillMaxWidth(),
                        containerColor = NamoboColors.PureWhite,
                        borderColor = NamoboColors.CardBorder,
                        cornerRadius = 24.dp,
                        contentPadding = PaddingValues(if (isLandscape) 18.dp else 24.dp)
                    ) {
                        val feedback = state.score?.feedback
                        if (feedback != null && feedback.isNotEmpty()) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                feedback.forEach { wf ->
                                    val isWrong = !wf.matched
                                    Column(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isWrong) NamoboColors.TerracottaTint else Color.Transparent)
                                            .then(if (isWrong) Modifier.clickable { onSpeakTip(wf.word) } else Modifier)
                                            .padding(horizontal = if (isWrong) 8.dp else 2.dp, vertical = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = wf.word,
                                            fontFamily = Baloo2Family,
                                            fontSize = fontSize,
                                            lineHeight = lineHeight,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isWrong) NamoboColors.Terracotta else NamoboColors.Ink
                                        )
                                        if (isWrong) {
                                            Canvas(modifier = Modifier.fillMaxWidth().height(3.dp)) {
                                                drawLine(
                                                    color = NamoboColors.Terracotta,
                                                    start = Offset.Zero,
                                                    end = Offset(size.width, 0f),
                                                    strokeWidth = 3f,
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = item.text.orEmpty(),
                                fontFamily = Baloo2Family,
                                fontSize = fontSize,
                                lineHeight = lineHeight,
                                fontWeight = FontWeight.ExtraBold,
                                color = NamoboColors.Ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    if (state.listening) {
                        SoundLevelBars()
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(NamoboColors.GentleCoral))
                            Text(
                                text = stringResource(R.string.break_listening),
                                fontFamily = Baloo2Family,
                                fontWeight = FontWeight.Bold,
                                color = NamoboColors.Ink
                            )
                        }
                        if (state.partialText.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = state.partialText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = NamoboColors.TealDeep,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (state.processing) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.5.dp, color = NamoboColors.Teal)
                            Text(
                                text = stringResource(R.string.ra_checking),
                                fontFamily = Baloo2Family,
                                fontWeight = FontWeight.Bold,
                                color = NamoboColors.TealDeep
                            )
                        }
                    } else if (state.feedbackCode.isNotEmpty() && !state.listening) {
                        val msg = when (state.feedbackCode) {
                            "WONDERFUL" -> stringResource(R.string.ra_wonderful)
                            "GOOD" -> stringResource(R.string.ra_good_try)
                            "KEEP_GOING" -> stringResource(R.string.ra_keep_going)
                            "NEED_HELP" -> stringResource(R.string.ra_help_title)
                            "NEED_MIC" -> stringResource(R.string.ra_need_mic)
                            "NO_HEAR" -> stringResource(R.string.break_could_not_hear)
                            else -> stringResource(R.string.ra_listen_again)
                        }
                        Text(
                            text = msg,
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = NamoboColors.TealDeep,
                            textAlign = TextAlign.Center
                        )
                        if (state.feedbackCode == "NEED_MIC") {
                            Spacer(Modifier.height(10.dp))
                            TactilePrimaryButton(
                                text = stringResource(R.string.ra_allow_mic),
                                onClick = onRequestMic,
                                height = 50.dp,
                                leading = { Icon(Icons.Default.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                            )
                        }
                    }

                    val tipWords = if (state.score != null) {
                        state.score.missedWords.take(3)
                    } else {
                        state.helpWords.take(4)
                    }
                    if (tipWords.isNotEmpty() && !state.processing && !state.listening && state.feedbackCode != "NEED_MIC") {
                        Spacer(Modifier.height(10.dp))
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            tipWords.forEach { word ->
                                TactilePillChip(
                                    label = word,
                                    onClick = { onSpeakTip(word) },
                                    trailing = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(15.dp)) }
                                )
                            }
                        }
                    }
                }
            }

            val controlsSection: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (state.finished) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(state.starsEarned.coerceIn(1, 5)) {
                                Icon(
                                    Icons.Default.Star,
                                    contentDescription = null,
                                    tint = NamoboColors.StarYellow,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        StarPill(count = state.starsEarned, prefix = "+", suffix = if (state.starsEarned == 1) " star" else " stars")
                        TactilePrimaryButton(
                            text = stringResource(R.string.ra_continue),
                            onClick = onNext,
                            modifier = Modifier.fillMaxWidth().testTag("ra_continue_btn")
                        )
                    } else {
                        val readLabel = when {
                            state.processing -> stringResource(R.string.ra_checking)
                            state.listening -> stringResource(R.string.ra_stop_check)
                            else -> stringResource(R.string.ra_your_turn)
                        }
                        val readColor = if (state.listening) NamoboColors.Terracotta else NamoboColors.Teal
                        val readIcon = if (state.listening) Icons.Default.Stop else Icons.Default.Mic
                        if (isLandscape) {
                            TactilePrimaryButton(
                                text = readLabel,
                                enabled = !state.processing,
                                containerColor = readColor,
                                onClick = onRecord,
                                leading = { Icon(readIcon, contentDescription = null, tint = if (!state.processing) Color.White else NamoboColors.DisabledText) },
                                modifier = Modifier.fillMaxWidth().testTag("ra_read_btn")
                            )
                            TactileOutlinedButton(
                                text = stringResource(R.string.ra_listen_first),
                                enabled = !state.processing && !state.listening,
                                onClick = onListenModel,
                                leading = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = if (!state.processing && !state.listening) NamoboColors.Ink else NamoboColors.DisabledText) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                TactileOutlinedButton(
                                    text = stringResource(R.string.ra_listen_first),
                                    enabled = !state.processing && !state.listening,
                                    onClick = onListenModel,
                                    height = 58.dp,
                                    leading = { Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = if (!state.processing && !state.listening) NamoboColors.Ink else NamoboColors.DisabledText) },
                                    modifier = Modifier.weight(1f)
                                )
                                TactilePrimaryButton(
                                    text = readLabel,
                                    enabled = !state.processing,
                                    containerColor = readColor,
                                    onClick = onRecord,
                                    height = 58.dp,
                                    leading = { Icon(readIcon, contentDescription = null, tint = if (!state.processing) Color.White else NamoboColors.DisabledText) },
                                    modifier = Modifier.weight(1f).testTag("ra_read_btn")
                                )
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                topBar()
                Spacer(Modifier.height(6.dp))
                if (isLandscape) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        passageSection(Modifier.weight(1.2f).fillMaxHeight())
                        controlsSection(Modifier.weight(0.8f).fillMaxHeight())
                    }
                } else {
                    passageSection(Modifier.fillMaxWidth().weight(1f))
                    Spacer(Modifier.height(12.dp))
                    controlsSection(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
