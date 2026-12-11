package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.R
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.ui.theme.TrumpTheme

internal val ProfileAntiqueGold = Color(0xFFD4AF37)

@Composable
internal fun AvatarPickerGrid(
    catalog: AvatarCatalog,
    availableAvatars: List<String>,
    equippedAvatar: String?,
    photoEquipped: Boolean,
    selectedAvatar: String?,
    previewedMilestone: String?,
    onInspectLocked: (String) -> Unit,
    photoUrl: String? = null,
    onSelectPhoto: () -> Unit = {},
    onSelectAvatar: (String) -> Unit
) {
    val tc = TrumpTheme.colors
    val definitions = catalog.avatars.associateBy { it.icon }
    // Null represents the optional photo. An empty icon marks the final placeholder.
    val options = buildList<String?> {
        if (!photoUrl.isNullOrBlank()) add(null)
        addAll(definitions.keys)
        addAll(availableAvatars.filterNot { it in definitions })
        add("")
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(4).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                row.forEach tile@{ icon ->
                    if (icon == "") {
                        ComingSoonAvatar(Modifier.weight(1f))
                        return@tile
                    }
                    val milestone = definitions[icon]
                    val locked = icon != null && icon !in availableAvatars
                    val selected = !locked && icon == selectedAvatar
                    val equipped = !locked && (if (icon == null) photoEquipped else icon == equippedAvatar)
                    val previewed = locked && icon == previewedMilestone
                    val label = when {
                        locked && milestone != null -> "${milestone.name}. Locked. ${milestone.requirement}"
                        icon == null -> "Google profile photo"
                        else -> milestone?.name ?: icon
                    }
                    val interaction = if (locked) {
                        Modifier.clickable(role = Role.Button, onClickLabel = "How to unlock") { onInspectLocked(icon) }
                    } else {
                        Modifier.selectable(selected = selected, role = Role.RadioButton) {
                            if (icon == null) onSelectPhoto() else onSelectAvatar(icon)
                        }
                    }
                    Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .semantics { contentDescription = if (equipped) "$label. Equipped" else label }
                                .then(interaction)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(tc.elevatedSurface)
                                    .border(
                                        width = when {
                                            selected -> 2.5.dp
                                            previewed -> 1.5.dp
                                            else -> 1.dp
                                        },
                                        color = when {
                                            selected -> ProfileAntiqueGold
                                            previewed -> ProfileAntiqueGold.copy(alpha = 0.65f)
                                            else -> tc.border
                                        },
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (icon == null) {
                                    UserAvatarContent(
                                        photoUrl = photoUrl,
                                        fallbackText = "🙂",
                                        fallbackColor = tc.textPrimary,
                                        fallbackFontSize = 22.sp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    AnimojiAvatar(
                                        icon = icon,
                                        animate = !locked,
                                        inactiveOpacity = 1f,
                                        modifier = Modifier.fillMaxSize().alpha(if (locked) 0.42f else 1f)
                                    )
                                }
                                if (locked) {
                                    Icon(
                                        Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = tc.textPrimary,
                                        modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).size(12.dp)
                                    )
                                }
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .size(18.dp)
                                        .background(Color(0xFF147D59), CircleShape)
                                        .border(1.dp, Color.White, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                repeat(4 - row.size) { Box(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ComingSoonAvatar(modifier: Modifier = Modifier) {
    val tc = TrumpTheme.colors
    Column(
        modifier = modifier.alpha(0.55f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = tc.elevatedSurface,
            border = BorderStroke(1.dp, tc.border),
            modifier = Modifier.size(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Face,
                    contentDescription = null,
                    tint = tc.textSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        Text(
            stringResource(R.string.avatar_picker_grid_coming_soon),
            color = tc.textSecondary,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}
