package com.example.ui.components.timeline

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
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
    orientation: TimelineOrientation,
    fitMode: Boolean,
    zoomPercent: Int,
    snapMinutes: Int,
    startHour: Int,
    endHour: Int,
    canUndo: Boolean,
    onToggleOrientation: (TimelineOrientation) -> Unit,
    onToggleFitMode: (Boolean) -> Unit,
    onChangeZoomPercent: (Int) -> Unit,
    onToggleSnapMinutes: (Int) -> Unit,
    onChangeTimeRange: (Int, Int) -> Unit,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showZoomRow by remember { mutableStateOf(false) }
    var showRangeDialog by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                RoundedCornerShape(16.dp)
            )
            .testTag("timeline_toolbar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Orientation Toggle (Horizontal <-> Vertical)
                val isHorizontal = orientation == TimelineOrientation.HORIZONTAL
                FilterChip(
                    selected = true,
                    onClick = {
                        onToggleOrientation(
                            if (isHorizontal) TimelineOrientation.VERTICAL
                            else TimelineOrientation.HORIZONTAL
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (isHorizontal) Icons.Rounded.ViewAgenda else Icons.Rounded.ViewColumn,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isHorizontal) {
                                if (isArabic) "أفقي" else "Horizontal"
                            } else {
                                if (isArabic) "عمودي" else "Vertical"
                            },
                            maxLines = 1,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    modifier = Modifier.testTag("timeline_orientation_toggle")
                )

                // Fit Timeline Toggle
                FilterChip(
                    selected = fitMode,
                    onClick = {
                        onToggleFitMode(!fitMode)
                        if (fitMode) showZoomRow = true
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.FitScreen,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isArabic) "ملاءمة" else "Fit",
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("timeline_fit_toggle")
                )

                // Manual Zoom Pill
                FilterChip(
                    selected = !fitMode || showZoomRow,
                    onClick = { showZoomRow = !showZoomRow },
                    label = {
                        Text(
                            text = if (fitMode) {
                                if (isArabic) "تكبير" else "Zoom"
                            } else {
                                "$zoomPercent%"
                            },
                            fontFamily = if (fitMode) null else JetBrainsMonoFontFamily,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("timeline_zoom_button")
                )

                // Snap precision toggle (5m <-> 1m)
                val isFineSnap = snapMinutes <= 1
                FilterChip(
                    selected = isFineSnap,
                    onClick = { onToggleSnapMinutes(if (isFineSnap) 5 else 1) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Straighten,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isFineSnap) {
                                if (isArabic) "١ د" else "1m"
                            } else {
                                if (isArabic) "٥ د" else "5m"
                            },
                            fontFamily = JetBrainsMonoFontFamily,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("timeline_snap_toggle")
                )

                // Visible Time Range picker
                FilterChip(
                    selected = false,
                    onClick = { showRangeDialog = true },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = String.format("%02d–%02d", startHour, endHour),
                            fontFamily = JetBrainsMonoFontFamily,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("timeline_range_button")
                )

                // Undo action button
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

            // Expandable Manual Zoom Slider Row
            AnimatedVisibility(visible = showZoomRow || !fitMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f),
                            RoundedCornerShape(12.dp)
                        )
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
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Slider(
                        value = zoomPercent.toFloat(),
                        onValueChange = { onChangeZoomPercent(it.roundToInt()) },
                        valueRange = TimelineEngine.MIN_ZOOM_PERCENT.toFloat()..TimelineEngine.MAX_ZOOM_PERCENT.toFloat(),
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
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "$zoomPercent%",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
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
