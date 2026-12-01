package com.zpi.slowomir.ui.screens.settings

import android.widget.Toast
import com.zpi.slowomir.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zpi.slowomir.overlay.ui.grid.GridType
import com.zpi.slowomir.ui.components.ScreenScaffold
import com.zpi.slowomir.utils.PreferencesManager
import com.zpi.slowomir.utils.Minus

@Composable
fun SettingsScreen(
    isOverlayEnabled: Boolean,
    onOverlayEnabledChange: (Boolean) -> Unit,
    isActionPredictionEnabled: Boolean,
    onActionPredictionEnabledChange: (Boolean) -> Unit,
    isMacroHistoryEnabled: Boolean,
    onMacroHistoryEnabledChange: (Boolean) -> Unit,
    onClearActivityHistory: () -> Unit,
    gridRows: Int,
    onGridRowsChange: (Int) -> Unit,
    gridCols: Int,
    onGridColsChange: (Int) -> Unit,
    gridType: GridType,
    onGridTypeChange: (GridType) -> Unit,
    invertedControls: Boolean,
    onInvertedControlsChange: (Boolean) -> Unit,
    onManagePermissionsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showClearActivityDialog by remember { mutableStateOf(false) }
    val clearDoneMessage = stringResource(R.string.settings_clear_activity_done)
    val scrollState = rememberScrollState()
    val stateOn = stringResource(R.string.settings_state_on)
    val stateOff = stringResource(R.string.settings_state_off)
    val overlayDescription = stringResource(R.string.settings_show_overlay)
    val invertedDescription = stringResource(R.string.settings_inverted_controls)

    ScreenScaffold(title = stringResource(R.string.settings_title), scrollState = scrollState, modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTitle(stringResource(R.string.settings_section_general))

            SettingsCard {
                val description = stringResource(R.string.permissions_manage_title)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(
                            role = Role.Button,
                            onClick = { onManagePermissionsClick() }
                        )
                        .clearAndSetSemantics {
                            contentDescription = description
                            role = Role.Button
                            onClick(label = null) { onManagePermissionsClick(); true }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTile(Icons.Rounded.Lock)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.permissions_manage_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SettingsCard {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = isOverlayEnabled,
                            role = Role.Switch,
                            onValueChange = onOverlayEnabledChange
                        )
                        .clearAndSetSemantics {
                            contentDescription = overlayDescription
                            stateDescription = if (isOverlayEnabled) stateOn else stateOff
                            role = Role.Switch
                            onClick(label = null) { onOverlayEnabledChange(!isOverlayEnabled); true }
                        }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconTile(Icons.Filled.Build)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        modifier = Modifier.weight(1f),
                        text = stringResource(R.string.settings_show_overlay),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.width(12.dp))

                    Switch(checked = isOverlayEnabled, onCheckedChange = null)
                }
            }

            SectionTitle(stringResource(R.string.settings_section_activity))

            SwitchSettingItem(
                title = stringResource(R.string.settings_action_prediction),
                subtitle = stringResource(R.string.settings_action_prediction_subtitle),
                icon = Icons.Filled.TouchApp,
                checked = isActionPredictionEnabled,
                onCheckedChange = onActionPredictionEnabledChange,
            )

            SwitchSettingItem(
                title = stringResource(R.string.settings_macro_history),
                subtitle = stringResource(R.string.settings_macro_history_subtitle),
                icon = Icons.AutoMirrored.Rounded.List,
                checked = isMacroHistoryEnabled,
                onCheckedChange = onMacroHistoryEnabledChange,
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val clearTitle = stringResource(R.string.settings_clear_activity)
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                role = Role.Button,
                                onClick = { showClearActivityDialog = true }
                            )
                            .clearAndSetSemantics {
                                contentDescription = clearTitle
                                role = Role.Button
                                onClick(label = null) { showClearActivityDialog = true; true }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTile(
                            icon = Icons.Rounded.Delete,
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            modifier = Modifier.weight(1f),
                            text = clearTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.settings_clear_activity_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            SectionTitle(stringResource(R.string.settings_section_gestures))

            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = invertedControls,
                                role = Role.Switch,
                                onValueChange = onInvertedControlsChange
                            )
                            .clearAndSetSemantics {
                                contentDescription = invertedDescription
                                stateDescription = if (invertedControls) stateOn else stateOff
                                role = Role.Switch
                                onClick(label = null) { onInvertedControlsChange(!invertedControls); true }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconTile(Icons.Filled.Build)
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            modifier = Modifier.weight(1f),
                            text = stringResource(R.string.settings_inverted_controls),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.width(12.dp))

                        Switch(checked = invertedControls, onCheckedChange = null)
                    }
                }
                Text(
                    text = stringResource(R.string.settings_inverted_controls_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            SectionTitle(stringResource(R.string.settings_section_grid))

            SettingsCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Stepper(
                        title = stringResource(R.string.settings_grid_rows),
                        value = gridRows,
                        onValueChange = onGridRowsChange
                    )
                    Stepper(
                        title = stringResource(R.string.settings_grid_cols),
                        value = gridCols,
                        onValueChange = onGridColsChange
                    )
                }
            }

            SettingsCard {
                Column(
                    modifier = Modifier
                        .padding(vertical = 6.dp)
                        .selectableGroup()
                ) {
                    Text(
                        text = stringResource(R.string.settings_grid_type),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .semantics { heading() }
                    )
                    GridType.entries.forEach { type ->
                        ChoiceRow(
                            label = type.label(),
                            selected = type == gridType,
                            onSelect = { onGridTypeChange(type) },
                            trailing = { GridTypePreview(type) }
                        )
                    }
                }
            }
        }

        if (showClearActivityDialog) {
            AlertDialog(
                onDismissRequest = { showClearActivityDialog = false },
                title = { Text(stringResource(R.string.settings_clear_activity_dialog_title)) },
                text = { Text(stringResource(R.string.settings_clear_activity_dialog_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showClearActivityDialog = false
                            onClearActivityHistory()
                            Toast.makeText(context, clearDoneMessage, Toast.LENGTH_SHORT).show()
                        }
                    ) {
                        Text(
                            text = stringResource(R.string.settings_clear_activity_confirm),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showClearActivityDialog = false }) {
                        Text(stringResource(R.string.settings_clear_activity_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun GridType.label(): String = when (this) {
    GridType.SINGLE -> stringResource(R.string.settings_grid_type_single)
    GridType.DASHED -> stringResource(R.string.settings_grid_type_dashed)
    GridType.CONTRAST -> stringResource(R.string.settings_grid_type_contrast)
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .padding(top = 8.dp)
            .semantics { heading() }
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        content()
    }
}

@Composable
private fun SwitchSettingItem(
    title: String,
    subtitle: String?,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val stateOn = stringResource(R.string.settings_state_on)
    val stateOff = stringResource(R.string.settings_state_off)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SettingsCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(
                        value = checked,
                        role = Role.Switch,
                        onValueChange = onCheckedChange
                    )
                    .clearAndSetSemantics {
                        contentDescription = title
                        stateDescription = if (checked) stateOn else stateOff
                        role = Role.Switch
                        onClick(label = null) { onCheckedChange(!checked); true }
                    }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconTile(icon)
                Spacer(modifier = Modifier.width(16.dp))
                Text(
                    modifier = Modifier.weight(1f),
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.width(12.dp))
                Switch(checked = checked, onCheckedChange = null)
            }
        }
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun IconTile(
    icon: ImageVector,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor
        )
    }
}

@Composable
private fun ChoiceRow(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    val description = label
    val stateText = if (selected) stringResource(R.string.settings_state_selected) else stringResource(R.string.settings_state_not_selected)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = stateText
                role = Role.RadioButton
                onClick(label = null) { onSelect(); true }
            }
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
private fun Stepper(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    val min = PreferencesManager.GRID_MIN
    val max = PreferencesManager.GRID_MAX
    val valueDescription = stringResource(R.string.settings_a11y_value, title, value)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.settings_range, min, max),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StepperButton(
                icon = Icons.Filled.Minus,
                description = stringResource(R.string.settings_a11y_decrease, title, value),
                enabled = value > min,
                onClick = { onValueChange(value - 1) }
            )

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 32.dp)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.semantics { contentDescription = valueDescription }
                )
            }

            StepperButtonReverse(
                icon = Icons.Filled.Add,
                description = stringResource(R.string.settings_a11y_increase, title, value),
                enabled = value < max,
                onClick = { onValueChange(value + 1) }
            )
        }
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = description }
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}
@Composable
private fun StepperButtonReverse(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        FilledTonalIconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(36.dp)
                .semantics { contentDescription = description }
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun GridTypePreview(type: GridType) {
    val background = Color(0xFF3A3A3A)
    Canvas(
        modifier = Modifier
            .size(width = 64.dp, height = 40.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(background)
            .semantics { contentDescription = "" }
    ) {
        val strokePx = 2.dp.toPx()
        val vertical = listOf(size.width / 3f, size.width * 2f / 3f)
        val horizontal = listOf(size.height / 2f)

        fun line(from: Offset, to: Offset) {
            when (type) {
                GridType.SINGLE -> drawLine(Color.Yellow, from, to, strokePx)
                GridType.DASHED -> drawLine(
                    Color.White, from, to, strokePx,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 7f))
                )

                GridType.CONTRAST -> {
                    drawLine(Color.Black, from, to, strokePx * 3f)
                    drawLine(Color.White, from, to, strokePx)
                }
            }
        }

        vertical.forEach { x -> line(Offset(x, 0f), Offset(x, size.height)) }
        horizontal.forEach { y -> line(Offset(0f, y), Offset(size.width, y)) }
    }
}
