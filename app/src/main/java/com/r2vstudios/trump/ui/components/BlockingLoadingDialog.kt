package com.r2vstudios.trump.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun BlockingLoadingDialog(message: String) {
    RoyalGameDialog(
        title = message,
        onDismiss = {},
        dismissible = false
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = TrumpTheme.colors.goldAccent)
        }
    }
}
