package com.badboda.iptv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.SubcomposeAsyncImage
import com.badboda.iptv.data.ContentKind
import com.badboda.iptv.ui.theme.Accent
import com.badboda.iptv.ui.theme.LocalAppStyle
import com.badboda.iptv.ui.theme.LocalLightEffects
import com.badboda.iptv.ui.theme.ResumeAmber
import com.badboda.iptv.ui.theme.softCard

/** Image model for Coil: web links as they are, local files as file:// links. */
fun imageModel(url: String?): String? = when {
    url.isNullOrBlank() -> null
    url.contains("://") -> url
    else -> java.io.File(url).toURI().toString()
}

/** A picture from the web; shows [fallback] while loading or when there is none. */
@Composable
fun RemoteImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    fallback: @Composable BoxScope.() -> Unit = {},
) {
    val model = imageModel(url)
    Box(modifier) {
        if (model == null) {
            fallback()
        } else {
            SubcomposeAsyncImage(
                model = model,
                contentDescription = null,
                contentScale = contentScale,
                modifier = Modifier.fillMaxSize(),
                loading = { Box(Modifier.fillMaxSize()) { fallback() } },
                error = { Box(Modifier.fillMaxSize()) { fallback() } },
            )
        }
    }
}

/** Initials on a soft gradient, shown when a channel or title has no picture. */
@Composable
fun BoxScope.TitleFallback(name: String, kind: ContentKind? = null) {
    Box(
        Modifier.matchParentSize().background(
            Brush.linearGradient(listOf(Accent.copy(alpha = 0.55f), Color(0xFF2A1E5C))),
        ),
        contentAlignment = Alignment.Center,
    ) {
        val letters = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.take(2)
            .joinToString("") { it.take(1) }.uppercase()
        if (letters.isNotBlank()) {
            Text(letters, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp, maxLines = 1)
        } else {
            Icon(if (kind == ContentKind.LIVE) Icons.Rounded.LiveTv else Icons.Rounded.Movie, null, tint = Color.White)
        }
    }
}

/**
 * Hover and keyboard focus are always very visible: the card grows a little,
 * hover gets a purple ring and keyboard focus a white ring over a purple one.
 */
@Composable
fun Modifier.interactive(
    shape: Shape,
    onClick: () -> Unit,
    scaleOnHover: Boolean = true,
): Modifier {
    val source = remember { MutableInteractionSource() }
    val hovered by source.collectIsHoveredAsState()
    val focused by source.collectIsFocusedAsState()
    val light = LocalLightEffects.current
    val target = if ((hovered || focused) && scaleOnHover && !light) 1.04f else 1f
    val scale by animateFloatAsState(target)
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .then(
            when {
                focused -> Modifier.border(3.dp, Color.White, shape).border(5.dp, Accent.copy(alpha = 0.6f), shape)
                hovered -> Modifier.border(2.dp, Accent, shape)
                else -> Modifier
            },
        )
        .clip(shape)
        .hoverable(source)
        .clickable(interactionSource = source, indication = null, onClick = onClick)
        .pointerHoverIcon(PointerIcon.Hand)
}

/** Movie / series poster (2:3): picture, a soft shade at the bottom with the title on it, and a play button. */
@Composable
fun PosterCard(
    title: String,
    image: String?,
    modifier: Modifier = Modifier,
    kind: ContentKind = ContentKind.MOVIE,
    progress: Float? = null,
    badge: String? = null,
    favorite: Boolean = false,
    caption: String? = null,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier.fillMaxWidth().aspectRatio(2f / 3f)
            .softCard(shape, 20.dp)
            .interactive(shape, onClick),
    ) {
        RemoteImage(image, Modifier.matchParentSize()) { TitleFallback(title, kind) }
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f)),
            ),
        )
        if (badge != null) {
            Text(
                badge,
                color = Color.White,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                    .background(Accent.copy(alpha = 0.9f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }
        if (favorite) {
            Icon(
                Icons.Rounded.Favorite, null, tint = Color(0xFFFF6B8A),
                modifier = Modifier.align(Alignment.TopEnd).padding(10.dp).size(18.dp),
            )
        }
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 12.dp, end = 10.dp, bottom = if (progress != null && progress > 0f) 16.dp else 12.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            Column(Modifier.weight(1f)) {
                if (!caption.isNullOrBlank()) {
                    Text(caption, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    title,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    lineHeight = 18.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(6.dp))
            PlayCircle(32.dp)
        }
        if (progress != null && progress > 0f) ProgressLine(progress, Modifier.align(Alignment.BottomCenter))
    }
}

/** White round play button, as on the cards. */
@Composable
fun PlayCircle(size: Dp = 36.dp, onImage: Boolean = true) {
    // On a picture: white. On a light glass card: purple, so it still shows.
    val light = !LocalAppStyle.current.dark && !onImage
    Box(Modifier.size(size).background(if (light) Accent else Color.White, CircleShape), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.PlayArrow, null, tint = if (light) Color.White else Color(0xFF140E28), modifier = Modifier.size(size * 0.55f))
    }
}

/** Wide (16:9) card for "Continue watching" and channels on the Home page. */
@Composable
fun WideCard(
    title: String,
    image: String?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    progress: Float? = null,
    fit: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth().aspectRatio(16f / 9f)
                .softCard(shape, 14.dp)
                .interactive(shape, onClick),
        ) {
            RemoteImage(
                image,
                Modifier.matchParentSize().then(if (fit) Modifier.padding(18.dp) else Modifier),
                contentScale = if (fit) ContentScale.Fit else ContentScale.Crop,
            ) { TitleFallback(title) }
            if (progress != null && progress > 0f) ProgressLine(progress, Modifier.align(Alignment.BottomCenter))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ProgressLine(progress: Float, modifier: Modifier = Modifier, color: Color = Accent) {
    Box(modifier.fillMaxWidth().height(4.dp).background(Color.Black.copy(alpha = 0.45f))) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(4.dp).background(color))
    }
}

/** Purple gradient button (main action). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .then(if (enabled) Modifier.interactive(shape, onClick, scaleOnHover = true) else Modifier.clip(shape))
            .background(
                if (enabled) Brush.linearGradient(listOf(Color(0xFFA48BFF), Accent)) else Brush.linearGradient(
                    listOf(Color.Gray.copy(alpha = 0.4f), Color.Gray.copy(alpha = 0.4f)),
                ),
                shape,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Glass / neumorphic button for secondary actions. */
@Composable
fun SoftButton(
    text: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = Color.Unspecified,
    selected: Boolean = false,
) {
    val shape = RoundedCornerShape(14.dp)
    val fill = if (selected) Accent.copy(alpha = 0.28f) else null
    Row(
        modifier
            .softCard(shape, 14.dp, fill = fill)
            .interactive(shape, onClick)
            .padding(horizontal = if (text == null) 12.dp else 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(
                icon, null, modifier = Modifier.size(20.dp),
                tint = if (tint != Color.Unspecified) tint else MaterialTheme.colorScheme.onSurface,
            )
            if (text != null) Spacer(Modifier.width(8.dp))
        }
        if (text != null) Text(text, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun FavoriteButton(on: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    SoftButton(
        text = if (on) S.removeFavorite else S.addFavorite,
        onClick = onClick,
        modifier = modifier,
        icon = if (on) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        tint = if (on) Color(0xFFFF6B8A) else Color.Unspecified,
    )
}

/** Small pill used for categories, seasons and options. */
@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    val s = LocalAppStyle.current
    Box(
        modifier
            .clip(shape)
            .background(if (selected) Brush.linearGradient(listOf(Color(0xFFA48BFF), Accent)) else Brush.linearGradient(listOf(s.card, s.card)))
            .border(1.dp, if (selected) Color.Transparent else MaterialTheme.colorScheme.outline, shape)
            .interactive(shape, onClick, scaleOnHover = false)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(4.dp).height(20.dp).background(Accent, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
        trailing()
    }
}

/** Rounded text field in the app's colours. */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    leading: ImageVector? = null,
    singleLine: Boolean = true,
    onDone: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        leadingIcon = leading?.let { { Icon(it, null) } },
        trailingIcon = trailing,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (password) KeyboardType.Password else KeyboardType.Text,
            imeAction = ImeAction.Done,
        ),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { onDone?.invoke() }),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Accent,
            focusedLabelColor = MaterialTheme.colorScheme.primary,
            cursorColor = Accent,
            unfocusedContainerColor = LocalAppStyle.current.card,
            focusedContainerColor = LocalAppStyle.current.card,
        ),
    )
}

@Composable
fun SearchField(value: String, onValueChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier) {
    AppTextField(value, onValueChange, hint, modifier, leading = Icons.Rounded.Search)
}

@Composable
fun LoadingState(text: String = S.loading, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        CircularProgressIndicator(color = Accent)
        Spacer(Modifier.height(16.dp))
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EmptyState(title: String, body: String? = null, modifier: Modifier = Modifier, icon: ImageVector = Icons.Rounded.Inbox) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, modifier = Modifier.size(56.dp), tint = Accent)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        if (body != null) {
            Spacer(Modifier.height(6.dp))
            Text(body, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.ErrorOutline, null, modifier = Modifier.size(56.dp), tint = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
        Text(S.errorTitle, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(6.dp))
        Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.width(480.dp))
        Spacer(Modifier.height(20.dp))
        PrimaryButton(S.retry, onRetry)
    }
}

/** A coloured mark like "✓ Watched" or "▶ Resume from 40%". */
@Composable
fun Mark(text: String, color: Color = ResumeAmber) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.background(color.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
            .padding(horizontal = 8.dp, vertical = 2.dp),
    )
}

val PagePadding = PaddingValues(start = 28.dp, end = 28.dp, top = 24.dp, bottom = 28.dp)

@Composable
fun Dot(size: Dp = 4.dp, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(Modifier.size(size).background(color, CircleShape))
}
