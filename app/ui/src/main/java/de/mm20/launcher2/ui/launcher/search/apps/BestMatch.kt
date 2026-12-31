package de.mm20.launcher2.ui.launcher.search.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mm20.launcher2.search.Application
import de.mm20.launcher2.ui.component.LauncherCard
import de.mm20.launcher2.ui.component.ShapedLauncherIcon
import de.mm20.launcher2.ui.ktx.toPixels
import de.mm20.launcher2.ui.launcher.search.common.SearchableItemVM
import de.mm20.launcher2.ui.launcher.search.common.grid.ItemPopup
import de.mm20.launcher2.ui.launcher.search.listItemViewModel

/**
 * La app que mejor coincide con lo escrito, en grande y con sus accesos directos a mano: buscar
 * "whats" ya deja abrir un chat sin pasar por la app.
 */
@Composable
fun BestMatch(app: Application, modifier: Modifier = Modifier) {
    val viewModel: SearchableItemVM = listItemViewModel(key = "search-${app.key}")
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val iconSize = BestMatchIcon.toPixels().toInt()

    LaunchedEffect(app, iconSize) { viewModel.init(app, iconSize) }

    val icon by viewModel.icon.collectAsStateWithLifecycle()
    val badge by viewModel.badge.collectAsStateWithLifecycle()
    val shortcuts by viewModel.children.collectAsStateWithLifecycle(emptyList())
    var bounds by remember { mutableStateOf(IntRect.Zero) }
    var showPopup by remember(app.key) { mutableStateOf(false) }

    LauncherCard(modifier = modifier.fillMaxWidth()) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .combinedClickable(
                        onClick = {
                            if (!viewModel.launch(context, bounds)) showPopup = true
                        },
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            showPopup = true
                        },
                    )
                    .padding(16.dp)
            ) {
                ShapedLauncherIcon(
                    size = BestMatchIcon,
                    icon = { icon },
                    badge = { badge },
                    modifier = Modifier.onGloballyPositioned {
                        bounds = it.boundsInWindow().roundToIntRect()
                    },
                )
                Text(
                    text = app.labelOverride ?: app.label,
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (shortcuts.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shortcuts, key = { it.key }) { shortcut ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f))
                                .clickable(role = Role.Button) {
                                    viewModel.launchChild(context, shortcut)
                                }
                                .padding(horizontal = 16.dp)
                        ) {
                            Text(
                                text = shortcut.labelOverride ?: shortcut.label,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPopup) {
        ItemPopup(origin = bounds, searchable = app, onDismissRequest = { showPopup = false })
    }
}

private val BestMatchIcon = 64.dp
