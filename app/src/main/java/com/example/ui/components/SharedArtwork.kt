package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.InstalledApp

@Composable
fun BundledArtwork(
    @DrawableRes resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

@Composable
fun AppIconBadge(
    app: InstalledApp,
    modifier: Modifier = Modifier,
    cornerRadiusDp: Int = 14
) {
    val accent = remember(app.accentHex) { Color(app.accentHex) }
    val shape = RoundedCornerShape(cornerRadiusDp.dp)
    if (app.icon != null) {
        AsyncImage(
            model = app.icon,
            contentDescription = app.label,
            contentScale = ContentScale.Fit,
            modifier = modifier.clip(shape)
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(accent.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            if (app.label.isNotBlank()) {
                Text(
                    text = app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Apps,
                    contentDescription = app.label,
                    tint = accent,
                    modifier = Modifier.fillMaxSize(0.55f)
                )
            }
        }
    }
}

fun parseHexColor(hex: String, fallback: Color = Color(0xFFF59E0B)): Color = try {
    val parsed = android.graphics.Color.parseColor(hex)
    Color(parsed)
} catch (_: Exception) {
    fallback
}

fun profileAvatarVector(iconKey: String): ImageVector = when (iconKey.lowercase()) {
    "star" -> Icons.Rounded.Star
    "kids", "child" -> Icons.Rounded.ChildCare
    "movie" -> Icons.Rounded.Movie
    "person", "guest" -> Icons.Rounded.Person
    "livetv" -> Icons.Rounded.LiveTv
    else -> Icons.Rounded.Tv
}

@Composable
fun ProfileAvatarCircle(
    avatarColorHex: String,
    avatarIconKey: String,
    contentDescription: String,
    sizeDp: Int = 36
) {
    val tint = remember(avatarColorHex) { parseHexColor(avatarColorHex) }
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(sizeDp.dp / 2))
            .background(tint.copy(alpha = 0.24f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = profileAvatarVector(avatarIconKey),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size((sizeDp * 0.56f).dp)
        )
    }
}
