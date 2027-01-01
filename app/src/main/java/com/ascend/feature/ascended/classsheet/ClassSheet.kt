// A Compose UI file: PascalCase composables (FunctionNaming) and raw colour/dimension literals
// (MagicNumber) are the house style across the sibling screens, which the detekt baseline records
// file by file. Suppressed here at file scope rather than editing the shared baseline.
@file:Suppress("MagicNumber", "FunctionNaming", "LongMethod")

package com.ascend.feature.ascended.classsheet

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ascend.core.designsystem.sigil.SigilState
import com.ascend.core.designsystem.textanim.StoneborneEvent
import com.ascend.core.designsystem.textanim.StoneborneEventContent
import com.ascend.core.designsystem.textanim.StoneborneEventOverlay
import com.ascend.core.designsystem.textanim.classPresetFor
import com.ascend.feature.dashboard.sigil.ClassSigil

private val SHEET_BG = Color(0xFF0A0C16)
private val INK = Color(0xFFEAF0FF)
private val MUTED = Color(0xFF8A93B5)
private val FAINT = Color(0xFF5A6188)
private val ACCENT = Color(0xFFA88BFF)

/**
 * The "Change class" bottom sheet. Every class is listed once: awake classes can be equipped as the
 * primary (tap → confirm); Locked classes show their awakening progress and are not clickable. The
 * sheet owns its own [ClassSheetViewModel], so Your Ascended's host ViewModel stays presentation-only.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassSheet(
    onDismiss: () -> Unit,
    viewModel: ClassSheetViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SHEET_BG,
    ) {
        ClassSheetContent(
            state = state,
            onEquip = viewModel::equip,
            onMessageShown = viewModel::consumeMessage,
        )
    }
}

/** Stateless sheet body: the class list plus the confirm dialog. Rendered directly in tests. */
@Composable
fun ClassSheetContent(
    state: ClassSheetUiState,
    onEquip: (String) -> Unit,
    onMessageShown: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var pendingConfirm by remember { mutableStateOf<ClassSheetEntry?>(null) }
    var assigned by remember { mutableStateOf<ClassSheetEntry?>(null) }
    Column(
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text("CHANGE CLASS", color = MUTED, fontSize = 12.sp, letterSpacing = 4.sp)
        Spacer(Modifier.height(4.dp))
        Text(
            "Class XP you've earned stays with each class.",
            color = FAINT,
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(16.dp))
        state.entries.forEach { entry ->
            ClassRow(
                entry = entry,
                onClick = {
                    // Any row tap is "another action": dismiss a lingering refusal, then confirm if equippable.
                    onMessageShown()
                    if (entry.awake && !entry.equipped) pendingConfirm = entry
                },
            )
            Spacer(Modifier.height(10.dp))
        }
        // The refusal stays until the player dismisses it or acts (taps a row / opens the dialog), never
        // auto-cleared — otherwise it would vanish before it could be read.
        state.message?.let { text ->
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text, color = ACCENT, fontSize = 13.sp, modifier = Modifier.weight(1f))
                TextButton(onClick = onMessageShown) { Text("Dismiss", color = MUTED) }
            }
        }
    }

    pendingConfirm?.let { entry ->
        ConfirmEquipDialog(
            entry = entry,
            onConfirm = {
                onEquip(entry.id)
                assigned = entry
                pendingConfirm = null
            },
            onDismiss = { pendingConfirm = null },
        )
    }

    assigned?.let { entry ->
        StoneborneEventOverlay(
            content =
                StoneborneEventContent(
                    event = StoneborneEvent.CLASS_NAME,
                    title = entry.name.uppercase(),
                    subtitle = "You have been assigned your class.",
                    detail = entry.title,
                    spokenSummary = "Class assigned. ${entry.name}.",
                ),
            onDismiss = { assigned = null },
            classPreset = classPresetFor(entry.id),
        )
    }
}

@Composable
private fun ClassRow(
    entry: ClassSheetEntry,
    onClick: () -> Unit,
) {
    val clickable = entry.awake && !entry.equipped
    val lockedSemantics =
        if (!entry.awake) {
            Modifier.semantics(mergeDescendants = true) { contentDescription = lockedDescription(entry) }
        } else {
            Modifier
        }
    val rowModifier =
        Modifier
            .fillMaxWidth()
            .then(if (clickable) Modifier.clickable(onClick = onClick) else Modifier)
            .then(lockedSemantics)
            .padding(vertical = 6.dp)
    Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
        ClassSigil(
            classKey = entry.classKey,
            state = if (entry.awake) SigilState.Idle else SigilState.Locked,
            rank = entry.rankTier,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(entry.name, color = INK, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(entry.title, color = MUTED, fontSize = 12.sp)
            if (!entry.awake) {
                entry.progress?.let { progress ->
                    Spacer(Modifier.height(4.dp))
                    Text(progress.coverageLine, color = FAINT, fontSize = 11.sp)
                    progress.traitLine?.let { Text(it, color = FAINT, fontSize = 11.sp) }
                }
            }
        }
        Spacer(Modifier.width(12.dp))
        StatusChip(entry)
    }
}

@Composable
private fun StatusChip(entry: ClassSheetEntry) {
    val label =
        when {
            entry.equipped -> "Equipped"
            entry.awake -> "Awake"
            else -> "Locked"
        }
    val color =
        when {
            entry.equipped -> ACCENT
            entry.awake -> INK
            else -> FAINT
        }
    Text(
        label,
        color = color,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        modifier =
            Modifier
                .border(BorderStroke(1.dp, color), RoundedCornerShape(8.dp))
                .background(Color(0x14FFFFFF), RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun ConfirmEquipDialog(
    entry: ClassSheetEntry,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SHEET_BG,
        title = { Text("Equip ${entry.name}?", color = INK) },
        text = {
            Text(
                "Class XP you've earned stays with each class.",
                color = MUTED,
                fontSize = 14.sp,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text("Equip", color = ACCENT) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = MUTED) }
        },
    )
}

/** TalkBack reads a Locked row as its name, locked, and its progress — state never rides on colour alone. */
private fun lockedDescription(entry: ClassSheetEntry): String {
    val progress = entry.progress ?: return "${entry.name}, locked."
    val trait = progress.traitLine?.let { " $it" } ?: ""
    return "${entry.name}, locked. ${progress.coverageLine}.$trait"
}
