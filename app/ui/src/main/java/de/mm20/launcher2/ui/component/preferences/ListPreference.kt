package de.mm20.launcher2.ui.component.preferences

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import de.mm20.launcher2.ui.R
import de.mm20.launcher2.ui.component.BottomDialog
import de.mm20.launcher2.ui.theme.card

@Composable
fun <T> ListPreference(
    title: String,
    @DrawableRes icon: Int? = null,
    iconPadding: Boolean = icon != null,
    items: List<ListPreferenceItem<T>>,
    value: T,
    summary: String? = items.firstOrNull { value == it.value }?.label,
    containerColor: Color = MaterialTheme.colorScheme.card,
    onValueChanged: (T) -> Unit,
    enabled: Boolean = true,
    itemLabel: @Composable RowScope.(item: ListPreferenceItem<T>) -> Unit = {
        Text(
            text = it.label,
        )
    }
) {
    var showDialog by remember { mutableStateOf(false) }
    Preference(
        title = title,
        summary = summary,
        icon = icon,
        iconPadding = iconPadding,
        enabled = enabled,
        containerColor = containerColor,
        onClick = {
            showDialog = true
        }
    )
    if (showDialog) {
        BottomDialog(
            title = title,
            onDismissRequest = { showDialog = false },
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
            ) {
                items(items) {
                    val selected = it.value == value
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(selected = selected, role = Role.RadioButton) {
                                onValueChanged(it.value)
                                showDialog = false
                            }
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 24.dp, vertical = 14.dp)
                    ) {
                        CompositionLocalProvider(
                            LocalTextStyle provides if (selected) {
                                MaterialTheme.typography.titleMediumEmphasized
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            LocalContentColor provides if (selected) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            itemLabel(it)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (selected) {
                            Icon(
                                painter = painterResource(R.drawable.check_24px),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(start = 16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

typealias ListPreferenceItem<T> = Pair<String, T>

inline val <T>ListPreferenceItem<T>.label: String
    get() = this.first

inline val <T>ListPreferenceItem<T>.value: T
    get() = this.second
