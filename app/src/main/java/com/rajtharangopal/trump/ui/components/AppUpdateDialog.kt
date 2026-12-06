package com.rajtharangopal.trump.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rajtharangopal.trump.data.firebase.AppUpdateStatus
import com.rajtharangopal.trump.ui.theme.BrassGold
import com.rajtharangopal.trump.ui.theme.CreamBorder
import com.rajtharangopal.trump.ui.theme.CreamSurface
import com.rajtharangopal.trump.ui.theme.EspressoBtnText
import com.rajtharangopal.trump.ui.theme.EspressoBtnTop
import com.rajtharangopal.trump.ui.theme.EspressoPrimary
import com.rajtharangopal.trump.ui.theme.EspressoSecondary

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
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CreamSurface,
            border = BorderStroke(1.5.dp, if (isForce) BrassGold else CreamBorder),
            shadowElevation = 14.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isForce) "Required Update" else title,
                    color = EspressoPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                if (versionTag.isNotBlank()) {
                    Text(
                        text = "Version $versionTag",
                        color = BrassGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = message,
                    color = EspressoSecondary,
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
                            Text("Later", color = EspressoSecondary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Button(
                        onClick = { openStoreUrl(context, storeUrl) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EspressoBtnTop,
                            contentColor = EspressoBtnText
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = if (isForce) "Update Now" else "Update",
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
