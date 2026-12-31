package com.r2vstudios.trump.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.r2vstudios.trump.R
import com.r2vstudios.trump.data.firebase.AppUpdateStatus
import com.r2vstudios.trump.ui.theme.TrumpTheme

@Composable
fun AppUpdateDialog(
    status: AppUpdateStatus,
    onDismissOptional: (Long) -> Unit
) {
    if (status is AppUpdateStatus.None) return
    val context = LocalContext.current

    val isForce = status is AppUpdateStatus.ForceUpdate
    val title = when (status) {
        is AppUpdateStatus.ForceUpdate -> status.title
        is AppUpdateStatus.OptionalUpdate -> status.title
        AppUpdateStatus.None -> return
    }
    val message = when (status) {
        is AppUpdateStatus.ForceUpdate -> status.message
        is AppUpdateStatus.OptionalUpdate -> status.message
        AppUpdateStatus.None -> return
    }
    val versionTag = when (status) {
        is AppUpdateStatus.ForceUpdate -> status.latestVersionName
        is AppUpdateStatus.OptionalUpdate -> status.latestVersionName
        AppUpdateStatus.None -> ""
    }
    val storeUrl = when (status) {
        is AppUpdateStatus.ForceUpdate -> status.storeUrl
        is AppUpdateStatus.OptionalUpdate -> status.storeUrl
        AppUpdateStatus.None -> ""
    }

    Dialog(
        onDismissRequest = {
            if (status is AppUpdateStatus.OptionalUpdate) {
                onDismissOptional(status.latestVersionCode)
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isForce,
            dismissOnClickOutside = !isForce
        )
    ) {
        val tc = TrumpTheme.colors
        val maxHeight = (LocalConfiguration.current.screenHeightDp * 0.84f).dp
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = tc.surface,
            border = BorderStroke(1.5.dp, if (isForce) tc.goldAccent else tc.border),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxHeight)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isForce) "Required Update" else title,
                    color = tc.textPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (versionTag.isNotBlank()) {
                    Text(
                        text = stringResource(R.string.app_update_version, versionTag),
                        color = tc.antiqueGoldLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = message,
                    color = tc.textSecondary,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (status is AppUpdateStatus.OptionalUpdate) {
                        TextButton(onClick = { onDismissOptional(status.latestVersionCode) }) {
                            Text(stringResource(R.string.app_update_later), color = tc.textSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        onClick = { openStoreUrl(context, storeUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = tc.primaryBtnTop,
                            contentColor = tc.primaryBtnText
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isForce) stringResource(R.string.app_update_update_now) else stringResource(R.string.app_update_update),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

private fun openStoreUrl(context: Context, fallbackUrl: String) {
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    val startedMarket = runCatching {
        context.startActivity(marketIntent)
        true
    }.getOrDefault(false)

    if (!startedMarket && fallbackUrl.isNotBlank()) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}
