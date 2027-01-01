@file:Suppress("FunctionNaming")

package com.ascend.debug

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.ascend.core.common.LOCAL_USER_ID
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.core.domain.classes.AwakeningSource
import com.ascend.core.domain.classes.ClassAwakeningRepository
import com.ascend.core.domain.classes.ClassCatalog
import com.ascend.core.domain.repository.ClassRepository
import com.ascend.core.domain.repository.PlayerRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Debug-only awakening override (Pathways PR 11). It lets a tester awaken a Locked class without the
 * days of qualifying training, so all seven classes can be checked on a device.
 *
 * It cannot ship: the activity exists only in the debug source set and manifest, and the repository
 * refuses [AwakeningSource.DEBUG_OVERRIDE] in any build where `BuildFlags.isDebug` is false.
 *
 * Awakening is permanent by design, so use a disposable profile. It does not equip the class and
 * grants no XP. Scripted use, with `all` or a comma-separated list of class ids:
 * `adb shell am start -n com.ascend.debug/com.ascend.debug.AwakeningOverrideActivity --es awaken assassin,ranger`
 */
@AndroidEntryPoint
class AwakeningOverrideActivity : ComponentActivity() {
    @Inject
    lateinit var awakening: ClassAwakeningRepository

    @Inject
    lateinit var players: PlayerRepository

    @Inject
    lateinit var classes: ClassRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            awaken(AwakeningOverrideRequest.parse(intent.getStringExtra(EXTRA_AWAKEN)))
        }
        setContent {
            AscendTheme(darkTheme = true) {
                Surface(Modifier.fillMaxSize()) { OverrideScreen() }
            }
        }
    }

    private fun awaken(classIds: List<String>) {
        if (classIds.isEmpty()) return
        lifecycleScope.launch {
            val userId = players.ensureLocalPlayer()
            classes.seedDefinitions()
            classIds.forEach { id ->
                val added = awakening.awaken(userId, id, AwakeningSource.DEBUG_OVERRIDE)
                Log.i(TAG, "$id ${if (added) "awakened" else "already awake"}")
            }
        }
    }

    @Composable
    private fun OverrideScreen() {
        val awake by remember { awakening.observe(LOCAL_USER_ID) }.collectAsStateWithLifecycle(emptySet())
        Column(
            modifier = Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("QA: awaken classes", style = MaterialTheme.typography.headlineSmall)
            Text("Debug builds only. Awakening is permanent for this profile. It adds no XP and does not equip the class.")
            Button(onClick = { awaken(AwakeningOverrideRequest.parse(AwakeningOverrideRequest.ALL)) }) { Text("Awaken all") }
            ClassCatalog.ALL.forEach { definition ->
                val isAwake = definition.startsAwake || definition.id in awake
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(definition.name)
                    Button(enabled = !isAwake, onClick = { awaken(listOf(definition.id)) }) {
                        Text(if (isAwake) "Awake" else "Awaken ${definition.name}")
                    }
                }
            }
        }
    }

    private companion object {
        const val TAG = "AwakeningOverride"
        const val EXTRA_AWAKEN = "awaken"
    }
}
