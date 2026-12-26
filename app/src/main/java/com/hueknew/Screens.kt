package com.hueknew

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun Page(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) { content() }
}

// ---------------------------------------------------------------- Wheel

@Composable
fun WheelScreen(
    state: UiState, onRoll: () -> Unit, onPick: (Category) -> Unit, onOpenBank: () -> Unit,
) = Page {
    // The die tumbles for a moment before it settles; 0 is a blank face.
    var settled by rememberSaveable { mutableIntStateOf(state.rolls) }
    var face by remember { mutableIntStateOf(state.roll) }
    LaunchedEffect(state.rolls, state.roll) {
        if (state.rolls != settled) {
            repeat(7) {
                face = (1..6).filter { it != face }.random()
                delay(70)
            }
            settled = state.rolls
        }
        face = state.roll
    }
    val hint = when {
        state.rolls != settled -> "Rolling…"
        state.roll == 0 -> "Roll, move, then pick a color."
        else -> "You rolled a ${state.roll}. Now pick a color."
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wheel = minOf(maxWidth - 24.dp, maxHeight - 32.dp, 560.dp)
        if (maxWidth > maxHeight) {
            Row(Modifier.fillMaxSize().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Wheel(state, onPick, wheel)
                Column(
                    Modifier.weight(1f).padding(start = 24.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    Title(hint)
                    Dice(face, onRoll)
                    ScoreRow(state)
                    OutlinedButton(onOpenBank) { Text("Question bank") }
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight).padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Title(hint, Modifier.fillMaxWidth().padding(horizontal = 24.dp))
                Wheel(state, onPick, wheel, Modifier.padding(vertical = 16.dp))
                Dice(face, onRoll)
                Spacer(Modifier.height(24.dp))
                ScoreRow(state, Modifier.widthIn(max = 480.dp).padding(horizontal = 16.dp))
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onOpenBank) { Text("Question bank") }
            }
        }
    }
}

@Composable
private fun Title(hint: String, modifier: Modifier = Modifier) = Column(modifier) {
    Text(
        "Hue Knew",
        Modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.onBackground,
        style = MaterialTheme.typography.displaySmall,
        fontWeight = FontWeight.Black,
    )
    Text(
        hint,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/** Where the dots go for each face, on a 3 by 3 grid numbered left to right, top to bottom. */
private val pips = listOf(
    emptyList(), listOf(4), listOf(2, 6), listOf(2, 4, 6),
    listOf(0, 2, 6, 8), listOf(0, 2, 4, 6, 8), listOf(0, 2, 3, 5, 6, 8),
)

@Composable
private fun Dice(face: Int, onRoll: () -> Unit) = Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(16.dp),
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val paper = MaterialTheme.colorScheme.surfaceContainerHigh
    Canvas(Modifier.size(60.dp).clearAndSetSemantics { }) {
        val edge = 2.dp.toPx()
        val corner = CornerRadius(14.dp.toPx())
        drawRoundRect(paper, cornerRadius = corner)
        drawRoundRect(
            ink, Offset(edge / 2, edge / 2), Size(size.width - edge, size.height - edge),
            corner, Stroke(edge),
        )
        pips[face].forEach {
            drawCircle(ink, 5.dp.toPx(), Offset(size.width * (1 + it % 3) / 4, size.height * (1 + it / 3) / 4))
        }
    }
    Button(onRoll, Modifier.heightIn(min = 52.dp)) {
        Text("Roll the die", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

private const val SWEEP = 60f

private val wedgeShapes = Category.entries.associateWith { category ->
    GenericShape { size, _ ->
        moveTo(size.width / 2, size.height / 2)
        arcTo(Rect(0f, 0f, size.width, size.height), -90f + SWEEP * category.ordinal, SWEEP, false)
        close()
    }
}

@Composable
private fun Wheel(
    state: UiState,
    onPick: (Category) -> Unit,
    size: Dp,
    modifier: Modifier = Modifier,
) = Box(modifier.size(size), contentAlignment = Alignment.Center) {
    val diameter = size - 24.dp
    Category.entries.forEach { category ->
        val interactions = remember { MutableInteractionSource() }
        val pressed by interactions.collectIsPressedAsState()
        // Each wedge sits slightly out from the center; pressing pulls it out further.
        val out by animateDpAsState(if (pressed) 12.dp else 4.dp, label = "wedge")
        val angle = Math.toRadians(-90.0 + SWEEP * (category.ordinal + 0.5))
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        val fresh = state.tallies[category]?.fresh ?: 0

        Box(
            Modifier.offset { IntOffset((out * dx).roundToPx(), (out * dy).roundToPx()) }
                .size(diameter)
                .clearAndSetSemantics { }
                .clip(wedgeShapes.getValue(category))
                .background(category.color)
                .clickable(interactions, indication = null) { onPick(category) },
        )
        // The label carries the accessibility action so screen readers get a sensible touch area.
        Column(
            Modifier.offset(diameter * 0.33f * dx, diameter * 0.33f * dy)
                .width(diameter * 0.29f)
                .clearAndSetSemantics {
                    contentDescription = "${category.colorName}, ${category.topic}, $fresh unseen questions"
                    role = Role.Button
                    onClick("Get a question") { onPick(category); true }
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BasicText(
                // Two-word topics break after the ampersand, never in the middle of a word.
                category.topic.replace(" & ", " &\n"),
                style = TextStyle(
                    color = category.onColor, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center,
                ),
                maxLines = if ('&' in category.topic) 2 else 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 18.sp),
            )
            Text("$fresh left", color = category.onColor, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ScoreRow(state: UiState, modifier: Modifier = Modifier) = Row(
    modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceEvenly,
) {
    Category.entries.forEach { category ->
        val score = state.tallies[category]?.score ?: Score()
        Column(
            Modifier.clearAndSetSemantics {
                contentDescription = "${category.colorName}: ${score.right} right out of ${score.asked}"
            },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.size(16.dp).background(category.color, CircleShape))
            Spacer(Modifier.height(4.dp))
            Text(
                "${score.right}/${score.asked}",
                color = MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

// ---------------------------------------------------------------- Question

@Composable
fun QuestionScreen(
    question: Question,
    revealed: Boolean,
    onReveal: () -> Unit,
    onAnswer: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val category = question.category
    val ink = category.onColor
    Box(
        Modifier.fillMaxSize().background(category.color).safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(Modifier.fillMaxSize().widthIn(max = 640.dp).padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    category.topic,
                    Modifier.weight(1f).semantics { heading() },
                    color = ink,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(onBack, colors = ButtonDefaults.textButtonColors(contentColor = ink)) {
                    Text("Back to wheel")
                }
            }
            Column(
                Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    question.text,
                    color = ink,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                AnimatedVisibility(revealed, enter = fadeIn() + expandVertically()) {
                    Column(Modifier.padding(top = 28.dp)) {
                        HorizontalDivider(thickness = 2.dp, color = ink)
                        Text(
                            question.answer,
                            Modifier.padding(top = 24.dp),
                            color = ink,
                            style = MaterialTheme.typography.displaySmall,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
            }
            if (revealed) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    BigButton("Missed it", ink, category.color, Modifier.weight(1f)) { onAnswer(false) }
                    BigButton("Got it", ink, category.color, Modifier.weight(1f)) { onAnswer(true) }
                }
            } else {
                BigButton("Show answer", ink, category.color, Modifier.fillMaxWidth(), onReveal)
            }
        }
    }
}

@Composable
private fun BigButton(
    label: String, container: Color, content: Color, modifier: Modifier, onClick: () -> Unit,
) = Button(
    onClick,
    modifier.heightIn(min = 60.dp),
    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    colors = ButtonDefaults.buttonColors(containerColor = container, contentColor = content),
) { Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }

// ---------------------------------------------------------------- Question bank

@Composable
fun BankScreen(
    state: UiState,
    onUpdate: (String) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit,
) = Page {
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    var url by rememberSaveable { mutableStateOf(state.sourceUrl) }
    var confirmReset by rememberSaveable { mutableStateOf(false) }

    Column(
        Modifier.widthIn(max = 640.dp).fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Question bank",
                Modifier.weight(1f).semantics { heading() },
                color = colors.onBackground, style = type.headlineMedium, fontWeight = FontWeight.Black,
            )
            TextButton(onBack) { Text("Back to wheel") }
        }
        Spacer(Modifier.height(16.dp))
        state.tallies.forEach { (category, tally) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(16.dp).background(category.color, CircleShape))
                Text(
                    category.topic,
                    Modifier.weight(1f).padding(start = 12.dp),
                    color = colors.onBackground, style = type.bodyLarge,
                )
                Text("${tally.fresh} of ${tally.total} left", color = colors.onSurfaceVariant, style = type.bodyMedium)
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("New questions", color = colors.onBackground, style = type.titleLarge, fontWeight = FontWeight.Bold)
        Text(
            "Paste a link to a question file. The app checks it about once a week.",
            Modifier.padding(top = 4.dp, bottom = 12.dp),
            color = colors.onSurfaceVariant, style = type.bodyMedium,
        )
        OutlinedTextField(
            url, { url = it },
            Modifier.fillMaxWidth(),
            label = { Text("Link (https://)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        Spacer(Modifier.height(12.dp))
        Button(
            { onUpdate(url) },
            enabled = !state.updating && (url.isNotBlank() || state.sourceUrl.isNotBlank()),
        ) {
            Text(
                when {
                    state.updating -> "Checking…"
                    url.isBlank() && state.sourceUrl.isNotBlank() -> "Remove link"
                    else -> "Save and update now"
                },
            )
        }
        state.message?.let {
            Text(it, Modifier.padding(top = 12.dp), color = colors.onBackground, style = type.bodyMedium)
        }
        if (state.lastUpdated > 0) {
            Text(
                "Last updated ${DateUtils.getRelativeTimeSpanString(state.lastUpdated)}",
                Modifier.padding(top = 8.dp),
                color = colors.onSurfaceVariant, style = type.bodySmall,
            )
        }

        Spacer(Modifier.height(32.dp))
        OutlinedButton({ confirmReset = true }) { Text("Reset progress") }
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset progress?") },
            text = { Text("This clears your scores and marks every question as unseen.") },
            confirmButton = { TextButton({ confirmReset = false; onReset() }) { Text("Reset progress") } },
            dismissButton = { TextButton({ confirmReset = false }) { Text("Cancel") } },
        )
    }
}
