package com.oppzippy.openscq30.ui.devicesettings.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.oppzippy.openscq30.R
import com.oppzippy.openscq30.lib.bindings.translateCategoryId
import com.oppzippy.openscq30.lib.bindings.translateSettingId
import com.oppzippy.openscq30.lib.wrapper.MultiSelectWithRemoveCommandInner
import com.oppzippy.openscq30.lib.wrapper.Setting
import com.oppzippy.openscq30.lib.wrapper.Value
import com.oppzippy.openscq30.lib.wrapper.toValue
import com.oppzippy.openscq30.ui.devicesettings.batteryFraction
import com.oppzippy.openscq30.ui.devicesettings.buttonGestures
import com.oppzippy.openscq30.ui.devicesettings.composables.ReadOnlyEqualizer
import com.oppzippy.openscq30.ui.devicesettings.dashboardBatterySettingIds
import com.oppzippy.openscq30.ui.devicesettings.dashboardCards
import com.oppzippy.openscq30.ui.devicesettings.isCharging
import com.oppzippy.openscq30.ui.devicesettings.soundSwitchIds
import com.oppzippy.openscq30.ui.theme.StageTheme
import com.oppzippy.openscq30.ui.theme.stageAmber
import com.oppzippy.openscq30.ui.theme.stageBone
import com.oppzippy.openscq30.ui.utils.BatteryPill
import com.oppzippy.openscq30.ui.utils.DeviceArt
import com.oppzippy.openscq30.ui.utils.deviceKind
import com.oppzippy.openscq30.ui.utils.lightFrame
import com.oppzippy.openscq30.ui.utils.rainbow
import com.oppzippy.openscq30.ui.utils.readableAccent
import com.oppzippy.openscq30.ui.utils.rememberAnimationSeconds
import com.oppzippy.openscq30.ui.utils.throttledState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

private val cardShape = RoundedCornerShape(24.dp)

private typealias SetSettings = (List<Pair<String, Value>>) -> Unit

@Composable
fun DashboardScreen(
    model: String,
    settings: List<Pair<String, Setting>>,
    categoryIds: List<String>,
    setSettings: SetSettings,
    onOpenCategory: (categoryId: String) -> Unit,
) {
    val byId = settings.toMap()
    val lights = lightColors(byId)
    val accent by animateColorAsState(lights.firstOrNull()?.let { readableAccent(it) } ?: stageAmber)

    StageTheme(accent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Stage(model, byId, lights)

            // Playback sits above the volume slider, or on its own for devices without one
            if ("volume" !in byId) DashboardCardSurface { MediaControls() }

            dashboardCards(byId.keys, categoryIds).forEach { card ->
                when (card.categoryId ?: card.settingIds.first()) {
                    "equalizer", "presetEqualizerProfile" -> EqualizerCard(byId) { onOpenCategory("equalizer") }

                    "lights", "lightsEnabled", "lightsBrightness", "lightsMode" -> LightsCard(
                        byId,
                        setSettings,
                        onOpen = card.categoryId?.let { { onOpenCategory(it) } },
                    )

                    "dualConnections" -> DevicesCard(byId, setSettings)

                    "buttonConfiguration" -> ButtonsCard(byId, setSettings) {
                        LinkRow(translateCategoryId("buttonConfiguration")) { onOpenCategory("buttonConfiguration") }
                    }

                    else -> ControlsCard(card.settingIds, byId, setSettings) {
                        card.categoryId?.let { id -> LinkRow(translateCategoryId(id)) { onOpenCategory(id) } }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun DashboardCardSurface(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = cardShape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            content()
        }
    }
}

private fun lightColors(settings: Map<String, Setting>): List<Color> {
    if ((settings["lightsEnabled"] as? Setting.ToggleSetting)?.value != true) return emptyList()
    if (lightEffect(settings) == "Rainbow") return rainbow
    return (1..8).mapNotNull { index ->
        (settings["lightColor$index"] as? Setting.ColorPicker)?.let { Color(it.red, it.green, it.blue) }
    }.ifEmpty { rainbow }
}

private fun lightEffect(settings: Map<String, Setting>): String? = when (val mode = settings["lightsMode"]) {
    is Setting.SelectSetting -> mode.value
    is Setting.OptionalSelectSetting -> mode.value
    else -> null
}

/** The device itself, lit the way its lights are set, spilling that light into the room */
@Composable
private fun Stage(model: String, settings: Map<String, Setting>, lights: List<Color>) {
    val seconds = rememberAnimationSeconds()
    val playing by rememberIsPlaying()
    val effect = lightEffect(settings)
    val brightness = (settings["lightsBrightness"] as? Setting.I32RangeSetting)
        ?.let { it.value.toFloat() / it.setting.end }
        ?: 1f

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val frame = lightFrame(effect, seconds.value)
                val color = lights.firstOrNull()
                listOf(0.25f, 0.75f).forEach { x ->
                    val center = Offset(size.width * x, size.height * 0.45f)
                    drawCircle(
                        Brush.radialGradient(
                            listOf(
                                (color ?: stageBone).copy(
                                    alpha = if (color == null) 0.06f else 0.34f * frame.level * brightness,
                                ),
                                Color.Transparent,
                            ),
                            center,
                            size.width * 0.6f,
                        ),
                        size.width * 0.6f,
                        center,
                    )
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        DeviceArt(
            kind = deviceKind(model),
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            glow = lights,
            frame = { lightFrame(effect, seconds.value) },
            // two beats a second, which is the tempo of a lot of music
            beat = { if (playing) abs(sin(seconds.value * 2f * PI.toFloat())).pow(4) else 0f },
        )
        val ids = dashboardBatterySettingIds(settings.keys)
        if ("batteryLevelLeft" in ids || "batteryLevelRight" in ids) {
            EarbudBatteries(settings, ids)
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ids.forEach { settingId ->
                    val setting = settings[settingId] as? Setting.InformationSetting ?: return@forEach
                    val name = if (ids.size == 1) null else translateSettingId(settingId)
                    BatteryPill(name, setting.translatedValue, isCharging(settings, settingId))
                }
            }
        }
    }
}

/** What each touch on the earbuds does, laid out as the earbuds are worn so left and right are never mixed up */
@Composable
private fun ButtonsCard(settings: Map<String, Setting>, setSettings: SetSettings, footer: @Composable () -> Unit) {
    val gestureNames = mapOf(
        "SinglePress" to R.string.gesture_tap,
        "DoublePress" to R.string.gesture_double_tap,
        "TriplePress" to R.string.gesture_triple_tap,
        "LongPress" to R.string.gesture_hold,
    )
    DashboardCardSurface {
        val sided = buttonGestures.any { "left$it" in settings || "right$it" in settings }
        if (sided) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf(R.string.left_earbud, R.string.right_earbud).forEach {
                    Text(
                        stringResource(it),
                        Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        buttonGestures.forEach { gesture ->
            val ids = if (sided) {
                listOf("left$gesture", "right$gesture")
            } else {
                listOf(
                    if (gesture == "LongPress") "mfbLongPress" else gesture.replaceFirstChar(Char::lowercase),
                )
            }
            if (ids.none { it in settings }) return@forEach
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(stringResource(gestureNames.getValue(gesture)), style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ids.forEach { settingId ->
                        ActionPicker(settings[settingId], Modifier.weight(1f)) { setSettings(listOf(settingId to it)) }
                    }
                }
            }
        }
        footer()
    }
}

/** The action of one touch, changed from a menu that opens over it */
@Composable
private fun ActionPicker(setting: Setting?, modifier: Modifier, onChange: (Value) -> Unit) {
    val (select, current, optional) = when (setting) {
        is Setting.SelectSetting -> Triple(setting.setting, setting.value, false)

        is Setting.OptionalSelectSetting -> Triple(setting.setting, setting.value, true)

        else -> {
            Spacer(modifier)
            return
        }
    }
    var open by remember { mutableStateOf(false) }
    val label = select.options.indexOf(current).takeIf { it >= 0 }?.let { select.localizedOptions[it] }
        ?: stringResource(R.string.none)
    Box(modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .clickable { open = true }
                .padding(start = 14.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            Icon(
                painterResource(R.drawable.arrow_drop_down_24px),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            select.options.zip(select.localizedOptions).forEach { (option, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        open = false
                        onChange(if (optional) (option as String?).toValue() else option.toValue())
                    },
                )
            }
            if (optional) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.none)) },
                    onClick = {
                        open = false
                        onChange((null as String?).toValue())
                    },
                )
            }
        }
    }
}

/** Each earbud and the case with their own level, so that a low side is easy to spot */
@Composable
private fun EarbudBatteries(settings: Map<String, Setting>, ids: List<String>) {
    Row(
        modifier = Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ids.forEach { settingId ->
            val setting = settings[settingId] as? Setting.InformationSetting ?: return@forEach
            val fraction = batteryFraction(setting.translatedValue) ?: return@forEach
            val label = when (settingId) {
                "batteryLevelLeft" -> R.string.left_earbud
                "batteryLevelRight" -> R.string.right_earbud
                "caseBatteryLevel" -> R.string.charging_case
                else -> R.string.battery_label
            }
            BatteryTile(
                label = stringResource(label),
                percent = (fraction * 100).roundToInt(),
                charging = isCharging(settings, settingId),
            )
        }
    }
}

@Composable
private fun BatteryTile(label: String, percent: Int, charging: Boolean) {
    val color = if (!charging && percent <= 20) Color(0xFFFF8A80) else Color(0xFF7CF0A8)
    Column(
        modifier = Modifier
            .width(96.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color.White.copy(alpha = 0.1f))
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "$percent%",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.weight(1f),
            )
            if (charging) {
                Icon(
                    painterResource(R.drawable.bolt_24px),
                    contentDescription = stringResource(R.string.charging),
                    tint = color,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.2f)),
        ) {
            Box(
                Modifier
                    .fillMaxWidth(percent / 100f)
                    .height(6.dp)
                    .background(color),
            )
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f), maxLines = 1)
    }
}

@Composable
private fun ControlsCard(
    settingIds: List<String>,
    settings: Map<String, Setting>,
    setSettings: SetSettings,
    footer: @Composable () -> Unit,
) {
    val toggleIds = settingIds.filter { settings[it] is Setting.ToggleSetting }
    DashboardCardSurface {
        (settingIds - toggleIds.toSet()).forEach { settingId ->
            val setting = settings.getValue(settingId)
            val set = { value: Value -> setSettings(listOf(settingId to value)) }
            when (setting) {
                is Setting.I32RangeSetting -> {
                    if (settingId == "volume") MediaControls()
                    LargeSlider(
                        name = translateSettingId(settingId),
                        setting = setting,
                        icon = R.drawable.volume_down_24px,
                        onChange = { set(it.toValue()) },
                    )
                }

                is Setting.SelectSetting -> Chips(
                    name = translateSettingId(settingId),
                    options = setting.setting.options,
                    labels = setting.setting.localizedOptions,
                    selected = setting.value,
                    onSelect = { set(it.toValue()) },
                )

                else -> SettingControl(settingId, setting, setSettings)
            }
        }
        toggleIds.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { settingId ->
                    SquareToggle(
                        name = translateSettingId(settingId),
                        icon = when (settingId) {
                            "bassUp" -> R.drawable.bass_24px
                            "surroundSound" -> R.drawable.surround_24px
                            "gamingMode" -> R.drawable.gamepad_24px
                            in soundSwitchIds -> R.drawable.graphic_bars_24px
                            else -> R.drawable.bluetooth_24px
                        },
                        checked = (settings.getValue(settingId) as Setting.ToggleSetting).value,
                        onChange = { setSettings(listOf(settingId to it.toValue())) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        footer()
    }
}

/** A thick bar that is dragged, with its name and level written inside */
@Composable
private fun LargeSlider(name: String, setting: Setting.I32RangeSetting, icon: Int, onChange: (Int) -> Unit) {
    val range = setting.setting
    val (displayed, setDisplayed) = throttledState(value = setting.value, duration = 250, onValueChange = onChange)
    val fraction = (displayed - range.start).toFloat() / (range.end - range.start)
    val fill = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().height(64.dp)) {
        Box(
            Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .drawBehind { drawRect(fill, size = Size(size.width * fraction, size.height)) },
        ) {
            // Written twice and clipped, so that it can be read on both sides of the fill
            SliderLabel(name, icon, fraction, MaterialTheme.colorScheme.onSurface)
            SliderLabel(
                name,
                icon,
                fraction,
                MaterialTheme.colorScheme.onPrimary,
                Modifier
                    .drawWithContent { clipRect(right = size.width * fraction) { this@drawWithContent.drawContent() } }
                    .clearAndSetSemantics {},
            )
        }
        // An invisible slider on top handles touch and accessibility
        Slider(
            modifier = Modifier
                .fillMaxSize()
                .testTag("$name slider"),
            value = displayed.toFloat(),
            valueRange = range.start.toFloat()..range.end.toFloat(),
            onValueChange = { setDisplayed(it.roundToInt()) },
            colors = SliderDefaults.colors(
                thumbColor = Color.Transparent,
                activeTrackColor = Color.Transparent,
                inactiveTrackColor = Color.Transparent,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
            ),
        )
    }
}

@Composable
private fun SliderLabel(name: String, icon: Int, fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = color)
        Spacer(Modifier.width(12.dp))
        Text(name, Modifier.weight(1f), color = color, style = MaterialTheme.typography.titleMedium)
        Text(
            "${(fraction * 100).roundToInt()}%",
            color = color,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Light,
        )
    }
}

@Composable
private fun SquareToggle(
    name: String,
    icon: Int,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val background by animateColorAsState(if (checked) scheme.primary else scheme.surfaceContainerHighest)
    val content = if (checked) scheme.onPrimary else scheme.onSurface
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(background)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = content, modifier = Modifier.size(28.dp))
        Text(name, color = content, style = MaterialTheme.typography.titleMedium, maxLines = 1)
    }
}

@Composable
private fun ToggleTile(name: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Each effect is picked from a tile which shows how it moves */
@Composable
private fun EffectPicker(
    options: List<String>,
    labels: List<String>,
    selected: String?,
    colors: List<Color>,
    onEditColors: ((String) -> Unit)?,
    onSelect: (String) -> Unit,
) {
    val seconds = rememberAnimationSeconds()
    // only the selected effect's colors are known, so the others show what they last had
    if (selected != null && selected != "Rainbow" && colors.isNotEmpty() && colors != rainbow) {
        SideEffect { seenEffectColors[selected] = colors }
    }
    if (onEditColors != null) {
        Text(
            stringResource(R.string.hold_to_edit_colors),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    options.zip(labels).chunked(EFFECTS_PER_ROW).forEach { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { (option, label) ->
                val isSelected = option == selected
                val scheme = MaterialTheme.colorScheme
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) scheme.primaryContainer else scheme.surfaceContainerHighest)
                        .combinedClickable(
                            role = Role.RadioButton,
                            onLongClickLabel = stringResource(R.string.edit_colors),
                            // the rainbow has no colors to edit
                            onLongClick = onEditColors?.takeIf { option != "Rainbow" }?.let { { it(option) } },
                            onClick = { onSelect(option) },
                        )
                        .semantics { this.selected = isSelected }
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val ringColors = effectColors(option, colors.takeIf { isSelected })
                    Canvas(Modifier.size(40.dp)) {
                        val frame = lightFrame(option, seconds.value)
                        val stroke = 6.dp.toPx()
                        val brush = Brush.sweepGradient(
                            if (ringColors.size > 1) {
                                ringColors + ringColors.first()
                            } else {
                                listOf(ringColors[0], ringColors[0].copy(alpha = 0.25f), ringColors[0])
                            },
                        )
                        rotate(frame.rotation) {
                            drawCircle(
                                brush,
                                radius = (size.minDimension - stroke) / 2,
                                alpha = frame.level,
                                style = Stroke(stroke),
                            )
                        }
                    }
                    Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                }
            }
            repeat(EFFECTS_PER_ROW - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

private const val EFFECTS_PER_ROW = 4

private val seenEffectColors = mutableStateMapOf<String, List<Color>>()

private fun effectColors(effect: String, current: List<Color>?): List<Color> = when {
    effect == "Rainbow" -> rainbow
    !current.isNullOrEmpty() && current != rainbow -> current
    else -> seenEffectColors[effect] ?: signatureColors[effect] ?: listOf(stageAmber)
}

/** What each effect is shown in until its own colors have been seen */
private val signatureColors = mapOf(
    "Flash" to listOf(Color(0xFFFFFFFF)),
    "Flame" to listOf(Color(0xFFFF3D00), Color(0xFFFFC400)),
    "Lightning" to listOf(Color(0xFF7FB8FF), Color(0xFFFFFFFF)),
    "Energy" to listOf(Color(0xFF00E676), Color(0xFF00B0FF)),
    "Scan" to listOf(Color(0xFF00E5FF)),
    "Cyclone" to listOf(Color(0xFF7C4DFF), Color(0xFF00E5FF)),
    "Bounce" to listOf(Color(0xFFFF4081), Color(0xFFFFAB40)),
)

@Composable
private fun Chips(
    name: String,
    options: List<String>,
    labels: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
) {
    Column {
        Text(name, style = MaterialTheme.typography.labelLarge)
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.zip(labels).forEach { (option, label) ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(label) })
            }
        }
    }
}

@Composable
private fun LinkRow(text: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
        Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
    }
}

/** The phones and computers the device is connected to, and those it remembers */
@Composable
private fun DevicesCard(settings: Map<String, Setting>, setSettings: SetSettings) {
    var forgetting by remember { mutableStateOf<Pair<String, String>?>(null) }
    DashboardCardSurface {
        val enabled = settings["dualConnections"] as? Setting.ToggleSetting
        if (enabled != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .toggleable(value = enabled.value, role = Role.Switch) {
                        setSettings(listOf("dualConnections" to it.toValue()))
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text(translateSettingId("dualConnections"), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.dual_connections_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = enabled.value, onCheckedChange = null)
            }
        }

        val devices = settings["dualConnectionsDevices"] as? Setting.MultiSelectWithRemoveSetting
        if (devices == null || enabled?.value == false) return@DashboardCardSurface
        val playing = (settings["dualConnectionsPlayingDevice"] as? Setting.InformationSetting)?.value
        // the values are addresses, which tell apart devices with the same name
        val (connected, saved) = devices.setting.options.zip(devices.setting.localizedOptions)
            .partition { (address, _) -> address in devices.values }
        val hasFreeSlot = connected.size < MAX_CONNECTIONS
        fun setConnected(addresses: List<String>) = setSettings(listOf("dualConnectionsDevices" to addresses.toValue()))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            connected.forEach { (address, name) ->
                DeviceTile(name, address == playing, Modifier.weight(1f)) {
                    setConnected(devices.values - address)
                }
            }
            repeat(MAX_CONNECTIONS - connected.size) { FreeDeviceTile(Modifier.weight(1f)) }
        }

        if (saved.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    stringResource(if (hasFreeSlot) R.string.saved_devices else R.string.saved_devices_full),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                saved.forEach { (address, name) ->
                    SavedDeviceRow(
                        name = name,
                        canConnect = hasFreeSlot,
                        onConnect = { setConnected(devices.values + address) },
                        onForget = { forgetting = address to name },
                    )
                }
            }
        }
    }

    forgetting?.let { (address, name) ->
        AlertDialog(
            onDismissRequest = { forgetting = null },
            title = { Text(name) },
            text = { Text(stringResource(R.string.forget_device_prompt)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        setSettings(
                            listOf(
                                "dualConnectionsDevices" to
                                    MultiSelectWithRemoveCommandInner.Remove(address).toValue(),
                            ),
                        )
                        forgetting = null
                    },
                ) {
                    Text(stringResource(R.string.remove), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { forgetting = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

private const val MAX_CONNECTIONS = 2
private val deviceTileShape = RoundedCornerShape(22.dp)

/** A phone or computer that is connected, lit while its sound is playing */
@Composable
private fun DeviceTile(name: String, isPlaying: Boolean, modifier: Modifier, onDisconnect: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .height(124.dp)
            .clip(deviceTileShape)
            .background(if (isPlaying) scheme.secondaryContainer else scheme.surfaceContainerHighest)
            .then(if (isPlaying) Modifier.border(1.dp, scheme.primary, deviceTileShape) else Modifier)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(40.dp)
                    .background(if (isPlaying) scheme.primary else scheme.surfaceBright, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(
                        if (isPlaying) R.drawable.graphic_bars_24px else R.drawable.bluetooth_24px,
                    ),
                    contentDescription = null,
                    tint = if (isPlaying) scheme.onPrimary else scheme.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            FilledTonalIconButton(onClick = onDisconnect, modifier = Modifier.size(36.dp)) {
                Icon(
                    painterResource(R.drawable.link_off_24px),
                    contentDescription = stringResource(R.string.disconnect),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(if (isPlaying) R.string.playing else R.string.connected),
                style = MaterialTheme.typography.bodySmall,
                color = if (isPlaying) scheme.primary else scheme.onSurfaceVariant,
            )
        }
    }
}

/** The place of a device that could still be connected */
@Composable
private fun FreeDeviceTile(modifier: Modifier) {
    Box(
        modifier = modifier
            .height(124.dp)
            .border(1.dp, MaterialTheme.colorScheme.surfaceContainerHighest, deviceTileShape)
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            stringResource(R.string.free_connection),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** A device that is remembered but not connected */
@Composable
private fun SavedDeviceRow(name: String, canConnect: Boolean, onConnect: () -> Unit, onForget: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHighest, RoundedCornerShape(16.dp))
            .padding(start = 16.dp, top = 4.dp, end = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        TextButton(onClick = onConnect, enabled = canConnect) { Text(stringResource(R.string.connect)) }
        IconButton(onClick = onForget) {
            Icon(
                painterResource(R.drawable.close_24px),
                contentDescription = stringResource(R.string.remove),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun EqualizerCard(settings: Map<String, Setting>, onOpen: () -> Unit) {
    val preset = settings["presetEqualizerProfile"] as? Setting.PresetEqualizerProfileSelect
    val custom = settings["volumeAdjustments"] as? Setting.EqualizerSetting
    val presetIndex = preset?.select?.options?.indexOf(preset.value) ?: -1

    DashboardCardSurface(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                translateCategoryId("equalizer"),
                Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                if (presetIndex >= 0) {
                    preset!!.select.localizedOptions[presetIndex]
                } else {
                    stringResource(R.string.custom)
                },
                color = MaterialTheme.colorScheme.primary,
            )
        }
        val equalizer = preset?.equalizer ?: custom?.setting
        val values = if (presetIndex >= 0) preset!!.presets[presetIndex] else custom?.value
        if (equalizer != null && values != null) {
            ReadOnlyEqualizer(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                color = MaterialTheme.colorScheme.primary,
                bands = equalizer.bandHz,
                values = values,
                minValue = equalizer.min,
                maxValue = equalizer.max,
                fractionDigits = equalizer.fractionDigits,
                drawHorizontalGuide = false,
                strokeWidthDp = 3.dp,
            )
        }
    }
}

@Composable
private fun LightsCard(settings: Map<String, Setting>, setSettings: SetSettings, onOpen: (() -> Unit)?) {
    DashboardCardSurface {
        val enabled = settings["lightsEnabled"] as? Setting.ToggleSetting
        if (enabled != null) {
            ToggleTile(stringResource(R.string.lights), enabled.value) {
                setSettings(listOf("lightsEnabled" to it.toValue()))
            }
        }
        (settings["lightsBrightness"] as? Setting.I32RangeSetting)?.let { brightness ->
            LargeSlider(stringResource(R.string.brightness), brightness, R.drawable.light_mode_24px) {
                setSettings(listOf("lightsBrightness" to it.toValue()))
            }
        }
        val mode = settings["lightsMode"]
        val select = (mode as? Setting.SelectSetting)?.setting ?: (mode as? Setting.OptionalSelectSetting)?.setting
        if (select != null) {
            EffectPicker(
                options = select.options,
                labels = select.localizedOptions,
                selected = lightEffect(settings),
                colors = lightColors(settings),
                onEditColors = onOpen?.let { open ->
                    { effect ->
                        setSettings(listOf("lightsMode" to effect.toValue()))
                        open()
                    }
                },
                onSelect = { setSettings(listOf("lightsMode" to it.toValue())) },
            )
        }
        (settings["buttonLight"] as? Setting.ToggleSetting)?.let { buttonLight ->
            ToggleTile(translateSettingId("buttonLight"), buttonLight.value) {
                setSettings(listOf("buttonLight" to it.toValue()))
            }
        }
        if (onOpen != null && select == null) LinkRow(stringResource(R.string.colors_and_more), onOpen)
    }
}
