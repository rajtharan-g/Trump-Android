package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
internal fun PlayModePicker(
    teamMode: Boolean,
    enabled: Boolean = true,
    teamLabel: String = "Team · 2 vs 2",
    onSelect: (Boolean) -> Unit) {
    val tc = TrumpTheme.colors
    val shape = RoundedCornerShape(10.dp)
    Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(false, true).forEach { teams ->
            val selected = teamMode == teams
            Surface(
                shape = shape,
                color = if (selected) tc.setupSelectionBackground else tc.elevatedSurface,
                border = BorderStroke(1.dp, if (selected) tc.goldAccent else tc.border),
                modifier = Modifier.weight(1f).clip(shape).selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.RadioButton,
                    onClick = { onSelect(teams) }
                )
            ) {
                Text(
                    text = if (teams) teamLabel else "Individual",
                    color = if (selected) tc.setupSelectionText else tc.textSecondary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 14.dp)
                )
            }
        }
    }
}
