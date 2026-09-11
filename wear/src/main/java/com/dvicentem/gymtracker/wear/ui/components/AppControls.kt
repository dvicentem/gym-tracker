package com.dvicentem.gymtracker.wear.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.ButtonColors
import androidx.wear.compose.material.ButtonDefaults
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipColors
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.CompactChip
import androidx.wear.compose.material.Text

/**
 * Shared control sizes so every primary chip, secondary chip, and icon button in the app lines up
 * the same way regardless of which screen renders it. Tune the app's control sizes here.
 */
val ChipHeight = 46.8.dp
val CompactChipHeight = 32.dp
val ButtonSize = 32.dp

/** Full-width primary action/list-item chip (e.g. "Serie completada", a routine name, "Finalizar"). */
@Composable
fun AppChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ChipColors = ChipDefaults.primaryChipColors()
) {
    Chip(
        onClick = onClick,
        label = { CenteredLabel(text) },
        colors = colors,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = ChipHeight)
    )
}

/** Compact secondary-action chip (e.g. "Anterior", "Saltar"). */
@Composable
fun AppCompactChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CompactChip(
        onClick = onClick,
        label = { CenteredLabel(text) },
        modifier = modifier.heightIn(min = CompactChipHeight)
    )
}

/** Small icon-less stepper button (e.g. the "-"/"+" weight and reps controls). */
@Composable
fun AppStepperButton(
    text: String,
    onClick: () -> Unit,
    colors: ButtonColors = ButtonDefaults.secondaryButtonColors()
) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(ButtonSize),
        colors = colors
    ) {
        CenteredLabel(text)
    }
}

@Composable
private fun CenteredLabel(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center
    )
}
