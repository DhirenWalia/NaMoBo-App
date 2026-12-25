package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.Baloo2Family
import com.example.ui.theme.NamoboColors

/**
 * Core Kolam "Tap Rule" container:
 * Every tappable control gets a crisp kajal outline and a hard offset shadow (no blur).
 * When pressed, it moves down-right and the shadow shrinks so it feels physically pushed in.
 */
@Composable
fun TactileSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(16.dp),
    containerColor: Color = NamoboColors.PureWhite,
    borderColor: Color = NamoboColors.Kajal.copy(alpha = 0.72f),
    borderWidth: Dp = 1.5.dp,
    shadowOffset: Dp = 2.5.dp,
    shadowColor: Color = NamoboColors.Kajal.copy(alpha = 0.24f),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val effectiveBg = if (enabled) containerColor else NamoboColors.DisabledBg
    val effectiveBorder = if (enabled) borderColor else NamoboColors.DisabledBorder
    val effectiveShadow = when {
        !enabled -> 0.dp
        pressed -> 0.5.dp
        else -> shadowOffset
    }
    val shift = if (enabled && pressed) (shadowOffset - 0.5.dp).coerceAtLeast(0.dp) else 0.dp

    // propagateMinConstraints = true forwards min/fixed height & width constraints straight to the
    // foreground surface so the matchParentSize shadow ALWAYS matches the button 1:1.
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset),
        propagateMinConstraints = true
    ) {
        if (enabled && effectiveShadow > 0.dp) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shift + effectiveShadow, y = shift + effectiveShadow)
                    .clip(shape)
                    .background(shadowColor)
            )
        }
        Box(
            modifier = Modifier
                .offset(x = shift, y = shift)
                .clip(shape)
                .background(effectiveBg)
                .border(borderWidth, effectiveBorder, shape)
                .then(
                    if (enabled) {
                        Modifier.clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                    } else Modifier
                ),
            contentAlignment = contentAlignment,
            content = content
        )
    }
}

/** Primary full-width or sized teal tactile CTA button (56dp tall by default). */
@Composable
fun TactilePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = NamoboColors.Teal,
    contentColor: Color = NamoboColors.PureWhite,
    height: Dp = 56.dp,
    leading: (@Composable () -> Unit)? = null
) {
    val fg = if (enabled) contentColor else NamoboColors.DisabledText
    TactileSurface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        containerColor = containerColor,
        borderColor = NamoboColors.Kajal.copy(alpha = 0.55f),
        borderWidth = 1.5.dp,
        shadowOffset = 2.5.dp,
        shadowColor = NamoboColors.Kajal.copy(alpha = 0.28f),
        modifier = modifier.heightIn(min = height)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .heightIn(min = (height - 24.dp).coerceAtLeast(24.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = fg
            )
        }
    }
}

/** White outlined tactile secondary button. */
@Composable
fun TactileOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = NamoboColors.PureWhite,
    contentColor: Color = NamoboColors.Ink,
    height: Dp = 54.dp,
    leading: (@Composable () -> Unit)? = null
) {
    val fg = if (enabled) contentColor else NamoboColors.DisabledText
    TactileSurface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        containerColor = containerColor,
        borderColor = NamoboColors.Kajal.copy(alpha = 0.50f),
        borderWidth = 1.5.dp,
        shadowOffset = 2.dp,
        shadowColor = NamoboColors.Kajal.copy(alpha = 0.18f),
        modifier = modifier.heightIn(min = height)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                fontFamily = Baloo2Family,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = fg
            )
        }
    }
}

/** Small tactile circular back button (48dp touch target). */
@Composable
fun TactileBackButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "back_btn"
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift = if (pressed) 1.5.dp else 0.dp
    val shadow = if (pressed) 0.5.dp else 2.dp

    Box(
        modifier = modifier
            .size(48.dp)
            .testTag(testTag)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.size(42.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .offset(x = shift + shadow, y = shift + shadow)
                    .clip(CircleShape)
                    .background(NamoboColors.Kajal.copy(alpha = 0.20f))
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .offset(x = shift, y = shift)
                    .clip(CircleShape)
                    .background(NamoboColors.PureWhite)
                    .border(1.5.dp, NamoboColors.Kajal.copy(alpha = 0.52f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                    tint = NamoboColors.Ink,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/** Small tactile pill chip button with crisp thin outline & subtle offset shadow. */
@Composable
fun TactilePillChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    containerColor: Color = if (selected) NamoboColors.TealTint else NamoboColors.PureWhite,
    borderColor: Color = if (selected) NamoboColors.Teal else NamoboColors.Kajal.copy(alpha = 0.52f),
    contentColor: Color = if (selected) NamoboColors.TealDeep else NamoboColors.Ink,
    trailing: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift = if (pressed) 1.5.dp else 0.dp
    val shadow = if (pressed) 0.5.dp else 2.dp

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(modifier = Modifier.padding(end = 2.dp, bottom = 2.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = shift + shadow, y = shift + shadow)
                    .clip(CircleShape)
                    .background(NamoboColors.Kajal.copy(alpha = 0.20f))
            )
            Row(
                modifier = Modifier
                    .offset(x = shift, y = shift)
                    .clip(CircleShape)
                    .background(containerColor)
                    .border(1.5.dp, borderColor, CircleShape)
                    .padding(horizontal = 15.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = label,
                    fontFamily = Baloo2Family,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = contentColor,
                    maxLines = 1
                )
                if (trailing != null) trailing()
            }
        }
    }
}

/**
 * Non-tappable information card: 1.5dp warm line border, radius 22dp, cream-white surface (#FFF8EF).
 */
@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = NamoboColors.SurfaceWhite,
    borderColor: Color = NamoboColors.CardBorder,
    borderWidth: Dp = 1.5.dp,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(cornerRadius))
            .background(containerColor)
            .border(BorderStroke(borderWidth, borderColor), RoundedCornerShape(cornerRadius))
            .padding(contentPadding),
        content = content
    )
}

/** Uppercase terracotta eyebrow label (13sp, ExtraBold, 0.1em letter spacing). */
@Composable
fun KolamEyebrow(
    text: String,
    color: Color = NamoboColors.Terracotta,
    modifier: Modifier = Modifier
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        fontFamily = Baloo2Family,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 12.sp,
        letterSpacing = 1.2.sp,
        color = color,
        modifier = modifier
    )
}
