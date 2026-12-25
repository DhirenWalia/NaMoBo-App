package com.example.ui.onboarding

import com.example.Features
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.repo.NamoboRepository
import com.example.ui.PendingChildDraft
import com.example.ui.components.*
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors

/** O1 · Choose language (हिन्दी / English / Hinglish) with toran, jaali & Kolam Loop mark. */
@Composable
fun LanguageScreen(onSelect: (String) -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
    ) {
        JaaliPatternBackground(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.46f),
            alpha = 0.17f
        )
        MarigoldToran(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(Modifier.height(16.dp))
            KolamLoopIcon(size = 86.dp, cornerRadius = 22.dp)
            Spacer(Modifier.height(12.dp))
            Text(
                text = "NaMoBo",
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 36.sp,
                color = NamoboColors.TealDeep
            )
            Spacer(Modifier.height(22.dp))
            Text(
                text = stringResource(R.string.lang_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                color = NamoboColors.Ink,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.lang_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = NamoboColors.InkMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(24.dp))

            LanguageChoiceCard(
                title = stringResource(R.string.lang_hindi),
                sample = stringResource(R.string.lang_sample_hi),
                testTag = "lang_hindi_btn",
                onClick = { onSelect("hi") }
            )
            Spacer(Modifier.height(12.dp))
            LanguageChoiceCard(
                title = stringResource(R.string.lang_english),
                sample = stringResource(R.string.lang_sample_en),
                testTag = "lang_english_btn",
                onClick = { onSelect("en") }
            )
            Spacer(Modifier.height(12.dp))
            LanguageChoiceCard(
                title = stringResource(R.string.lang_hinglish),
                sample = stringResource(R.string.lang_sample_hinglish),
                testTag = "lang_hinglish_btn",
                onClick = { onSelect("hinglish") }
            )
        }
    }
}

@Composable
private fun LanguageChoiceCard(
    title: String,
    sample: String,
    testTag: String,
    onClick: () -> Unit
) {
    TactileSurface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        containerColor = NamoboColors.PureWhite,
        borderWidth = 2.5.dp,
        shadowOffset = 4.dp,
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier.fillMaxWidth().testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    color = NamoboColors.Ink
                )
                Text(
                    text = sample,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NamoboColors.InkMuted
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = NamoboColors.InkMuted
            )
        }
    }
}

/** O2–O4 · Three intro cards with Tara illustrations, step pills, and Skip. */
@Composable
fun WelcomeScreen(onDone: () -> Unit, onBack: () -> Unit = {}) {
    var page by remember { mutableIntStateOf(0) }
    val handleBack: () -> Unit = {
        if (page > 0) page-- else onBack()
    }
    BackHandler { handleBack() }

    val cards = listOf(
        Triple(TaraPose.LIGHTBULB, R.string.welcome_card1_title, R.string.welcome_card1_body),
        Triple(TaraPose.HAPPY, R.string.welcome_card2_title, R.string.welcome_card2_body),
        Triple(TaraPose.CHEER, R.string.welcome_card3_title, R.string.welcome_card3_body)
    )
    val (pose, titleRes, bodyRes) = cards[page]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top bar: back + Skip (on first two cards)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TactileBackButton(onClick = handleBack, testTag = "welcome_back_btn")
            if (page < 2) {
                TextButton(
                    onClick = onDone,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.action_skip),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = NamoboColors.InkMuted
                    )
                }
            } else {
                Spacer(Modifier.width(48.dp))
            }
        }

        // Fixed top-anchored illustration slot so images NEVER jump up or down between pages
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(22.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            ) {
                RewardScene(
                    modifier = Modifier.fillMaxSize(),
                    height = 240.dp,
                    taraPose = pose
                )
                // Identical tactile circular badge anchored at the exact same spot on all 3 pages
                val (badgeBg, badgeTint, badgeIcon) = when (page) {
                    0 -> Triple(NamoboColors.PureWhite, NamoboColors.TealDeep, Icons.Default.Quiz)
                    1 -> Triple(NamoboColors.Teal, NamoboColors.PureWhite, Icons.Default.Lock)
                    else -> Triple(NamoboColors.Terracotta, NamoboColors.PureWhite, Icons.Default.Favorite)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 14.dp)
                        .size(58.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .offset(x = 3.dp, y = 3.dp)
                            .clip(CircleShape)
                            .background(NamoboColors.Kajal)
                    )
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(badgeBg)
                            .border(2.5.dp, NamoboColors.Kajal, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = badgeIcon,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(28.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 132.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(titleRes),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 27.sp,
                        lineHeight = 33.sp,
                        textAlign = TextAlign.Center,
                        color = NamoboColors.Ink
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = stringResource(bodyRes),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = NamoboColors.InkMuted,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (idx == page) 26.dp else 8.dp)
                            .clip(CircleShape)
                            .background(if (idx == page) NamoboColors.Terracotta else NamoboColors.CardBorder)
                    )
                }
            }
            TactilePrimaryButton(
                text = if (page < 2) stringResource(R.string.action_continue) else stringResource(R.string.welcome_get_started),
                onClick = { if (page < 2) page++ else onDone() },
                modifier = Modifier.fillMaxWidth().testTag("welcome_next_btn")
            )
        }
    }
}

/** O5 · Family code with jaali header, key-icon field, Continue & demo link. */
@Composable
fun FamilyCodeScreen(onSubmit: (String, Boolean) -> Unit, onBack: () -> Unit = {}) {
    var code by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }
    val regex = remember { Regex("^\\d{4}$") }

    BackHandler { onBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
    ) {
        JaaliPatternBackground(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.32f), alpha = 0.16f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                TactileBackButton(onClick = onBack, testTag = "family_code_back_btn")
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.code_title),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    color = NamoboColors.Ink
                )
                Text(
                    stringResource(R.string.code_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = NamoboColors.InkMuted
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = code,
                    onValueChange = { v ->
                        code = v.filter { it.isDigit() }.take(4)
                        showError = false
                    },
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = NamoboColors.TealDeep) },
                    placeholder = { Text(stringResource(R.string.code_label), color = NamoboColors.Placeholder) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = showError,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("family_code_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NamoboColors.PureWhite,
                        unfocusedContainerColor = NamoboColors.PureWhite,
                        focusedBorderColor = NamoboColors.Teal,
                        unfocusedBorderColor = NamoboColors.CardBorder,
                        focusedTextColor = NamoboColors.Ink,
                        unfocusedTextColor = NamoboColors.Ink
                    )
                )
                if (showError) {
                    Text(stringResource(R.string.code_error), color = NamoboColors.GentleCoral, fontWeight = FontWeight.Bold)
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                TactilePrimaryButton(
                    text = stringResource(R.string.action_continue),
                    onClick = {
                        val trimmed = code.trim()
                        if (regex.matches(trimmed)) onSubmit(trimmed, false) else showError = true
                    },
                    modifier = Modifier.fillMaxWidth().testTag("family_code_continue")
                )
                TextButton(
                    onClick = { onSubmit("0000", true) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("use_demo_mode_btn")
                ) {
                    Text(
                        stringResource(R.string.code_use_demo),
                        fontFamily = Baloo2Family,
                        fontWeight = FontWeight.Bold,
                        color = NamoboColors.TealDeep
                    )
                }
            }
        }
    }
}

/** O6 · Welcome and consent split into 3 clean sections + side-by-side parent/relationship + pinned button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConsentScreen(onAgree: (String, String) -> Unit, onBack: () -> Unit = {}) {
    var name by remember { mutableStateOf("") }
    val relOptions = listOf(
        "Mother" to stringResource(R.string.rel_mother),
        "Father" to stringResource(R.string.rel_father),
        "Guardian" to stringResource(R.string.rel_guardian),
        "Other" to stringResource(R.string.rel_other)
    )
    var relExpanded by remember { mutableStateOf(false) }
    var selectedRelKey by remember { mutableStateOf("Mother") }
    var customRel by remember { mutableStateOf("") }
    var c1 by remember { mutableStateOf(false) }
    var c2 by remember { mutableStateOf(false) }

    BackHandler { onBack() }

    val resolvedRel = if (selectedRelKey == "Other") customRel.trim() else selectedRelKey
    val ready = c1 && c2 && name.isNotBlank() && resolvedRel.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileBackButton(onClick = onBack, testTag = "consent_back_btn")
            Text(
                text = stringResource(R.string.consent_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 25.sp,
                color = NamoboColors.Ink
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            InfoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = stringResource(R.string.consent_body),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = NamoboColors.Ink
                )
                Spacer(Modifier.height(12.dp))
                ConsentSectionRow(
                    icon = Icons.Default.Check,
                    iconBg = NamoboColors.SuccessGreenLight,
                    iconTint = NamoboColors.SuccessGreen,
                    title = stringResource(R.string.consent_sec_record_title),
                    body = stringResource(R.string.consent_sec_record_body)
                )
                Spacer(Modifier.height(10.dp))
                ConsentSectionRow(
                    icon = Icons.Default.Close,
                    iconBg = NamoboColors.GentleCoralLight,
                    iconTint = NamoboColors.GentleCoral,
                    title = stringResource(R.string.consent_sec_never_title),
                    body = stringResource(R.string.consent_sec_never_body)
                )
                Spacer(Modifier.height(10.dp))
                ConsentSectionRow(
                    icon = Icons.Default.PhoneAndroid,
                    iconBg = NamoboColors.TealTint,
                    iconTint = NamoboColors.TealDeep,
                    title = stringResource(R.string.consent_sec_where_title),
                    body = stringResource(R.string.consent_sec_where_body)
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { v -> name = v.filter { it.isLetter() || it == ' ' }.take(40) },
                    label = { Text(stringResource(R.string.consent_parent_name)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("consent_name_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NamoboColors.PureWhite,
                        unfocusedContainerColor = NamoboColors.PureWhite,
                        focusedBorderColor = NamoboColors.Teal,
                        unfocusedBorderColor = NamoboColors.CardBorder
                    )
                )
                ExposedDropdownMenuBox(
                    expanded = relExpanded,
                    onExpandedChange = { relExpanded = !relExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    val displayLabel = relOptions.firstOrNull { it.first == selectedRelKey }?.second ?: ""
                    OutlinedTextField(
                        value = displayLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.consent_relationship)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = relExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth().testTag("consent_rel_dropdown"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = NamoboColors.PureWhite,
                            unfocusedContainerColor = NamoboColors.PureWhite,
                            focusedBorderColor = NamoboColors.Teal,
                            unfocusedBorderColor = NamoboColors.CardBorder
                        )
                    )
                    ExposedDropdownMenu(expanded = relExpanded, onDismissRequest = { relExpanded = false }) {
                        relOptions.forEach { (key, label) ->
                            DropdownMenuItem(
                                text = { Text(label) },
                                onClick = {
                                    selectedRelKey = key
                                    relExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (selectedRelKey == "Other") {
                OutlinedTextField(
                    value = customRel,
                    onValueChange = { v -> customRel = v.filter { it.isLetter() || it == ' ' }.take(30) },
                    label = { Text(stringResource(R.string.rel_other_hint)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NamoboColors.PureWhite,
                        unfocusedContainerColor = NamoboColors.PureWhite,
                        focusedBorderColor = NamoboColors.Teal,
                        unfocusedBorderColor = NamoboColors.CardBorder
                    )
                )
            }

            ConsentCheckbox(c1, { c1 = it }, stringResource(R.string.consent_check_2), "consent_cb_1")
            ConsentCheckbox(c2, { c2 = it }, stringResource(R.string.consent_check_3), "consent_cb_2")
            Spacer(Modifier.height(4.dp))
        }
        Spacer(Modifier.height(10.dp))
        TactilePrimaryButton(
            text = stringResource(R.string.consent_agree),
            enabled = ready,
            onClick = { onAgree(name.trim(), resolvedRel) },
            modifier = Modifier.fillMaxWidth().testTag("consent_agree_btn")
        )
    }
}

@Composable
private fun ConsentSectionRow(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    body: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = NamoboColors.Ink)
            Text(body, style = MaterialTheme.typography.bodySmall, color = NamoboColors.InkMuted)
        }
    }
}

@Composable
private fun ConsentCheckbox(checked: Boolean, onToggle: (Boolean) -> Unit, label: String, tag: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NamoboColors.PureWhite)
            .border(1.5.dp, if (checked) NamoboColors.Teal else NamoboColors.CardBorder, RoundedCornerShape(16.dp))
            .clickable { onToggle(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onToggle,
            colors = CheckboxDefaults.colors(checkedColor = NamoboColors.Teal, checkmarkColor = Color.White)
        )
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = NamoboColors.Ink, modifier = Modifier.weight(1f))
    }
}

/** O7 / O8 · Create and Confirm Passkey with tactile circular keypad. */
@Composable
fun CreatePasskeyScreen(onCreated: (String) -> Unit, onBack: () -> Unit = {}) {
    var firstEntry by remember { mutableStateOf<String?>(null) }
    var mismatch by remember { mutableStateOf(false) }
    val handleBack: () -> Unit = {
        if (firstEntry != null) {
            firstEntry = null
            mismatch = false
        } else {
            onBack()
        }
    }
    BackHandler { handleBack() }

    PasskeyKeypadScreen(
        title = if (firstEntry == null) stringResource(R.string.passkey_create_title) else stringResource(R.string.passkey_confirm_title),
        subtitle = stringResource(R.string.passkey_create_subtitle),
        isConfirmStep = firstEntry != null,
        errorMessage = if (mismatch) stringResource(R.string.passkey_mismatch) else null,
        onBack = handleBack,
        onSubmit = { pin ->
            if (firstEntry == null) {
                firstEntry = pin
                mismatch = false
            } else if (firstEntry == pin) {
                onCreated(pin)
            } else {
                firstEntry = null
                mismatch = true
            }
        }
    )
}

/** O9 / O10 · Child profile with 16-avatar grid, Year/Month picker, Delhi state, Class & Medium, subjects & focus topics. */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddChildScreen(
    draft: PendingChildDraft,
    availableTopics: List<NamoboRepository.TopicOption>,
    appLang: String,
    onUpdate: ((PendingChildDraft) -> PendingChildDraft) -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit = {}
) {
    BackHandler { onBack() }

    val allSubjects = Features.subjects(listOf(
        "MATHS" to R.string.subj_maths,
        "ENGLISH" to R.string.subj_english,
        "HINDI" to R.string.subj_hindi,
        "EVS" to R.string.subj_evs
    ))
    var subjectQuery by remember { mutableStateOf("") }
    val matchingSubjects = allSubjects.filter { (key, res) ->
        val label = stringResource(res)
        key !in draft.weakSubjects &&
            subjectQuery.isNotBlank() &&
            (label.contains(subjectQuery.trim(), ignoreCase = true) || key.contains(subjectQuery.trim(), ignoreCase = true))
    }
    val suggestedSubjects = allSubjects.filter { (key, _) -> key !in draft.weakSubjects }
    val visibleTopics = remember(draft.weakSubjects, availableTopics) {
        availableTopics.filter { it.subject in draft.weakSubjects }
    }

    val canContinue = draft.nickname.isNotBlank() && draft.hasValidBirth

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileBackButton(onClick = onBack, testTag = "add_child_back_btn")
            Text(
                stringResource(R.string.child_add_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                color = NamoboColors.Ink
            )
        }
        Spacer(Modifier.height(12.dp))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AvatarBadge(draft.avatarId, size = 56.dp, haldiRing = true)
                OutlinedTextField(
                    value = draft.nickname,
                    onValueChange = { v ->
                        val filtered = v.filter { it.isLetter() || it == ' ' }.take(24)
                        onUpdate { it.copy(nickname = filtered) }
                    },
                    label = { Text(stringResource(R.string.child_name)) },
                    placeholder = { Text(stringResource(R.string.child_name_placeholder), color = NamoboColors.Placeholder) },
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("child_nickname_input"),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = NamoboColors.PureWhite,
                        unfocusedContainerColor = NamoboColors.PureWhite,
                        focusedBorderColor = NamoboColors.Teal,
                        unfocusedBorderColor = NamoboColors.CardBorder
                    )
                )
            }

            Text(stringResource(R.string.child_avatar), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.Ink)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                KID_AVATARS.indices.forEach { idx ->
                    AvatarBadge(idx, size = 48.dp, selected = draft.avatarId == idx) {
                        onUpdate { it.copy(avatarId = idx) }
                    }
                }
            }

            Text(stringResource(R.string.child_dob_label), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.Ink)
            BirthYearMonthPicker(
                birthYear = draft.birthYear,
                birthMonth = draft.birthMonth,
                onYearChange = { yr -> onUpdate { it.copy(birthYear = yr) } },
                onMonthChange = { mo -> onUpdate { it.copy(birthMonth = mo) } }
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = "Delhi",
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text(stringResource(R.string.child_state)) },
                    trailingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        disabledContainerColor = NamoboColors.DisabledBg,
                        disabledBorderColor = NamoboColors.DisabledBorder,
                        disabledTextColor = NamoboColors.InkMuted
                    )
                )

                var classExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = classExpanded,
                    onExpandedChange = { classExpanded = !classExpanded },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = formatClassLabel(draft.classLevel),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.child_class)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = classExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth().testTag("child_class_dropdown"),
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
                                    onUpdate { it.copy(classLevel = cls) }
                                    classExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (draft.classLevel >= 6) {
                Text(stringResource(R.string.child_class_note), style = MaterialTheme.typography.bodySmall, color = NamoboColors.TealDeep)
            }

            if (Features.HINDI) {
                Text(stringResource(R.string.child_education_medium), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.Ink)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = draft.learningLanguage == "hi",
                        onClick = { onUpdate { it.copy(learningLanguage = "hi") } },
                        label = { Text(stringResource(R.string.lang_hindi), fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NamoboColors.TealTint,
                            selectedLabelColor = NamoboColors.TealDeep
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                    FilterChip(
                        selected = draft.learningLanguage == "en",
                        onClick = { onUpdate { it.copy(learningLanguage = "en") } },
                        label = { Text(stringResource(R.string.lang_english), fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NamoboColors.TealTint,
                            selectedLabelColor = NamoboColors.TealDeep
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            Text(stringResource(R.string.child_weak_subjects), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.Ink)
            OutlinedTextField(
                value = subjectQuery,
                onValueChange = { subjectQuery = it },
                placeholder = { Text(stringResource(R.string.child_subject_search_hint), color = NamoboColors.Placeholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NamoboColors.InkMuted) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("subject_search_input"),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = NamoboColors.PureWhite,
                    unfocusedContainerColor = NamoboColors.PureWhite,
                    focusedBorderColor = NamoboColors.Teal,
                    unfocusedBorderColor = NamoboColors.CardBorder
                )
            )

            val listToShow = if (subjectQuery.isNotBlank()) matchingSubjects else suggestedSubjects
            if (listToShow.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listToShow.forEach { (key, res) ->
                        SuggestionChip(
                            onClick = {
                                onUpdate { it.copy(weakSubjects = it.weakSubjects + key) }
                                subjectQuery = ""
                            },
                            label = { Text("+ ${stringResource(res)}") },
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (draft.weakSubjects.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    allSubjects.filter { it.first in draft.weakSubjects }.forEach { (key, res) ->
                        InputChip(
                            selected = true,
                            onClick = {
                                onUpdate {
                                    val remaining = it.weakSubjects - key
                                    val keepTopics = it.topics.filter { tCode ->
                                        availableTopics.any { opt -> opt.code == tCode && opt.subject in remaining }
                                    }.toSet()
                                    it.copy(weakSubjects = remaining, topics = keepTopics)
                                }
                            },
                            label = { Text(stringResource(res), fontWeight = FontWeight.Bold) },
                            trailingIcon = { Icon(Icons.Default.Close, contentDescription = stringResource(R.string.action_remove), modifier = Modifier.size(16.dp)) },
                            colors = InputChipDefaults.inputChipColors(
                                selectedContainerColor = NamoboColors.TealTint,
                                selectedLabelColor = NamoboColors.TealDeep,
                                selectedTrailingIconColor = NamoboColors.TealDeep
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }

            if (visibleTopics.isNotEmpty()) {
                Text(stringResource(R.string.child_optional_topics), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.Ink)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    visibleTopics.forEach { topic ->
                        val selected = topic.code in draft.topics
                        val label = if (appLang == "hi") topic.nameHi else topic.nameEn
                        FilterChip(
                            selected = selected,
                            onClick = {
                                onUpdate {
                                    val next = if (selected) it.topics - topic.code else it.topics + topic.code
                                    it.copy(topics = next)
                                }
                            },
                            label = { Text(label) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NamoboColors.TealTint,
                                selectedLabelColor = NamoboColors.TealDeep,
                                selectedLeadingIconColor = NamoboColors.TealDeep
                            ),
                            modifier = Modifier.heightIn(min = 48.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        Spacer(Modifier.height(10.dp))
        TactilePrimaryButton(
            text = stringResource(R.string.action_continue),
            enabled = canContinue,
            onClick = onNext,
            modifier = Modifier.fillMaxWidth().testTag("add_child_next_btn")
        )
    }
}

/** O11 / O12 · Eight habit questions with hatched progress bar, eyebrow, helper line & tactile haldi selection. */
@Composable
fun ChecklistScreen(
    onComplete: (List<Int>) -> Unit,
    onExitBack: () -> Unit = {}
) {
    val questions = listOf(
        R.string.chk8_q1,
        R.string.chk8_q2,
        R.string.chk8_q3,
        R.string.chk8_q4,
        R.string.chk8_q5,
        R.string.chk8_q6,
        R.string.chk8_q7,
        R.string.chk8_q8
    )
    var step by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateListOf(*Array(8) { -1 }) }

    BackHandler {
        if (step > 0) step-- else onExitBack()
    }

    Box(modifier = Modifier.fillMaxSize().background(NamoboColors.Cream)) {
        JaaliPatternBackground(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.30f), alpha = 0.16f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TactileBackButton(
                        onClick = { if (step > 0) step-- else onExitBack() },
                        testTag = "checklist_back_btn"
                    )
                    HatchedProgressBar(
                        progress = (step + 1) / 8f,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                KolamEyebrow(text = stringResource(R.string.checklist_eyebrow))
                Text(
                    stringResource(R.string.checklist_step8, step + 1),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NamoboColors.InkMuted
                )
                Text(
                    stringResource(questions[step]),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 27.sp,
                    lineHeight = 33.sp,
                    color = NamoboColors.Ink
                )
                Text(
                    stringResource(R.string.checklist_helper),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NamoboColors.InkMuted
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val options = listOf(
                    0 to R.string.ans_never,
                    1 to R.string.ans_sometimes,
                    2 to R.string.ans_often,
                    3 to R.string.ans_almost_always
                )
                options.forEach { (value, labelRes) ->
                    val isSelected = answers[step] == value
                    TactileSurface(
                        onClick = {
                            answers[step] = value
                            if (step < 7) step++ else onComplete(answers.toList())
                        },
                        shape = RoundedCornerShape(18.dp),
                        containerColor = if (isSelected) NamoboColors.StarYellowLight else NamoboColors.PureWhite,
                        borderWidth = 2.5.dp,
                        shadowOffset = if (isSelected) 1.dp else 4.dp,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag("chk_opt_$value")
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 19.sp,
                            color = NamoboColors.Ink,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
                        )
                    }
                }
            }
        }
    }
}

/** Starting plan summary screen shown after the 8-question screen habits check. */
@Composable
fun StartingLevelScreen(level: String, @Suppress("UNUSED_PARAMETER") score: Double, onContinue: () -> Unit, onBack: () -> Unit = {}) {
    BackHandler { onBack() }
    val tipRes = when (level.uppercase()) {
        "GREEN" -> R.string.tip_green
        "YELLOW" -> R.string.tip_yellow
        "ORANGE" -> R.string.tip_orange
        else -> R.string.tip_red
    }
    Box(modifier = Modifier.fillMaxSize().background(NamoboColors.Cream)) {
        JaaliPatternBackground(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.32f), alpha = 0.16f)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                    TactileBackButton(onClick = onBack, testTag = "starting_level_back_btn")
                }
                RewardScene(height = 200.dp, taraPose = TaraPose.HAPPY)
                Text(
                    stringResource(R.string.level_starting_title),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 28.sp,
                    color = NamoboColors.Ink,
                    textAlign = TextAlign.Center
                )
                LevelBadge(level = level)
                InfoCard {
                    Text(stringResource(tipRes), style = MaterialTheme.typography.bodyLarge, color = NamoboColors.Ink, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(10.dp))
            TactilePrimaryButton(
                text = stringResource(R.string.action_continue),
                onClick = onContinue,
                modifier = Modifier.fillMaxWidth().testTag("starting_level_continue")
            )
        }
    }
}
