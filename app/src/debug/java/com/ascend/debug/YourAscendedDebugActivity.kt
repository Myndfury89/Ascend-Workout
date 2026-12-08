package com.ascend.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.ascend.core.designsystem.motion.ProvideMotionSpec
import com.ascend.core.designsystem.motion.ReducedMotionController
import com.ascend.core.designsystem.theme.AscendTheme
import com.ascend.feature.ascended.YourAscendedScreen
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Debug-only launcher that hosts the PRODUCTION [YourAscendedScreen] (and so its "Change class"
 * sheet) so testers can reach class equipping before X5 routes Your Ascended in production
 * (D-PR7-2, Option A). It is `@AndroidEntryPoint` so the real Hilt ViewModels resolve. It lives only
 * in the debug source set and is registered only in `app/src/debug/AndroidManifest.xml`; the main
 * source set never references it, so release navigation is unchanged and the release build has no
 * launcher entry point for it.
 */
@AndroidEntryPoint
class YourAscendedDebugActivity : ComponentActivity() {
    @Inject
    lateinit var reducedMotionController: ReducedMotionController

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val reducedMotionFlags = reducedMotionController.observe()
        setContent {
            ProvideMotionSpec(reducedMotionFlags) {
                AscendTheme(darkTheme = true) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        YourAscendedScreen()
                    }
                }
            }
        }
    }
}
