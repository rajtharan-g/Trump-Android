package com.r2vstudios.trump.ui.components

import android.graphics.BitmapFactory
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.core.graphics.drawable.toBitmap
import com.google.android.gms.common.images.ImageManager
import com.r2vstudios.trump.R
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AvatarBitmapCache {
    val bitmaps = ConcurrentHashMap<String, ImageBitmap>()
}

/**
 * Renders a circular-ready avatar photo from either an HTTPS URL (Google Sign-In)
 * or a GMS `content://` URI (Play Games Services v2), falling back to text/emoji cleanly.
 */
@Composable
fun UserAvatarContent(
    photoUrl: String?,
    fallbackText: String,
    fallbackColor: Color,
    fallbackFontSize: TextUnit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadedBitmap by remember(photoUrl) {
        mutableStateOf(photoUrl?.let { AvatarBitmapCache.bitmaps[it] })
    }

    LaunchedEffect(photoUrl) {
        val raw = photoUrl?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        val cached = AvatarBitmapCache.bitmaps[raw]
        if (cached != null) {
            loadedBitmap = cached
            return@LaunchedEffect
        }

        when {
            raw.startsWith("http://") || raw.startsWith("https://") -> {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        URL(raw).openStream().use { stream ->
                            BitmapFactory.decodeStream(stream)?.asImageBitmap()
                        }
                    }.getOrNull()
                }
                if (bmp != null) {
                    AvatarBitmapCache.bitmaps[raw] = bmp
                    loadedBitmap = bmp
                }
            }

            raw.startsWith("content://") -> {
                runCatching {
                    val uri = Uri.parse(raw)
                    ImageManager.create(context).loadImage(
                        { _, drawable: Drawable?, isRequestedDrawable ->
                            if (isRequestedDrawable && drawable != null) {
                                runCatching {
                                    val bmp = drawable.toBitmap().asImageBitmap()
                                    AvatarBitmapCache.bitmaps[raw] = bmp
                                    loadedBitmap = bmp
                                }
                            }
                        },
                        uri
                    )
                }
            }
        }
    }

    val image = loadedBitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = stringResource(R.string.user_avatar_image_profile_photo),
            contentScale = ContentScale.Crop,
            modifier = modifier.fillMaxSize()
        )
    } else {
        if (isAnimatedEmojiSupported(fallbackText)) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(avatarBackgroundColor(fallbackText)),
                contentAlignment = Alignment.Center
            ) {
                AnimojiAvatar(icon = fallbackText, modifier = Modifier.fillMaxSize())
            }
        } else {
            Box(
                modifier = modifier.fillMaxSize().background(avatarBackgroundColor(fallbackText)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = fallbackText,
                    color = fallbackColor,
                    fontSize = fallbackFontSize,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}
