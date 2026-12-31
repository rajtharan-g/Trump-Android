package com.r2vstudios.trump.ui.components

import com.r2vstudios.trump.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
internal fun PlayModePicker(
    teamMode: Boolean,
    enabled: Boolean = true,
    teamLabel: String = "Team",
    onSelect: (Boolean) -> Unit
) {
    val tc = TrumpTheme.colors
    val shape = RoundedCornerShape(14.dp)
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(false, true).forEach { teams ->
            val selected = teamMode == teams
            val icon = if (teams) Icons.Rounded.Groups else Icons.Rounded.Person
            val title = if (teams) teamLabel else stringResource(R.string.play_mode_picker_individual)
            val subtitle = if (teams) "2 vs 2 · Partner" else "4-way solo"
            val containerColor by animateColorAsState(
                targetValue = if (selected) tc.setupSelectionBackground else tc.elevatedSurface,
                animationSpec = tween(180),
                label = "playModeBg"
            )
            val borderColor by animateColorAsState(
                targetValue = if (selected) tc.goldAccent else tc.border,
                animationSpec = tween(180),
                label = "playModeBorder"
            )
            val badgeColor by animateColorAsState(
                targetValue = if (selected) tc.goldAccent.copy(alpha = 0.2f) else tc.parchmentPanel,
                animationSpec = tween(180),
                label = "playModeBadgeBg"
            )
            val iconTint by animateColorAsState(
                targetValue = if (selected) tc.goldAccent else tc.textSecondary,
                animationSpec = tween(180),
                label = "playModeIconTint"
            )
            Surface(
                shape = shape,
                color = containerColor,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .weight(1f)
                    .clip(shape)
                    .selectable(
                        selected = selected,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = { onSelect(teams) }
                    )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = badgeColor,
                        border = BorderStroke(1.dp, if (selected) tc.goldAccent.copy(alpha = 0.55f) else tc.border.copy(alpha = 0.5f)),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = title,
                            color = if (selected) tc.setupSelectionText else tc.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = if (selected) tc.setupSelectionText.copy(alpha = 0.78f) else tc.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (selected) {
                        Surface(
                            shape = CircleShape,
                            color = tc.actionSurface,
                            modifier = Modifier.size(16.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = tc.onActionSurface,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
