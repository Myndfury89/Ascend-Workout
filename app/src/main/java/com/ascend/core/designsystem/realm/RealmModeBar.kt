@file:Suppress("FunctionNaming")

package com.ascend.core.designsystem.realm

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ascend.core.designsystem.neon.NeonSoft

@Composable
fun RealmModeBar(
    state: RealmAtmosphereState,
    onMode: (RealmBackgroundMode) -> Unit,
    onChoose: (RealmId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = state.mode == RealmBackgroundMode.AUTOMATIC,
            onClick = { onMode(RealmBackgroundMode.AUTOMATIC) },
            label = { Text("Follow level", color = NeonSoft) },
        )
        FilterChip(
            selected = state.mode == RealmBackgroundMode.ROTATION,
            onClick = { onMode(RealmBackgroundMode.ROTATION) },
            label = { Text("Rotate unlocked", color = NeonSoft) },
        )
        state.unlocked.forEach { realm ->
            FilterChip(
                selected = state.mode == RealmBackgroundMode.CHOSEN && state.realm.id == realm.id,
                onClick = { onChoose(realm.id) },
                label = { Text(realm.displayName, color = NeonSoft) },
            )
        }
    }
}
