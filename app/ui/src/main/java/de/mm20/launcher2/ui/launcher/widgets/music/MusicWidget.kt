package de.mm20.launcher2.ui.launcher.widgets.music

import android.content.pm.PackageManager
import android.content.res.Resources
import android.graphics.Bitmap
import android.media.session.PlaybackState.CustomAction
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.unit.sp
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import de.mm20.launcher2.music.PlaybackState
import de.mm20.launcher2.music.SupportedActions
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.MissingPermissionBanner
import de.mm20.launcher2.ui.component.Tooltip
import de.mm20.launcher2.ui.launcher.transitions.EnterHomeTransitionParams
import de.mm20.launcher2.ui.launcher.transitions.HandleEnterHomeTransition
import de.mm20.launcher2.ui.locals.LocalWindowSize
import de.mm20.launcher2.widgets.MusicWidget
import kotlin.math.min

@Composable
fun MusicWidget(widget: MusicWidget) {
    val viewModel: MusicWidgetVM = viewModel(key = "music-widget-${widget.id}")

    val albumArt by viewModel.albumArt.collectAsStateWithLifecycle(null)
    val title by viewModel.title.collectAsStateWithLifecycle(null)
    val artist by viewModel.artist.collectAsStateWithLifecycle(null)
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle(PlaybackState.Stopped)
    val position by viewModel.position.collectAsStateWithLifecycle(null)
    val duration by viewModel.duration.collectAsStateWithLifecycle(null)
    val supportedActions by viewModel.supportedActions.collectAsStateWithLifecycle(SupportedActions())
    val hasPermission by viewModel.hasPermission.collectAsStateWithLifecycle(true)
    val context = LocalContext.current

    val hasSong = title != null || artist != null
    val colors = animatedCoverColors(
        rememberCoverColors(albumArt.takeIf { hasSong && widget.config.coverColor })
    )

    CompositionLocalProvider(LocalContentColor provides colors.content) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.container)
        ) {
            AnimatedVisibility(!hasPermission) {
                MissingPermissionBanner(
                    modifier = Modifier.padding(16.dp),
                    text = stringResource(R.string.missing_permission_music_widget),
                    onClick = {
                        viewModel.requestPermission(context as AppCompatActivity)
                    }
                )
            }
            if (!hasSong) {
                NoData(onPlay = { viewModel.togglePause() }, colors = colors)
                return@Column
            }
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Cover(albumArt, viewModel, colors)
                Column(modifier = Modifier.weight(1f)) {
                    val playing = playbackState == PlaybackState.Playing
                    SongLine(
                        text = title.orEmpty(),
                        moving = playing,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 19.sp, lineHeight = 24.sp,
                        ),
                    )
                    SongLine(
                        text = artist.orEmpty(),
                        moving = playing,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.soft,
                    )
                    CompositionLocalProvider(
                        LocalLayoutDirection provides LayoutDirection.Ltr
                    ) {
                        Controls(
                            playing = playing,
                            actions = supportedActions,
                            colors = colors,
                            onPrevious = { viewModel.skipPrevious() },
                            onToggle = { viewModel.togglePause() },
                            onNext = { viewModel.skipNext() },
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = 18.dp,
                            end = if (supportedActions.customActions.isEmpty()) 18.dp else 8.dp,
                            bottom = if (supportedActions.customActions.isEmpty()) 16.dp else 6.dp,
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SongProgress(
                        position = position,
                        duration = duration,
                        seekable = playbackState != PlaybackState.Stopped &&
                                supportedActions.seekTo && widget.config.interactiveProgressBar,
                        onSeek = { viewModel.seekTo(it) },
                        colors = colors,
                        modifier = Modifier.weight(1f),
                    )
                    CustomActions(
                        actions = supportedActions,
                        onActionSelected = { viewModel.performCustomAction(it) },
                        playerPackage = viewModel.currentPlayerPackage,
                    )
                }
            }
        }
    }
}

@Composable
private fun SongLine(
    text: String,
    moving: Boolean,
    style: TextStyle,
    color: Color = Color.Unspecified,
) {
    Text(
        text = text,
        style = style,
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = if (moving) Modifier.basicMarquee(iterations = Int.MAX_VALUE) else Modifier,
    )
}

@Composable
private fun Cover(albumArt: Bitmap?, viewModel: MusicWidgetVM, colors: CoverColors) {
    val context = LocalContext.current
    val label = stringResource(R.string.music_widget_open_player)
    val shape = MaterialTheme.shapes.small
    AnimatedContent(albumArt) { art ->
        Box(
            modifier = Modifier
                .size(CoverSize)
                .clip(shape)
                .background(colors.track)
                .combinedClickable(
                    onClick = { viewModel.openPlayer(context) },
                    onLongClick = { viewModel.openPlayerSelector(context) },
                )
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center
        ) {
            if (art == null) {
                Icon(
                    painterResource(R.drawable.music_note_48px),
                    contentDescription = null,
                    tint = colors.soft,
                    modifier = Modifier.size(40.dp)
                )
                return@Box
            }
            val windowSize = LocalWindowSize.current
            var bounds by remember { mutableStateOf(IntRect.Zero) }
            val image = remember(art) { art.asImageBitmap() }
            Image(
                bitmap = image,
                modifier = Modifier
                    .fillMaxSize()
                    .onGloballyPositioned { bounds = it.boundsInWindow().roundToIntRect() },
                contentDescription = null,
                contentScale = ContentScale.Crop
            )
            HandleEnterHomeTransition {
                if (
                    it.componentName.packageName == viewModel.currentPlayerPackage &&
                    bounds.right > 0f && bounds.left < windowSize.width &&
                    bounds.bottom > 0f && bounds.top < windowSize.height
                ) {
                    return@HandleEnterHomeTransition EnterHomeTransitionParams(bounds) { _, _ ->
                        Image(
                            bitmap = image,
                            modifier = Modifier
                                .size(CoverSize)
                                .clip(shape),
                            contentDescription = null,
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                return@HandleEnterHomeTransition null
            }
        }
    }
}

@Composable
private fun Controls(
    playing: Boolean,
    actions: SupportedActions,
    colors: CoverColors,
    onPrevious: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (actions.skipToPrevious) {
            SkipButton(
                R.drawable.skip_previous_24px_filled,
                stringResource(R.string.music_widget_previous_track),
                onPrevious,
            )
        }
        PlayButton(playing, colors, onToggle, Modifier.weight(1f))
        if (actions.skipToNext) {
            SkipButton(
                R.drawable.skip_next_24px_filled,
                stringResource(R.string.music_widget_next_track),
                onNext,
            )
        }
    }
}

@Composable
private fun SkipButton(@DrawableRes icon: Int, label: String, onClick: () -> Unit) {
    Tooltip(tooltipText = label) {
        IconButton(onClick = onClick) {
            Icon(painterResource(icon), label)
        }
    }
}

@Composable
private fun PlayButton(
    playing: Boolean,
    colors: CoverColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(
        if (playing) R.string.music_widget_pause else R.string.music_widget_play
    )
    // Sonando es una pastilla; en pausa se vuelve más cuadrada.
    val corner by animateDpAsState(
        if (playing) 24.dp else 16.dp, MaterialTheme.motionScheme.fastSpatialSpec()
    )
    Box(
        modifier = modifier
            .widthIn(max = 160.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(corner))
            .background(colors.button)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(
            playing, animationSpec = MaterialTheme.motionScheme.fastEffectsSpec()
        ) {
            Icon(
                painterResource(
                    if (it) R.drawable.pause_24px_filled else R.drawable.play_arrow_24px_filled
                ),
                contentDescription = label,
                tint = colors.onButton,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

/**
 * Cuánto va de la canción. Si se puede adelantar, al arrastrar la barra engorda y aparece el
 * tiempo; si no, es solo una línea.
 */
@Composable
private fun SongProgress(
    position: Long?,
    duration: Long?,
    seekable: Boolean,
    onSeek: (Long) -> Unit,
    colors: CoverColors,
    modifier: Modifier = Modifier,
) {
    val total = duration?.takeIf { it > 0 }
    var dragged by remember { mutableStateOf<Float?>(null) }
    // Al soltar se queda donde lo dejaron hasta que el reproductor avise la posición nueva.
    var sent by remember(position) { mutableStateOf<Float?>(null) }
    val fraction = dragged ?: sent
    ?: if (total != null && position != null) (position / total.toFloat()).coerceIn(0f, 1f) else 0f
    val thickness by animateDpAsState(
        if (dragged != null) 14.dp else 4.dp, MaterialTheme.motionScheme.fastSpatialSpec()
    )
    val timeStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (total != null) {
            Text(
                formatTimestamp(((fraction) * total).toLong()),
                style = timeStyle,
                color = if (dragged != null) colors.content else colors.soft,
            )
        }
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(24.dp)
                .semantics {
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                    if (seekable && total != null) {
                        setProgress {
                            onSeek((it * total).toLong())
                            true
                        }
                    }
                }
                .then(
                    if (!seekable || total == null) Modifier
                    else Modifier.pointerInput(total) {
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            down.consume()
                            fun at(x: Float) = (x / size.width).coerceIn(0f, 1f)
                            dragged = at(down.position.x)
                            val completed = horizontalDrag(down.id) {
                                dragged = at(it.position.x)
                                it.consume()
                            }
                            if (completed) dragged?.let {
                                sent = it
                                onSeek((it * total).toLong())
                            }
                            dragged = null
                        }
                    }
                )
        ) {
            val stroke = thickness.toPx()
            val y = size.height / 2
            val start = stroke / 2
            val end = size.width - stroke / 2
            drawLine(
                colors.track, Offset(start, y), Offset(end, y), stroke, StrokeCap.Round
            )
            if (fraction > 0f) {
                drawLine(
                    colors.content,
                    Offset(start, y), Offset(start + (end - start) * fraction, y),
                    stroke, StrokeCap.Round
                )
            }
        }
        if (total != null) {
            Text(formatTimestamp(total), style = timeStyle, color = colors.soft)
        }
    }
}

private val CoverSize = 104.dp

@Composable
fun CustomActions(
    actions: SupportedActions,
    onActionSelected: (CustomAction) -> Unit,
    playerPackage: String?
) {
    val slots = 2

    for (i in 0 until min(actions.customActions.size, slots - 1)) {
        val action = actions.customActions[i]
        Tooltip(
            tooltipText = action.name.toString()
        ) {
            IconButton(
                onClick = {
                    onActionSelected(action)
                }
            ) {
                CustomActionIcon(action, playerPackage)
            }
        }
    }
    if (slots < actions.customActions.size) {
        var showOverflowMenu by remember { mutableStateOf(false) }
        Box {
            Tooltip(
                tooltipText = stringResource(R.string.action_more_actions)
            ) {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(
                        painterResource(R.drawable.more_vert_24px),
                        contentDescription = null
                    )
                }
            }
            DropdownMenuPopup(
                expanded = showOverflowMenu,
                onDismissRequest = { showOverflowMenu = false },
            ) {
                DropdownMenuGroup(
                    shapes = MenuDefaults.groupShapes(),
                ) {
                    for (i in slots - 1 until actions.customActions.size) {
                        val action = actions.customActions[i]
                        DropdownMenuItem(
                            shape =
                                if (actions.customActions.size == 1) MenuDefaults.standaloneItemShape
                                else when (i) {
                                    0 -> MenuDefaults.leadingItemShape
                                    actions.customActions.lastIndex -> MenuDefaults.trailingItemShape
                                    else -> MenuDefaults.middleItemShape
                                },
                            leadingIcon = {
                                CustomActionIcon(action, playerPackage)
                            },
                            text = {
                                Text(
                                    text = action.name.toString(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = {
                                onActionSelected(action)
                            }
                        )
                    }
                }
            }
        }
    } else if (slots == actions.customActions.size) {
        val action = actions.customActions.last()
        Tooltip(
            tooltipText = action.name.toString()
        ) {
            IconButton(
                onClick = {
                    onActionSelected(action)
                },
            ) {
                CustomActionIcon(action, playerPackage)
            }
        }
    }
}

@Composable
fun CustomActionIcon(action: CustomAction, playerPackage: String?) {
    val context = LocalContext.current
    val resources = remember(playerPackage) {
        playerPackage?.let {
            try {
                context.packageManager.getResourcesForApplication(it)
            } catch (e: PackageManager.NameNotFoundException) {
                null
            }
        }
    }

    val drawable = remember(action, resources) {
        if (resources != null) {
            try {
                ResourcesCompat.getDrawable(
                    resources, action.icon, null
                )
            } catch (e: Resources.NotFoundException) {
                null
            }
        } else {
            null
        }
    }

    val painter = rememberAsyncImagePainter(
        ImageRequest.Builder(context)
            .data(drawable)
            .crossfade(false)
            .placeholder(drawable)
            .build(),
    )
    Icon(
        painter = painter,
        contentDescription = null,
    )
}

@Composable
private fun NoData(onPlay: () -> Unit, colors: CoverColors) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.music_note_24px),
            contentDescription = null,
            tint = colors.soft,
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = stringResource(id = R.string.music_widget_no_data),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        PlayButton(false, colors, onPlay, Modifier.width(72.dp))
    }
}

@Suppress("DefaultLocale")
private fun formatTimestamp(timestamp: Long?): String {
    if (timestamp == null) return "--:--"

    val totalSeconds = timestamp / 1000
    val days = totalSeconds / 86_400
    val hours = (totalSeconds % 86_400) / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60

    return when {
        days > 0 -> String.format("%d:%02d:%02d:%02d", days, hours, minutes, seconds)
        hours > 0 -> String.format("%d:%02d:%02d", hours, minutes, seconds)
        else -> String.format("%d:%02d", minutes, seconds)
    }
}