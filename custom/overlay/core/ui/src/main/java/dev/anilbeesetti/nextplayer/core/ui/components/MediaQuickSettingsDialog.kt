package dev.anilbeesetti.nextplayer.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import dev.anilbeesetti.nextplayer.core.model.MediaLayoutMode
import dev.anilbeesetti.nextplayer.core.model.Sort
import dev.anilbeesetti.nextplayer.core.ui.R
import dev.anilbeesetti.nextplayer.core.ui.designsystem.NextIcons

@Composable
fun MediaQuickSettingsDialog(
    layoutMode: MediaLayoutMode,
    sort: Sort,
    sortOptions: List<Sort.By>,
    onDismiss: () -> Unit,
    onConfirm: (MediaLayoutMode, Sort) -> Unit,
    dateLabel: Int = R.string.date,
) {
    var selectedLayout by remember { mutableStateOf(value = layoutMode) }
    var selectedSort by remember { mutableStateOf(value = sort) }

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
                MediaLayoutAndSortSettings(
                    layoutMode = selectedLayout,
                    sort = selectedSort,
                    onLayoutModeChange = { selectedLayout = it },
                    onSortChange = { selectedSort = it },
                    sortOptions = sortOptions,
                    dateLabel = dateLabel,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CancelButton(onClick = onDismiss)
                    Spacer(modifier = Modifier.width(8.dp))
                    DoneButton(onClick = {
                        onConfirm(
                            selectedLayout,
                            selectedSort,
                        )
                        onDismiss()
                    })
                }
            }
        }
    }
}

@Composable
fun MediaLayoutAndSortSettings(
    layoutMode: MediaLayoutMode,
    sort: Sort,
    onLayoutModeChange: (MediaLayoutMode) -> Unit,
    onSortChange: (Sort) -> Unit,
    sortOptions: List<Sort.By> =
        listOf(
            Sort.By.TITLE,
            Sort.By.LENGTH,
            Sort.By.DATE,
            Sort.By.SIZE,
            Sort.By.PATH,
        ),
    dateLabel: Int = R.string.date,
    showLayoutSection: Boolean = true,
) {
    if (showLayoutSection) {
        Text(
            text = stringResource(R.string.layout),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(bottom = 12.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MediaLayoutMode.entries.forEach { mode ->
                val isSelected = layoutMode == mode
                DialogIconOption(
                    label = stringResource(
                        id = if (mode == MediaLayoutMode.LIST) R.string.list else R.string.grid,
                    ),
                    icon = if (mode == MediaLayoutMode.LIST) {
                        NextIcons.ListView
                    } else {
                        NextIcons.GridView
                    },
                    selected = isSelected,
                    onClick = { onLayoutModeChange(mode) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        HorizontalDivider(
            modifier = Modifier.padding(vertical = 14.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )
    }

    MediaSortSection(
        sort = sort,
        sortOptions = sortOptions,
        dateLabel = dateLabel,
        onSortChange = onSortChange,
    )
}

@Composable
fun MediaSortSection(
    sort: Sort,
    onSortChange: (Sort) -> Unit,
    sortOptions: List<Sort.By> =
        listOf(
            Sort.By.TITLE,
            Sort.By.LENGTH,
            Sort.By.DATE,
            Sort.By.SIZE,
            Sort.By.PATH,
        ),
    dateLabel: Int = R.string.date,
) {
    Text(
        text = stringResource(R.string.sort),
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 12.dp),
    )

    val columns = if (sortOptions.size <= 4) sortOptions.size.coerceAtLeast(1) else 5
    val rows = sortOptions.chunked(columns)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                rowItems.forEach { by ->
                    val (label, icon) = when (by) {
                        Sort.By.TITLE -> R.string.title to NextIcons.Title
                        Sort.By.LENGTH -> R.string.duration to NextIcons.Length
                        Sort.By.DATE -> dateLabel to NextIcons.Calendar
                        Sort.By.SIZE -> R.string.size to NextIcons.Size
                        Sort.By.PATH -> R.string.location to NextIcons.Location
                    }
                    DialogIconOption(
                        label = stringResource(id = label),
                        icon = icon,
                        selected = sort.by == by,
                        onClick = { onSortChange(sort.copy(by = by)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(14.dp))

    SortOrderSegmentedBar(
        sort = sort,
        onOrderSelected = { order -> onSortChange(sort.copy(order = order)) },
    )
}

@Composable
fun DialogIconOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp),
        )
        Text(
            text = label,
            color = contentColor,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun SortOrderSegmentedBar(
    sort: Sort,
    onOrderSelected: (Sort.Order) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(8.dp)
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val primary = MaterialTheme.colorScheme.primary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(shape)
            .border(
                border = BorderStroke(1.dp, outlineColor),
                shape = shape,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Sort.Order.entries.forEachIndexed { index, order ->
            val isSelected = sort.order == order
            val ascending = order == Sort.Order.ASCENDING
            val label = when (sort.by) {
                Sort.By.TITLE, Sort.By.PATH -> if (ascending) R.string.a_z else R.string.z_a
                Sort.By.LENGTH -> if (ascending) R.string.shortest else R.string.longest
                Sort.By.SIZE -> if (ascending) R.string.smallest else R.string.largest
                Sort.By.DATE -> if (ascending) R.string.oldest else R.string.newest
            }
            val segmentShape = if (index == 0) {
                RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp)
            } else {
                RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp)
            }
            val tint = if (isSelected) primary else MaterialTheme.colorScheme.onSurfaceVariant

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(segmentShape)
                    .background(
                        color = if (isSelected) primary.copy(alpha = 0.12f) else Color.Transparent,
                    )
                    .then(
                        if (isSelected) {
                            Modifier.border(
                                border = BorderStroke(1.dp, primary),
                                shape = segmentShape,
                            )
                        } else {
                            Modifier
                        },
                    )
                    .clickable { onOrderSelected(order) },
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (ascending) {
                            NextIcons.ArrowUpward
                        } else {
                            NextIcons.ArrowDownward
                        },
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(id = label),
                        color = tint,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
