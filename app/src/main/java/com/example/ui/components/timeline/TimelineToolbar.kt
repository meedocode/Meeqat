package com.example.ui.components.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.TimelineEngine
import com.example.model.TimelineOrientation
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun TimelineToolbar(
    isArabic: Boolean,
    palette: TimelinePalette,
    orientation: TimelineOrientation,
    isEditMode: Boolean,
    fitMode: Boolean,
    zoomPercent: Int,
    snapMinutes: Int,
    startHour: Int,
    endHour: Int,
    canUndo: Boolean,
    onToggleOrientation: (TimelineOrientation) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
    onToggleFitMode: (Boolean) -> Unit,
    onChangeZoomPercent: (Int) -> Unit,
    onToggleSnapMinutes: (Int) -> Unit,
    onChangeTimeRange: (Int, Int) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showZoomRow by remember { mutableStateOf(false) }
    var showRangeDialog by remember { mutableStateOf(false) }
    val isHorizontal = orientation == TimelineOrientation.HORIZONTAL
    val isFineSnap = snapMinutes <= 1

    Surface(
        color = palette.toolbarSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, palette.cardBorder, RoundedCornerShape(16.dp))
            .testTag("timeline_toolbar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Prominent Orientation Pair + Gold-Highlighted Edit Mode Toggle + Undo
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolbarPillButton(
                    text = if (isArabic) "عرض أفقي" else "Horizontal",
                    icon = Icons.Rounded.ViewAgenda,
                    selected = isHorizontal,
                    palette = palette,
                    onClick = { onToggleOrientation(TimelineOrientation.HORIZONTAL) },
                    modifier = Modifier.testTag("timeline_orientation_horizontal")
                )

                ToolbarPillButton(
                    text = if (isArabic) "عرض عمودي" else "Vertical",
                    icon = Icons.Rounded.ViewColumn,
                    selected = !isHorizontal,
                    palette = palette,
                    onClick = { onToggleOrientation(TimelineOrientation.VERTICAL) },
                    modifier = Modifier.testTag("timeline_orientation_vertical")
                )

                // Prominent Edit Mode toggle (gold border/glow when active, calm when normal)
                ToolbarPillButton(
                    text = if (isEditMode) {
                        if (isArabic) "إنهاء التعديل" else "Done Editing"
                    } else {
                        if (isArabic) "وضع التعديل" else "Edit Mode"
                    },
                    icon = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                    selected = isEditMode,
                    useStrongEditStyle = true,
                    palette = palette,
                    onClick = { onToggleEditMode(!isEditMode) },
                    modifier = Modifier.testTag("timeline_edit_mode_toggle")
                )

                if (canUndo) {
                    FilledTonalIconButton(
                        onClick = onUndo,
                        modifier = Modifier.testTag("timeline_undo_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = if (isArabic) "تراجع" else "Undo",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Row 2: Fit Timeline, Manual Zoom, Snap Precision (5m/1m), Hour Range
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolbarPillButton(
                    text = if (isArabic) "ملاءمة" else "Fit",
                    icon = Icons.Rounded.FitScreen,
                    selected = fitMode,
                    palette = palette,
                    onClick = {
                        onToggleFitMode(!fitMode)
                        if (fitMode) showZoomRow = true
                    },
                    modifier = Modifier.testTag("timeline_fit_toggle")
                )

                ToolbarPillButton(
                    text = if (fitMode) {
                        if (isArabic) "تكبير" else "Zoom"
                    } else {
                        "$zoomPercent%"
                    },
                    icon = Icons.Rounded.ZoomIn,
                    selected = !fitMode || showZoomRow,
                    palette = palette,
                    mono = !fitMode,
                    onClick = { showZoomRow = !showZoomRow },
                    modifier = Modifier.testTag("timeline_zoom_button")
                )

                ToolbarPillButton(
                    text = if (isFineSnap) {
                        if (isArabic) "١ د" else "1m"
                    } else {
                        if (isArabic) "٥ د" else "5m"
                    },
                    icon = Icons.Rounded.Straighten,
                    selected = isFineSnap,
                    palette = palette,
                    mono = true,
                    onClick = { onToggleSnapMinutes(if (isFineSnap) 5 else 1) },
                    modifier = Modifier.testTag("timeline_snap_toggle")
                )

                ToolbarPillButton(
                    text = String.format("%02d–%02d", startHour, endHour),
                    icon = Icons.Rounded.Schedule,
                    selected = false,
                    palette = palette,
                    mono = true,
                    onClick = { showRangeDialog = true },
                    modifier = Modifier.testTag("timeline_range_button")
                )
            }

            // Expandable Zoom Slider Row
            AnimatedVisibility(visible = showZoomRow || !fitMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.toolbarChipBg, RoundedCornerShape(12.dp))
                        .border(1.dp, palette.toolbarChipBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            onChangeZoomPercent(
                                (zoomPercent - 25).coerceAtLeast(TimelineEngine.MIN_ZOOM_PERCENT)
                            )
                        },
                        modifier = Modifier.testTag("timeline_zoom_out")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = if (isArabic) "تصغير" else "Zoom out",
                            tint = if (palette.isDark) palette.secondaryText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Slider(
                        value = zoomPercent.toFloat(),
                        onValueChange = { onChangeZoomPercent(it.roundToInt()) },
                        valueRange = TimelineEngine.MIN_ZOOM_PERCENT.toFloat()..TimelineEngine.MAX_ZOOM_PERCENT.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = palette.editModeAccent,
                            activeTrackColor = palette.editModeAccent,
                            inactiveTrackColor = palette.toolbarChipBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("timeline_zoom_slider")
                    )

                    IconButton(
                        onClick = {
                            onChangeZoomPercent(
                                (zoomPercent + 25).coerceAtMost(TimelineEngine.MAX_ZOOM_PERCENT)
                            )
                        },
                        modifier = Modifier.testTag("timeline_zoom_in")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = if (isArabic) "تكبير" else "Zoom in",
                            tint = if (palette.isDark) palette.secondaryText else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "$zoomPercent%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.editModeAccent,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                }
            }
        }
    }

    if (showRangeDialog) {
        var tempStart by remember { mutableIntStateOf(startHour) }
        var tempEnd by remember { mutableIntStateOf(endHour) }
        AlertDialog(
            onDismissRequest = { showRangeDialog = false },
            title = {
                Text(if (isArabic) "نطاق الساعات المعروض" else "Visible Hour Range")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "البداية" else "Start")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (tempStart > 0) tempStart-- }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null)
                            }
                            Text(
                                text = String.format("%02d:00", tempStart),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (tempStart < tempEnd - 1) tempStart++ }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(if (isArabic) "النهاية" else "End")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (tempEnd > tempStart + 1) tempEnd-- }
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = null)
                            }
                            Text(
                                text = String.format("%02d:00", tempEnd),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (tempEnd < 24) tempEnd++ }
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onChangeTimeRange(tempStart, tempEnd)
                        showRangeDialog = false
                    }
                ) {
                    Text(if (isArabic) "تطبيق" else "Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRangeDialog = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        )
    }
}

@Composable
private fun ToolbarPillButton(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    palette: TimelinePalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    useStrongEditStyle: Boolean = false,
    mono: Boolean = false
) {
    val bg: Color
    val border: Color
    val fg: Color
    if (selected) {
        bg = palette.toolbarActiveBg
        border = palette.toolbarActiveBorder
        fg = palette.toolbarActiveText
    } else if (useStrongEditStyle) {
        bg = palette.toolbarChipBg
        border = palette.editModeBorder.copy(alpha = 0.55f)
        fg = if (palette.isDark) palette.prayerPinGold else palette.editModeAccent
    } else {
        bg = palette.toolbarChipBg
        border = palette.toolbarChipBorder
        fg = if (palette.isDark) palette.secondaryText else MaterialTheme.colorScheme.onSurface
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(12.dp))
                .background(bg)
                .border(
                    width = if (selected || useStrongEditStyle) 1.3.dp else 1.dp,
                    color = border,
                    shape = RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 11.dp, vertical = 7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = text,
                fontFamily = if (mono) JetBrainsMonoFontFamily else null,
                fontSize = 12.sp,
                fontWeight = if (selected || useStrongEditStyle) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1
            )
        }
    }
}
