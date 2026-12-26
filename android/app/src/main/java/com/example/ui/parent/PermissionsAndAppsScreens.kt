package com.example.ui.parent

import com.example.Features
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.example.R
import com.example.data.db.entity.AppRuleEntity
import com.example.kidmode.PermissionHelper
import com.example.kidmode.PermissionSnapshot
import com.example.speech.TtsVoiceStatus
import com.example.ui.components.*
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors
import kotlinx.coroutines.delay

/** O13 / O14 · Guided permissions wizard with Allowed/Needed pills & expandable explanations. */
@Composable
fun PermissionsWizardScreen(
    permissions: PermissionSnapshot,
    @Suppress("UNUSED_PARAMETER") ttsStatus: TtsVoiceStatus,
    fromSettings: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestMicrophone: () -> Unit,
    onRefresh: () -> Unit,
    onContinue: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var autoFlowActive by remember { mutableStateOf(false) }
    var lastLaunchedStep by remember { mutableStateOf("") }

    fun launchNextMissingStep(): Boolean {
        return when {
            !permissions.usageAccessGranted && lastLaunchedStep != "USAGE" -> {
                lastLaunchedStep = "USAGE"
                PermissionHelper.openUsageAccessSettings(context)
                true
            }
            !permissions.overlayGranted && lastLaunchedStep != "OVERLAY" -> {
                lastLaunchedStep = "OVERLAY"
                PermissionHelper.openOverlaySettings(context)
                true
            }
            !permissions.notificationsGranted && lastLaunchedStep != "NOTIF" -> {
                lastLaunchedStep = "NOTIF"
                onRequestNotifications()
                true
            }
            Features.READING_LAB && !permissions.microphoneGranted && lastLaunchedStep != "MIC" -> {
                lastLaunchedStep = "MIC"
                onRequestMicrophone()
                true
            }
            else -> false
        }
    }

    LaunchedEffect(
        autoFlowActive,
        permissions.usageAccessGranted,
        permissions.overlayGranted,
        permissions.notificationsGranted,
        permissions.microphoneGranted
    ) {
        if (!autoFlowActive) return@LaunchedEffect
        val didLaunch = launchNextMissingStep()
        if (!didLaunch) {
            autoFlowActive = false
            if (permissions.requiredReady) {
                onContinue()
            }
        }
    }

    BackHandler {
        autoFlowActive = false
        onBack()
    }

    val allRequiredReady = permissions.requiredReady

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(NamoboColors.Cream)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TactileBackButton(
                onClick = {
                    autoFlowActive = false
                    onBack()
                },
                testTag = "permissions_back_btn"
            )
            Text(
                stringResource(R.string.perm_title),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                color = NamoboColors.Ink
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.perm_simple_subtitle), style = MaterialTheme.typography.bodyMedium, color = NamoboColors.InkMuted)
        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ExpandablePermissionCard(
                icon = Icons.Default.BarChart,
                title = stringResource(R.string.perm_usage_title),
                details = if (permissions.usageAccessGranted) {
                    stringResource(R.string.perm_usage_active_hint, permissions.usageStatsSampleCount) + "\n\n" + stringResource(R.string.perm_usage_desc)
                } else {
                    stringResource(R.string.perm_usage_desc)
                },
                granted = permissions.usageAccessGranted
            )
            ExpandablePermissionCard(
                icon = Icons.Default.Layers,
                title = stringResource(R.string.perm_overlay_title),
                details = stringResource(R.string.perm_overlay_desc),
                granted = permissions.overlayGranted
            )
            ExpandablePermissionCard(
                icon = Icons.Default.Notifications,
                title = stringResource(R.string.perm_notif_title),
                details = stringResource(R.string.perm_notif_desc),
                granted = permissions.notificationsGranted
            )
            if (Features.READING_LAB) {
                ExpandablePermissionCard(
                    icon = Icons.Default.Mic,
                    title = stringResource(R.string.perm_mic_title),
                    details = stringResource(R.string.perm_mic_desc),
                    granted = permissions.microphoneGranted
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        TactilePrimaryButton(
            text = if (allRequiredReady) stringResource(if (fromSettings) R.string.action_done else R.string.action_continue)
            else stringResource(R.string.perm_allow_and_continue),
            onClick = {
                onRefresh()
                if (allRequiredReady && permissions.notificationsGranted && (permissions.microphoneGranted || !Features.READING_LAB)) {
                    onContinue()
                } else {
                    lastLaunchedStep = ""
                    autoFlowActive = true
                    if (!launchNextMissingStep()) {
                        autoFlowActive = false
                        onContinue()
                    }
                }
            },
            modifier = Modifier.fillMaxWidth().testTag("perm_continue_btn")
        )
        if (fromSettings && !allRequiredReady) {
            TextButton(
                onClick = onContinue,
                modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)
            ) {
                Text(stringResource(R.string.action_done), color = NamoboColors.TealDeep, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ExpandablePermissionCard(
    icon: ImageVector,
    title: String,
    details: String,
    granted: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val statusBg = if (granted) NamoboColors.SuccessGreenLight else NamoboColors.StarYellowLight
    val statusFg = if (granted) NamoboColors.SuccessGreen else NamoboColors.StarInk
    val statusText = if (granted) stringResource(R.string.perm_granted) else stringResource(R.string.perm_needed)

    InfoCard(
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.clickable { expanded = !expanded }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(NamoboColors.TealTint),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = NamoboColors.TealDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(title, fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = NamoboColors.Ink)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(statusBg)
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            if (granted) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = statusFg, modifier = Modifier.size(13.dp))
                            }
                            Text(statusText, fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = statusFg)
                        }
                        Text(stringResource(R.string.perm_tap_details), style = MaterialTheme.typography.labelSmall, color = NamoboColors.InkMuted)
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = stringResource(R.string.perm_tap_details),
                    tint = NamoboColors.InkMuted
                )
            }

            AnimatedVisibility(visible = expanded) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodyMedium,
                    color = NamoboColors.InkMuted,
                    modifier = Modifier.padding(top = 4.dp, start = 4.dp, end = 4.dp)
                )
            }
        }
    }
}

/**
 * O15 / P5 · Choose apps with real icons, search bar, teal added count, tactile Add/Remove pills,
 * and O16 · All Set screen with Tara cheering + Parent Tip card about holding the logo 3s.
 */
@Composable
fun AppChoicesScreen(
    apps: List<AppRuleEntity>,
    fromSettings: Boolean,
    onRuleChange: (String, String, String) -> Unit,
    onRefresh: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    onOpenHome: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var showAllSet by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(10) }
    LaunchedEffect(Unit) { onRefresh() }

    LaunchedEffect(showAllSet) {
        if (showAllSet) {
            for (s in 10 downTo 1) {
                secondsLeft = s
                delay(1000L)
            }
            onDone()
        }
    }

    BackHandler {
        if (showAllSet) {
            showAllSet = false
        } else {
            onBack()
        }
    }

    if (showAllSet) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(NamoboColors.Cream)
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(Modifier.height(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                RewardScene(height = 240.dp, taraPose = TaraPose.CHEER)
                Spacer(Modifier.height(22.dp))
                Text(
                    text = stringResource(R.string.all_set_title),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    color = NamoboColors.Ink,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.all_set_subtitle, secondsLeft),
                    style = MaterialTheme.typography.bodyLarge,
                    color = NamoboColors.InkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(20.dp))
                TactilePrimaryButton(
                    text = stringResource(R.string.all_set_close_now),
                    onClick = onDone,
                    modifier = Modifier.widthIn(min = 180.dp)
                )
            }
            InfoCard(
                containerColor = NamoboColors.StarYellowLight,
                borderColor = NamoboColors.Kajal,
                borderWidth = 2.dp,
                cornerRadius = 18.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.PanTool, contentDescription = null, tint = NamoboColors.StarInk, modifier = Modifier.size(22.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        KolamEyebrow(text = stringResource(R.string.all_set_tip_title), color = NamoboColors.StarInk)
                        Text(
                            text = stringResource(R.string.all_set_tip_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = NamoboColors.Ink
                        )
                    }
                }
            }
        }
        return
    }

    val visibleApps = remember(apps) {
        apps.filter { it.packageName != "com.android.vending" && it.packageName != context.packageName }
    }
    val addedCount = remember(visibleApps) {
        visibleApps.count { it.rule == "FUN" || it.rule == "LEARNING" }
    }
    val filtered = remember(visibleApps, query) {
        visibleApps.filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    }

    val bodyContent: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod
                .fillMaxSize()
                .background(NamoboColors.Cream)
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                if (!fromSettings) {
                    TactileBackButton(onClick = onBack, testTag = "apps_back_btn")
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    stringResource(R.string.apps_title),
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 26.sp,
                    color = NamoboColors.Ink,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(NamoboColors.PureWhite)
                        .border(2.dp, NamoboColors.Kajal, CircleShape)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh apps", tint = NamoboColors.Ink, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.apps_subtitle), style = MaterialTheme.typography.bodyMedium, color = NamoboColors.InkMuted)
            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.apps_search_hint), color = NamoboColors.Placeholder) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NamoboColors.InkMuted) },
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
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.apps_added_count, addedCount),
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = NamoboColors.TealDeep
            )
            Spacer(Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val added = app.rule == "FUN" || app.rule == "LEARNING"
                    val iconBitmap: Bitmap? = remember(app.packageName) {
                        runCatching {
                            val d: Drawable = context.packageManager.getApplicationIcon(app.packageName)
                            d.toBitmap(width = 192, height = 192)
                        }.getOrNull()
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(NamoboColors.PureWhite)
                            .border(
                                width = if (added) 2.dp else 1.5.dp,
                                color = if (added) NamoboColors.Teal else NamoboColors.CardBorder,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (iconBitmap != null) {
                            Image(
                                bitmap = iconBitmap.asImageBitmap(),
                                contentDescription = app.label,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                            )
                        } else {
                            Box(
                                Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(NamoboColors.TealTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(app.label.take(1).uppercase(), fontFamily = Baloo2Family, fontWeight = FontWeight.Bold, color = NamoboColors.TealDeep)
                            }
                        }
                        Text(
                            app.label,
                            fontFamily = Baloo2Family,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = NamoboColors.Ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1
                        )
                        if (added) {
                            TactilePillChip(
                                label = "— ${stringResource(R.string.action_remove)}",
                                onClick = { onRuleChange(app.packageName, app.label, "BLOCKED") },
                                containerColor = NamoboColors.PureWhite,
                                borderColor = NamoboColors.CardBorder,
                                contentColor = NamoboColors.InkMuted
                            )
                        } else {
                            TactilePillChip(
                                label = "+ ${stringResource(R.string.action_add)}",
                                onClick = { onRuleChange(app.packageName, app.label, "FUN") },
                                containerColor = NamoboColors.Teal,
                                borderColor = NamoboColors.Kajal,
                                contentColor = NamoboColors.PureWhite
                            )
                        }
                    }
                }
            }
            if (!fromSettings) {
                Spacer(Modifier.height(10.dp))
                TactilePrimaryButton(
                    text = stringResource(R.string.action_done),
                    onClick = { showAllSet = true },
                    modifier = Modifier.fillMaxWidth().testTag("apps_done_btn")
                )
            }
        }
    }

    if (fromSettings && onOpenHome != null && onOpenSettings != null) {
        Scaffold(
            containerColor = NamoboColors.Cream,
            bottomBar = { ParentBottomNav("APPS", onOpenHome, {}, onOpenSettings) }
        ) { innerPadding ->
            bodyContent(Modifier.padding(innerPadding))
        }
    } else {
        Box(modifier = Modifier.fillMaxSize().background(NamoboColors.Cream).safeDrawingPadding()) {
            bodyContent(Modifier)
        }
    }
}
