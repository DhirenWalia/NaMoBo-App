package com.example.ui.components

import android.content.Context
import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

val KID_AVATARS = listOf(
    "🐻", "🐼", "🦊", "🐰", "🦉", "🐢", "🐘", "🦚",
    "🐬", "🚀", "🌈", "🌻", "🦁", "🦋", "🎨", "⚽"
)

private val AVATAR_TINTS = listOf(
    Color(0xFFF6E2D0), Color(0xFFE7EFFA), Color(0xFFFCE6CF), Color(0xFFFCE8EC),
    Color(0xFFE6F3EC), Color(0xFFDCF2E4), Color(0xFFE7EBF5), Color(0xFFDDF3EC),
    Color(0xFFDCEFF9), Color(0xFFEBE4F8), Color(0xFFFFF1CE), Color(0xFFFFF0C7),
    Color(0xFFFCE4CC), Color(0xFFFFE7A6), Color(0xFFFBE1EE), Color(0xFFE2ECF9)
)

/** Class levels: 0 = Pre-Prep, 1..8 = 1st..8th Class. */
val CLASS_LEVEL_OPTIONS: List<Int> = (0..8).toList()

fun computeAgeFromBirth(birthYear: Int, birthMonth: Int, today: LocalDate = LocalDate.now()): Int {
    if (birthYear <= 0 || birthMonth !in 1..12) return 0
    var years = today.year - birthYear
    if (today.monthValue < birthMonth) years -= 1
    return years.coerceIn(1, 18)
}

@Composable
fun formatClassLabel(classLevel: Int): String {
    return when (classLevel) {
        0 -> stringResource(R.string.class_pre_prep)
        1 -> stringResource(R.string.class_1st)
        2 -> stringResource(R.string.class_2nd)
        3 -> stringResource(R.string.class_3rd)
        4 -> stringResource(R.string.class_4th)
        5 -> stringResource(R.string.class_5th)
        6 -> stringResource(R.string.class_6th)
        7 -> stringResource(R.string.class_7th)
        8 -> stringResource(R.string.class_8th)
        else -> stringResource(R.string.class_pre_prep)
    }
}

/** Calendar dropdown selecting birth Year first (ages 1–18), then Month only. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BirthYearMonthPicker(
    birthYear: Int,
    birthMonth: Int,
    onYearChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentYear = remember { LocalDate.now().year }
    val yearOptions = remember(currentYear) { ((currentYear - 1) downTo (currentYear - 18)).toList() }
    val locale = remember { Locale.getDefault() }
    var yearExpanded by remember { mutableStateOf(false) }
    var monthExpanded by remember { mutableStateOf(false) }

    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(
            expanded = yearExpanded,
            onExpandedChange = { yearExpanded = !yearExpanded },
            modifier = Modifier.weight(1f)
        ) {
            OutlinedTextField(
                value = if (birthYear > 0) birthYear.toString() else "",
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.child_birth_year)) },
                placeholder = { Text(stringResource(R.string.child_select_year)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth().testTag("child_birth_year_dropdown"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NamoboColors.PureWhite,
                    unfocusedContainerColor = NamoboColors.PureWhite,
                    focusedBorderColor = NamoboColors.Teal,
                    unfocusedBorderColor = NamoboColors.CardBorder
                )
            )
            ExposedDropdownMenu(
                expanded = yearExpanded,
                onDismissRequest = { yearExpanded = false }
            ) {
                yearOptions.forEach { yr ->
                    DropdownMenuItem(
                        text = { Text(yr.toString()) },
                        onClick = {
                            onYearChange(yr)
                            yearExpanded = false
                        }
                    )
                }
            }
        }

        ExposedDropdownMenuBox(
            expanded = monthExpanded,
            onExpandedChange = { if (birthYear > 0) monthExpanded = !monthExpanded },
            modifier = Modifier.weight(1f)
        ) {
            val monthName = if (birthMonth in 1..12) {
                Month.of(birthMonth).getDisplayName(TextStyle.FULL, locale)
            } else ""
            OutlinedTextField(
                value = monthName,
                onValueChange = {},
                readOnly = true,
                enabled = birthYear > 0,
                label = { Text(stringResource(R.string.child_birth_month)) },
                placeholder = { Text(stringResource(R.string.child_select_month)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth().testTag("child_birth_month_dropdown"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NamoboColors.PureWhite,
                    unfocusedContainerColor = NamoboColors.PureWhite,
                    disabledContainerColor = NamoboColors.DisabledBg,
                    focusedBorderColor = NamoboColors.Teal,
                    unfocusedBorderColor = NamoboColors.CardBorder
                )
            )
            ExposedDropdownMenu(
                expanded = monthExpanded,
                onDismissRequest = { monthExpanded = false }
            ) {
                (1..12).forEach { m ->
                    val label = Month.of(m).getDisplayName(TextStyle.FULL, locale)
                    DropdownMenuItem(
                        text = { Text(label) },
                        onClick = {
                            onMonthChange(m)
                            monthExpanded = false
                        }
                    )
                }
            }
        }
    }
}

fun localizedContext(base: Context, langCode: String): Context {
    val locale = when {
        langCode.equals("hi", ignoreCase = true) -> Locale("hi", "IN")
        langCode.equals("hinglish", ignoreCase = true) -> Locale.forLanguageTag("hi-Latn")
        else -> Locale("en", "IN")
    }
    val config = Configuration(base.resources.configuration)
    config.setLocale(locale)
    return base.createConfigurationContext(config)
}

@Composable
fun DemoModeBanner(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(NamoboColors.StarYellowLight)
            .border(1.dp, NamoboColors.StarYellow)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.demo_mode_banner),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = NamoboColors.StarInk,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AvatarBadge(
    avatarId: Int,
    size: Dp = 56.dp,
    selected: Boolean = false,
    haldiRing: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val emoji = KID_AVATARS.getOrElse(avatarId) { KID_AVATARS[0] }
    val bg = if (selected || haldiRing) NamoboColors.StarYellow else AVATAR_TINTS.getOrElse(avatarId) { NamoboColors.SurfaceWhite }
    val borderColor = if (selected || haldiRing) NamoboColors.Kajal else NamoboColors.CardBorder
    val borderW = if (selected || haldiRing) 2.5.dp else 1.5.dp
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(size.coerceAtLeast(48.dp))
            .clip(CircleShape)
            .background(bg)
            .border(borderW, borderColor, CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        Text(text = emoji, fontSize = (size.value * 0.48f).sp)
    }
}

/** Parent-only level chip. Always pairs coloured dot + text name, NEVER colour alone. */
@Composable
fun LevelBadge(level: String, modifier: Modifier = Modifier) {
    val color = NamoboColors.forLevel(level)
    val label = when (level.uppercase()) {
        "GREEN" -> stringResource(R.string.level_green)
        "YELLOW" -> stringResource(R.string.level_yellow)
        "ORANGE" -> stringResource(R.string.level_orange)
        "RED" -> stringResource(R.string.level_red)
        else -> level
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(color.copy(alpha = 0.16f))
            .border(1.5.dp, color.copy(alpha = 0.5f), CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = NamoboColors.Ink
        )
    }
}

@Composable
fun StarPill(
    count: Int,
    modifier: Modifier = Modifier,
    prefix: String = "",
    suffix: String = ""
) {
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(NamoboColors.StarYellowLight)
            .border(1.5.dp, NamoboColors.Kajal, CircleShape)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Star,
            contentDescription = null,
            tint = NamoboColors.Marigold,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = "$prefix$count$suffix",
            fontFamily = Baloo2Family,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = NamoboColors.StarInk
        )
    }
}

/** Simple Compose Canvas bar chart with value labels above each bar. */
@Composable
fun SimpleBarChart(
    data: List<Pair<String, Int>>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val maxVal = (data.maxOfOrNull { it.second } ?: 1).coerceAtLeast(10)
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            data.forEach { (_, value) ->
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = NamoboColors.InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            val count = data.size.coerceAtLeast(1)
            val slotW = size.width / count
            val barW = slotW * 0.62f
            drawLine(
                color = NamoboColors.CardBorder,
                start = Offset(0f, size.height - 2f),
                end = Offset(size.width, size.height - 2f),
                strokeWidth = 2f
            )
            data.forEachIndexed { idx, (_, value) ->
                val ratio = (value.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                val barH = (size.height - 12f) * ratio
                val left = idx * slotW + (slotW - barW) / 2f
                val top = size.height - barH - 2f
                drawRoundRect(
                    color = barColor,
                    topLeft = Offset(left, top),
                    size = Size(barW, barH.coerceAtLeast(6f)),
                    cornerRadius = CornerRadius(12f, 12f)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEach { (label, _) ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = NamoboColors.InkMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/** Shared Kolam custom numeric keypad for O7/O8 (create/confirm) and K4 (enter passkey). */
@Composable
fun PasskeyKeypadScreen(
    title: String,
    subtitle: String? = null,
    errorMessage: String? = null,
    lockoutSeconds: Long = 0L,
    minLength: Int = 4,
    maxLength: Int = 6,
    isConfirmStep: Boolean = false,
    showForgot: Boolean = false,
    cancelLabel: String? = null,
    onForgot: (() -> Unit)? = null,
    onCancel: (() -> Unit)? = null,
    onBack: (() -> Unit)? = null,
    onSubmit: (String) -> Unit
) {
    var digits by remember(title) { mutableStateOf("") }
    val locked = lockoutSeconds > 0
    val shakeOffset = remember { Animatable(0f) }

    LaunchedEffect(errorMessage) {
        if (!errorMessage.isNullOrBlank()) {
            repeat(3) {
                shakeOffset.animateTo(10f, tween(45))
                shakeOffset.animateTo(-10f, tween(45))
            }
            shakeOffset.animateTo(0f, tween(45))
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
    ) {
        JaaliPatternBackground(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.36f),
            alpha = 0.16f
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (onBack != null) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                        TactileBackButton(onClick = onBack, testTag = "passkey_back_btn")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(NamoboColors.TealTint)
                        .border(2.5.dp, NamoboColors.Kajal, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = NamoboColors.TealDeep, modifier = Modifier.size(28.dp))
                }
                Text(
                    title,
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center,
                    color = NamoboColors.Ink
                )
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = NamoboColors.InkMuted)
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.offset(x = shakeOffset.value.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(maxLength) { idx ->
                        val filled = idx < digits.length
                        val dotColor = when {
                            filled && isConfirmStep -> NamoboColors.SuccessGreen
                            filled -> NamoboColors.Teal
                            else -> NamoboColors.PureWhite
                        }
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                                .border(2.dp, if (filled) NamoboColors.Kajal else NamoboColors.CardBorder, CircleShape)
                        )
                    }
                }
                if (locked) {
                    Text(
                        text = stringResource(R.string.passkey_locked, lockoutSeconds),
                        style = MaterialTheme.typography.bodyMedium,
                        color = NamoboColors.GentleCoral,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                } else if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NamoboColors.GentleCoral,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 8.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("BACK", "0", "OK")
                )
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        row.forEach { key ->
                            when (key) {
                                "BACK" -> {
                                    KeypadCircleButton(
                                        enabled = !locked && digits.isNotEmpty(),
                                        containerColor = NamoboColors.PureWhite,
                                        testTag = "keypad_back",
                                        onClick = { if (digits.isNotEmpty()) digits = digits.dropLast(1) }
                                    ) {
                                        Icon(
                                            Icons.AutoMirrored.Filled.Backspace,
                                            contentDescription = stringResource(R.string.action_back),
                                            tint = if (!locked && digits.isNotEmpty()) NamoboColors.Ink else NamoboColors.DisabledText
                                        )
                                    }
                                }
                                "OK" -> {
                                    val ready = !locked && digits.length in minLength..maxLength
                                    KeypadCircleButton(
                                        enabled = ready,
                                        containerColor = if (ready) NamoboColors.SuccessGreen else NamoboColors.DisabledBg,
                                        testTag = "keypad_submit",
                                        onClick = {
                                            if (ready) {
                                                val code = digits
                                                digits = ""
                                                onSubmit(code)
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = stringResource(R.string.action_done),
                                            tint = if (ready) Color.White else NamoboColors.DisabledText,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }
                                }
                                else -> {
                                    KeypadCircleButton(
                                        enabled = !locked,
                                        containerColor = NamoboColors.PureWhite,
                                        testTag = "keypad_$key",
                                        onClick = { if (!locked && digits.length < maxLength) digits += key }
                                    ) {
                                        Text(
                                            key,
                                            fontFamily = Baloo2Family,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = NamoboColors.Ink
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = if (showForgot && onForgot != null) Arrangement.SpaceBetween else Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onCancel != null) {
                        TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(
                                text = cancelLabel ?: stringResource(R.string.action_cancel),
                                fontFamily = Baloo2Family,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = NamoboColors.TealDeep
                            )
                        }
                    }
                    if (showForgot && onForgot != null) {
                        TextButton(onClick = onForgot, modifier = Modifier.heightIn(min = 48.dp)) {
                            Text(
                                stringResource(R.string.passkey_forgot),
                                fontFamily = Baloo2Family,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = NamoboColors.Terracotta
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeypadCircleButton(
    enabled: Boolean,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shadow = when {
        !enabled -> 0.dp
        pressed -> 1.dp
        else -> 4.dp
    }
    val shift = if (enabled && pressed) 3.dp else 0.dp
    Box(
        modifier = Modifier
            .size(72.dp)
            .testTag(testTag)
            .then(
                if (enabled) Modifier.clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
                else Modifier
            )
    ) {
        if (enabled && shadow > 0.dp) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .offset(x = shift + shadow, y = shift + shadow)
                    .clip(CircleShape)
                    .background(NamoboColors.Kajal)
            )
        }
        Box(
            modifier = Modifier
                .size(68.dp)
                .offset(x = shift, y = shift)
                .clip(CircleShape)
                .background(if (enabled) containerColor else NamoboColors.DisabledBg)
                .border(2.5.dp, if (enabled) NamoboColors.Kajal else NamoboColors.DisabledBorder, CircleShape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}
