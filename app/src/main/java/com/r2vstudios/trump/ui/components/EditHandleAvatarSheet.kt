package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.r2vstudios.trump.ui.theme.TrumpTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditHandleAvatarSheet(
    currentHandle: String,
    currentAvatar: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    val tc = TrumpTheme.colors
    val animalAvatars = remember {
        listOf("🦁", "🐯", "🦊", "🐼", "🐸", "🐍", "🦅", "🐉", "🐺", "🦈", "🐙", "🐧", "🦝", "🐢", "🦉", "🦇", "🐝", "🦄", "🦎", "🦍")
    }
    val initialHandle = remember(currentHandle) {
        currentHandle.filter { it.isLetterOrDigit() || it == '_' }.take(16).takeIf { it.length >= 3 } ?: "Player"
    }
    var handle by remember(initialHandle) { mutableStateOf(initialHandle) }
    var avatar by remember(currentAvatar) {
        mutableStateOf(currentAvatar.takeIf { it in animalAvatars } ?: animalAvatars.first())
    }
    val validHandle = handle.length in 3..16 && handle.matches(Regex("[a-zA-Z0-9_]+"))

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFFCF5),
        contentColor = tc.textPrimary,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Edit Handle & Avatar", color = tc.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                animalAvatars.chunked(5).forEach { avatarRow ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        avatarRow.forEach { option ->
                            Surface(
                                shape = CircleShape,
                                color = if (avatar == option) Color(0x1FD4AF37) else Color(0xFFFAF6EE),
                                border = BorderStroke(
                                    if (avatar == option) 2.dp else 1.dp,
                                    if (avatar == option) Color(0xFFD4AF37) else tc.border
                                ),
                                modifier = Modifier.weight(1f).size(48.dp).clip(CircleShape).clickable { avatar = option }
                            ) {
                                AnimojiAvatar(icon = option, modifier = Modifier.fillMaxSize())
                            }
                        }
                        repeat(5 - avatarRow.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            OutlinedTextField(
                value = handle,
                onValueChange = { candidate ->
                    if (candidate.length <= 16 && candidate.matches(Regex("[a-zA-Z0-9_]*"))) handle = candidate
                },
                label = { Text("Handle") },
                placeholder = { Text("3–16 letters, numbers, or _") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                isError = handle.isNotEmpty() && !validHandle,
                supportingText = { Text("3–16 characters · letters, numbers, and underscore") },
                modifier = Modifier.fillMaxWidth()
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFAF6EE), contentColor = Color(0xFF231709)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Cancel", fontWeight = FontWeight.SemiBold) }
                Button(
                    onClick = { onSave(handle, avatar) },
                    enabled = validHandle,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF231709), contentColor = Color(0xFFFAF6EE)),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) { Text("Save", fontWeight = FontWeight.Bold) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
