package dev.anilbeesetti.nextplayer.feature.videopicker.composables

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.anilbeesetti.nextplayer.core.model.ApplicationPreferences
import dev.anilbeesetti.nextplayer.core.model.MediaLayoutMode
import dev.anilbeesetti.nextplayer.core.model.MediaViewMode
import dev.anilbeesetti.nextplayer.core.model.Sort
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.components.CancelButton
import dev.anilbeesetti.nextplayer.core.ui.components.DialogIconOption
import dev.anilbeesetti.nextplayer.core.ui.components.DoneButton
import dev.anilbeesetti.nextplayer.core.ui.components.MediaSortSection
import dev.anilbeesetti.nextplayer.core.ui.components.NextDialogDefaults
import dev.anilbeesetti.nextplayer.core.ui.designsystem.NextIcons
import dev.anilbeesetti.nextplayer.feature.videopicker.extensions.name

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickSettingsDialog(
    applicationPreferences: ApplicationPreferences,
    onDismiss: () -> Unit,
    updatePreferences: (ApplicationPreferences) -> Unit,
) {
    var preferences by remember { mutableStateOf(value = applicationPreferences) }
    var fieldsExpanded by remember { mutableStateOf(value = false) }
    val chevronRotation by animateFloatAsState(
        targetValue = if (fieldsExpanded) 180f else 0f,
        label = "fields_chevron",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = NextDialogDefaults.dialogProperties,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(state = rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
            ) {
                // Row 1: Side-by-side View Mode & Layout (MX Player layout)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.view_mode),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(3f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.layout),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(2f),
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        modifier = Modifier.weight(3f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        MediaViewMode.entries.forEach { viewMode ->
                            val icon = when (viewMode) {
                                MediaViewMode.FOLDER_TREE -> NextIcons.Tree
                                MediaViewMode.FOLDERS -> NextIcons.Folder
                                MediaViewMode.VIDEOS -> NextIcons.Movie
                            }
                            DialogIconOption(
                                label = viewMode.name(),
                                icon = icon,
                                selected = preferences.mediaViewMode == viewMode,
                                onClick = {
                                    preferences = preferences.copy(mediaViewMode = viewMode)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    VerticalDivider(
                        modifier = Modifier
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .height(42.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                    )

                    Row(
                        modifier = Modifier.weight(2f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        MediaLayoutMode.entries.forEach { mode ->
                            DialogIconOption(
                                label = stringResource(
                                    id = if (mode == MediaLayoutMode.LIST) {
                                        R.string.list
                                    } else {
                                        R.string.grid
                                    },
                                ),
                                icon = if (mode == MediaLayoutMode.LIST) {
                                    NextIcons.ListView
                                } else {
                                    NextIcons.GridView
                                },
                                selected = preferences.mediaLayoutMode == mode,
                                onClick = {
                                    preferences = preferences.copy(mediaLayoutMode = mode)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                // Row 2: Sort icon grid + Ascending / Descending bar
                MediaSortSection(
                    sort = Sort(
                        preferences.sortBy,
                        preferences.sortOrder,
                    ),
                    onSortChange = {
                        preferences = preferences.copy(
                            sortBy = it.by,
                            sortOrder = it.order,
                        )
                    },
                )

                HorizontalDivider(
                    modifier = Modifier.padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                // Row 3: Expandable Fields accordion row (matches MX Player)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { fieldsExpanded = !fieldsExpanded }
                        .padding(vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.fields),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Icon(
                        imageVector = NextIcons.ExpandMore,
                        contentDescription = stringResource(R.string.fields),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.rotate(chevronRotation),
                    )
                }

                AnimatedVisibility(visible = fieldsExpanded) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight(align = Alignment.Top)
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FieldChip(
                            label = stringResource(id = R.string.duration),
                            selected = preferences.showDurationField,
                            onClick = {
                                preferences = preferences.copy(
                                    showDurationField = !preferences.showDurationField,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.folder_duration),
                            selected = preferences.showFolderDurationField,
                            onClick = {
                                preferences = preferences.copy(
                                    showFolderDurationField = !preferences.showFolderDurationField,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.extension),
                            selected = preferences.showExtensionField,
                            onClick = {
                                preferences = preferences.copy(
                                    showExtensionField = !preferences.showExtensionField,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.path),
                            selected = preferences.showPathField,
                            onClick = {
                                preferences = preferences.copy(
                                    showPathField = !preferences.showPathField,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.played_progress),
                            selected = preferences.showPlayedProgress,
                            onClick = {
                                preferences = preferences.copy(
                                    showPlayedProgress = !preferences.showPlayedProgress,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.resolution),
                            selected = preferences.showResolutionField,
                            onClick = {
                                preferences = preferences.copy(
                                    showResolutionField = !preferences.showResolutionField,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.size),
                            selected = preferences.showSizeField,
                            onClick = {
                                preferences = preferences.copy(
                                    showSizeField = !preferences.showSizeField,
                                )
                            },
                        )
                        FieldChip(
                            label = stringResource(id = R.string.thumbnail),
                            selected = preferences.showThumbnailField,
                            onClick = {
                                preferences = preferences.copy(
                                    showThumbnailField = !preferences.showThumbnailField,
                                )
                            },
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(8.dp))
                    DoneButton(
                        onClick = {
                            updatePreferences(preferences)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun FieldChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedIcon: ImageVector = NextIcons.CheckBox,
    unselectedIcon: ImageVector = NextIcons.CheckBoxOutline,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(text = label) },
        leadingIcon = {
            Icon(
                imageVector = if (selected) selectedIcon else unselectedIcon,
                contentDescription = "",
                modifier = Modifier.size(FilterChipDefaults.IconSize),
                tint = MaterialTheme.colorScheme.secondary,
            )
        },
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            selectedBorderWidth = 1.dp,
            selectedBorderColor = MaterialTheme.colorScheme.primary,
        ),
        modifier = modifier,
    )
}

@Preview
@Composable
fun QuickSettingsPreview() {
    Surface {
        QuickSettingsDialog(
            applicationPreferences = ApplicationPreferences(),
            onDismiss = {},
            updatePreferences = {},
        )
    }
}
