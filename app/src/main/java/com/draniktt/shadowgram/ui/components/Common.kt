package com.draniktt.shadowgram.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.draniktt.shadowgram.ui.theme.TgTheme

fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}

private val avatarPalette = listOf(
    Color(0xFFE17076),
    Color(0xFF7BC862),
    Color(0xFF65AADD),
    Color(0xFFEE7AAE),
    Color(0xFFFAA774),
    Color(0xFFA695E7),
    Color(0xFF6EC9CB),
    Color(0xFF9AD164),
)

/** Telegram-ish avatar: the photo if it is downloaded, otherwise coloured initials. */
@Composable
fun Avatar(
    title: String,
    seed: Long,
    size: Dp,
    imagePath: String? = null,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(imagePath) {
        imagePath?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(if (bitmap == null) avatarPalette[(seed.hashCode() and 0x7FFFFFFF) % avatarPalette.size] else TgTheme.colors.secondaryBackground),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        } else {
            Text(
                text = initials(title),
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = (size.value / 2.6f).sp,
                maxLines = 1,
            )
        }
    }
}

private fun initials(title: String): String {
    val words = title.trim().split(' ').filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(1).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

/** Shows a decoded file from disk; a placeholder while the file is missing. */
@Composable
fun FileImage(path: String?, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val bitmap = remember(path) {
        path?.let { runCatching { BitmapFactory.decodeFile(it) }.getOrNull() }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        Box(
            modifier = modifier
                .background(TgTheme.colors.secondaryBackground)
                .padding(12.dp),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp,
                color = TgTheme.colors.accent,
            )
        }
    }
}

@Composable
fun TgTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Surface(color = TgTheme.colors.header, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = TgTheme.colors.accent,
                    )
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = TgTheme.colors.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 19.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        color = TgTheme.colors.accent,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            actions()
        }
    }
    DividerLine()
}

@Composable
fun DividerLine(startPadding: Dp = 0.dp) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = startPadding)
            .height(0.5.dp)
            .background(TgTheme.colors.divider),
    )
}

@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = TgTheme.colors.surface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
    ) {
        Column(content = content)
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text = text,
        color = TgTheme.colors.textSecondary,
        fontSize = 13.sp,
        modifier = Modifier.padding(start = 28.dp, top = 14.dp, bottom = 2.dp),
    )
}

@Composable
fun FooterText(text: String) {
    Text(
        text = text,
        color = TgTheme.colors.textSecondary,
        fontSize = 13.sp,
        lineHeight = 17.sp,
        modifier = Modifier.padding(start = 28.dp, end = 28.dp, top = 6.dp, bottom = 8.dp),
    )
}

@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            color = TgTheme.colors.textPrimary,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun CheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(true) }
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = { onCheckedChange(it) })
        Text(
            text = title,
            color = TgTheme.colors.textPrimary,
            fontSize = 16.sp,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

@Composable
fun ValueRow(
    title: String,
    value: String,
    onClick: (() -> Unit)? = null,
    badge: String? = null,
    icon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            icon()
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = title,
            color = TgTheme.colors.textPrimary,
            fontSize = 16.sp,
            modifier = Modifier.weight(1f),
        )
        if (badge != null) {
            Text(text = badge, color = TgTheme.colors.textSecondary, fontSize = 14.sp)
            Spacer(Modifier.width(8.dp))
        }
        if (value.isNotEmpty()) {
            Text(
                text = value,
                color = TgTheme.colors.textSecondary,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun InfoScreen(title: String, message: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                color = TgTheme.colors.textPrimary,
                fontSize = 20.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = message,
                color = TgTheme.colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = TgTheme.colors.accent,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.clickable(onClick = onAction),
                ) {
                    Text(
                        text = actionLabel,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        fontSize = 15.sp,
                    )
                }
            }
        }
    }
}

@Composable
fun LoadingScreen(text: String, details: String? = null) {
    Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = TgTheme.colors.accent, strokeWidth = 2.dp)
            Spacer(Modifier.height(12.dp))
            Text(text, color = TgTheme.colors.textSecondary, fontSize = 14.sp)
            if (!details.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(details, color = TgTheme.colors.destructive, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun EmptyState(text: String) {
    Box(
        Modifier.fillMaxWidth().padding(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = TgTheme.colors.textSecondary, fontSize = 15.sp)
    }
}

@Composable
fun RowSpacer() = Spacer(Modifier.width(8.dp))

@Composable
fun VerticalSpacer(height: Dp) = Spacer(Modifier.height(height))

@Composable
fun LabeledRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = TgTheme.colors.textSecondary, fontSize = 14.sp)
        Text(value, color = TgTheme.colors.textPrimary, fontSize = 14.sp, textAlign = TextAlign.End)
    }
}
