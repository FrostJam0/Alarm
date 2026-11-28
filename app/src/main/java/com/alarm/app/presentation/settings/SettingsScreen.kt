package com.alarm.app.presentation.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.alarm.app.core.constants.AlarmConstants
import com.alarm.app.domain.model.AnimationFeel
import com.alarm.app.domain.model.AppSettings
import com.alarm.app.domain.model.GlassStyle
import com.alarm.app.domain.usecase.guard.ReflectiveSentenceLibrary
import com.alarm.app.presentation.components.LiquidGlassAmbientBackdrop
import com.alarm.app.presentation.components.LiquidGlassSurface
import com.alarm.app.presentation.components.formatAlarmTime
import com.alarm.app.presentation.components.keyboard.AppTextField
import com.alarm.app.presentation.components.keyboard.LocalAppKeyboardHeightDp
import com.alarm.app.presentation.ringing.RingingActivity
import com.alarm.app.presentation.theme.HairlineBorder
import com.alarm.app.presentation.theme.HairlineBorderActive
import com.alarm.app.presentation.theme.ObsidianSurface
import com.alarm.app.presentation.theme.ObsidianSurfaceElevated
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Minimalist dark settings screen exposing dismissal parameters, backup alarm guard rules,
 * appearance options, and Liquid Glass ringing visuals with live & full-window preview.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val context = LocalContext.current
    val keyboardHeightDp = LocalAppKeyboardHeightDp.current

    var windowInput by remember(settings.backupGuardWindowMinutes) {
        mutableStateOf(settings.backupGuardWindowMinutes.toString())
    }
    var tapInput by remember(settings.emergencyTapCount) {
        mutableStateOf(settings.emergencyTapCount.toString())
    }
    var sliderTapCount by remember(settings.emergencyTapCount) {
        mutableFloatStateOf(settings.emergencyTapCount.toFloat())
    }
    var sliderHoldMs by remember(settings.qrHoldDurationMs) {
        mutableFloatStateOf(settings.qrHoldDurationMs.toFloat())
    }
    var sliderBlurDp by remember(settings.glassBlurDp) {
        mutableFloatStateOf(settings.glassBlurDp)
    }
    var sliderOpacity by remember(settings.glassOpacity) {
        mutableFloatStateOf(settings.glassOpacity)
    }
    var sliderBorderGlow by remember(settings.glassBorderGlow) {
        mutableFloatStateOf(settings.glassBorderGlow)
    }
    var sampleSentence by remember {
        mutableStateOf(ReflectiveSentenceLibrary.sentences.first())
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 16.dp + keyboardHeightDp
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                SettingsSectionCard(title = "Dismissal Rules") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Emergency dismiss taps",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Moving button taps required when skipping QR scan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StepperButton(label = "-") {
                                viewModel.setEmergencyTapCount(settings.emergencyTapCount - 5)
                            }
                            Text(
                                text = "${sliderTapCount.roundToInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )
                            StepperButton(label = "+") {
                                viewModel.setEmergencyTapCount(settings.emergencyTapCount + 5)
                            }
                        }
                    }

                    Slider(
                        value = sliderTapCount,
                        onValueChange = {
                            sliderTapCount = it
                            tapInput = it.roundToInt().toString()
                        },
                        onValueChangeFinished = {
                            viewModel.setEmergencyTapCount(sliderTapCount.roundToInt())
                        },
                        valueRange = AppSettings.MIN_EMERGENCY_TAPS.toFloat()..AppSettings.MAX_EMERGENCY_TAPS.toFloat(),
                        colors = minimalSliderColors()
                    )

                    AppTextField(
                        value = tapInput,
                        onValueChange = { raw ->
                            val filtered = raw.filter { it.isDigit() }
                            tapInput = filtered
                            filtered.toIntOrNull()?.let { parsed ->
                                if (parsed in AppSettings.MIN_EMERGENCY_TAPS..AppSettings.MAX_EMERGENCY_TAPS) {
                                    viewModel.setEmergencyTapCount(parsed)
                                }
                            }
                        },
                        label = {
                            Text(
                                "Exact tap count (${AppSettings.MIN_EMERGENCY_TAPS}-${AppSettings.MAX_EMERGENCY_TAPS})"
                            )
                        },
                        numericOnly = true,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = HairlineBorder
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "QR scan hold duration",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Continuous camera lock time required to dismiss",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = String.format(Locale.US, "%.1fs", sliderHoldMs / 1000f),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    Slider(
                        value = sliderHoldMs,
                        onValueChange = { value ->
                            sliderHoldMs = ((value / 200f).roundToInt() * 200f)
                        },
                        onValueChangeFinished = {
                            viewModel.setQrHoldDurationMs(sliderHoldMs.toLong())
                        },
                        valueRange = AppSettings.MIN_QR_HOLD_MS.toFloat()..AppSettings.MAX_QR_HOLD_MS.toFloat(),
                        colors = minimalSliderColors()
                    )
                }
            }

            item {
                SettingsSectionCard(title = "Backup Alarm Guard") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Metacognitive typing challenge",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Require a case-sensitive reflective sentence before closing or deleting a nearby backup alarm",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = settings.backupGuardEnabled,
                            onCheckedChange = viewModel::setBackupGuardEnabled
                        )
                    }

                    AnimatedVisibility(
                        visible = settings.backupGuardEnabled,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(modifier = Modifier.padding(top = 12.dp)) {
                            AppTextField(
                                value = windowInput,
                                onValueChange = { raw ->
                                    val filtered = raw.filter { it.isDigit() }
                                    windowInput = filtered
                                    filtered.toIntOrNull()?.let { parsed ->
                                        if (parsed in AppSettings.MIN_BACKUP_WINDOW_MIN..AppSettings.MAX_BACKUP_WINDOW_MIN) {
                                            viewModel.setBackupGuardWindowMinutes(parsed)
                                        }
                                    }
                                },
                                label = { Text("Protection window (minutes)") },
                                supportingText = {
                                    Text(
                                        "Active when an alarm is within ${settings.backupGuardWindowMinutes} min after a preceding enabled or recently rung alarm"
                                    )
                                },
                                numericOnly = true,
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(5, 10, 15, 30, 45).forEach { mins ->
                                    FilterChip(
                                        selected = settings.backupGuardWindowMinutes == mins,
                                        onClick = { viewModel.setBackupGuardWindowMinutes(mins) },
                                        label = { Text("${mins}m") },
                                        colors = minimalChipColors()
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Surface(
                                color = ObsidianSurfaceElevated,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, HairlineBorder)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Sample prompt (${ReflectiveSentenceLibrary.sentences.size} phrases)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        IconButton(
                                            onClick = {
                                                sampleSentence = ReflectiveSentenceLibrary.randomSentence(sampleSentence)
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Refresh,
                                                contentDescription = "Cycle sample sentence",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "\"$sampleSentence\"",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(title = "App Appearance") {
                    SettingsToggleRow(
                        title = "OLED true black",
                        subtitle = "Pure #000000 backdrop across the app",
                        checked = settings.oledTrueBlack,
                        onCheckedChange = viewModel::setOledTrueBlack
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = HairlineBorder
                    )

                    SettingsToggleRow(
                        title = "24-hour clock",
                        subtitle = "Preview: ${formatAlarmTime(7, 30, settings.use24HourFormat)}",
                        checked = settings.use24HourFormat,
                        onCheckedChange = viewModel::setUse24HourFormat
                    )

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = HairlineBorder
                    )

                    Text(
                        text = "Animation feel",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AnimationFeel.entries.forEach { feel ->
                            FilterChip(
                                selected = settings.animationFeel == feel,
                                onClick = { viewModel.setAnimationFeel(feel) },
                                label = { Text(feel.label) },
                                colors = minimalChipColors()
                            )
                        }
                    }
                }
            }

            item {
                SettingsSectionCard(title = "Ringing Screen · Liquid Glass") {
                    Text(
                        text = "Glass finish",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStyle.entries.forEach { style ->
                            FilterChip(
                                selected = settings.glassStyle == style,
                                onClick = { viewModel.setGlassStyle(style) },
                                label = { Text(style.label) },
                                colors = minimalChipColors()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Live inline Liquid Glass miniature preview synced to local slider state at 120fps
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .border(1.dp, HairlineBorder, RoundedCornerShape(18.dp))
                    ) {
                        LiquidGlassAmbientBackdrop(
                            glassStyle = settings.glassStyle,
                            blurDp = sliderBlurDp
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp),
                                shape = RoundedCornerShape(12.dp),
                                glassStyle = settings.glassStyle,
                                glassOpacity = sliderOpacity,
                                borderGlow = sliderBorderGlow,
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (settings.showRingingClock) {
                                        "MORNING · ${formatAlarmTime(7, 0, settings.use24HourFormat)}"
                                    } else {
                                        "MORNING"
                                    },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    letterSpacing = 2.sp
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .fillMaxSize(),
                                    shape = RoundedCornerShape(14.dp),
                                    glassStyle = settings.glassStyle,
                                    glassOpacity = sliderOpacity,
                                    borderGlow = sliderBorderGlow,
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "QR Scanner",
                                        color = Color.White.copy(alpha = 0.78f),
                                        fontSize = 11.sp
                                    )
                                }
                                LiquidGlassSurface(
                                    modifier = Modifier
                                        .weight(0.8f)
                                        .fillMaxSize(),
                                    shape = RoundedCornerShape(14.dp),
                                    glassStyle = settings.glassStyle,
                                    glassOpacity = sliderOpacity,
                                    borderGlow = sliderBorderGlow,
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "0/${sliderTapCount.roundToInt()}",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    LabeledSlider(
                        label = "Backdrop blur",
                        valueLabel = "${sliderBlurDp.roundToInt()} dp",
                        value = sliderBlurDp,
                        valueRange = 0f..40f,
                        onValueChange = { sliderBlurDp = it },
                        onValueChangeFinished = { viewModel.setGlassBlurDp(sliderBlurDp) }
                    )

                    LabeledSlider(
                        label = "Glass opacity",
                        valueLabel = "${(sliderOpacity * 100).roundToInt()}%",
                        value = sliderOpacity,
                        valueRange = 0.04f..0.40f,
                        onValueChange = { sliderOpacity = it },
                        onValueChangeFinished = { viewModel.setGlassOpacity(sliderOpacity) }
                    )

                    LabeledSlider(
                        label = "Specular border glow",
                        valueLabel = "${(sliderBorderGlow * 100).roundToInt()}%",
                        value = sliderBorderGlow,
                        valueRange = 0.08f..0.80f,
                        onValueChange = { sliderBorderGlow = it },
                        onValueChangeFinished = { viewModel.setGlassBorderGlow(sliderBorderGlow) }
                    )

                    SettingsToggleRow(
                        title = "Show live clock in header",
                        subtitle = "Displays current time alongside alarm label",
                        checked = settings.showRingingClock,
                        onCheckedChange = viewModel::setShowRingingClock
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                val intent = Intent(context, RingingActivity::class.java).apply {
                                    putExtra(AlarmConstants.EXTRA_IS_PREVIEW, true)
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview Ringing Screen")
                        }

                        OutlinedButton(
                            onClick = viewModel::resetVisualDefaults,
                            border = BorderStroke(1.dp, HairlineBorderActive)
                        ) {
                            Text("Reset")
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HairlineBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                letterSpacing = 1.2.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = minimalSliderColors()
        )
    }
}

@Composable
private fun StepperButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = ObsidianSurfaceElevated,
        border = BorderStroke(1.dp, HairlineBorderActive)
    ) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            if (label == "+") {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Increase",
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
private fun minimalSliderColors() = SliderDefaults.colors(
    thumbColor = MaterialTheme.colorScheme.primary,
    activeTrackColor = MaterialTheme.colorScheme.primary,
    inactiveTrackColor = HairlineBorderActive
)

@Composable
private fun minimalChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    containerColor = ObsidianSurfaceElevated,
    labelColor = MaterialTheme.colorScheme.onSurface
)
