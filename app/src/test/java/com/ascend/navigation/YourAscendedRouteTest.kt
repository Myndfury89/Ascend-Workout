package com.ascend.navigation

import androidx.compose.material3.Text
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ascend.core.designsystem.theme.AscendTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * X5 route guard: the production "Your Ascended" surface is reachable from Status in a release build,
 * with no debug launcher leaking into the production graph. Combines source wiring checks with a
 * runtime check that the type-safe [YourAscended] destination registers and round-trips.
 *
 * Working directory for unit tests is the `app/` module root.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], manifest = Config.NONE)
class YourAscendedRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private fun source(path: String) = File("src/main/java/com/ascend/$path").readText()

    @Test
    fun `the YourAscended destination is declared`() {
        assertTrue(
            "AscendDestinations must declare the YourAscended route",
            source("navigation/AscendDestinations.kt").contains("data object YourAscended"),
        )
    }

    @Test
    fun `the production graph wires YourAscended from Status via the production screen`() {
        val app = source("navigation/AscendApp.kt")
        assertTrue(
            "AscendApp must register composable<YourAscended>",
            app.contains("composable<YourAscended>"),
        )
        assertTrue(
            "AscendApp must push YourAscended from Status",
            app.contains("onYourAscended = { navController.navigate(YourAscended) }"),
        )
        assertTrue(
            "AscendApp must import the production YourAscendedScreen",
            app.contains("import com.ascend.feature.ascended.YourAscendedScreen"),
        )
    }

    @Test
    fun `Status exposes the YourAscended entry`() {
        assertTrue(
            "StatusScreen must expose onYourAscended",
            source("feature/dashboard/StatusScreen.kt").contains("onYourAscended"),
        )
    }

    @Test
    fun `the production graph never routes to prototype or debug launchers`() {
        val app = source("navigation/AscendApp.kt")
        listOf(
            "feature.ascended.prototype",
            "feature.dashboard.prototype",
            "YourAscendedDebugActivity",
            "YourAscendedPrototypeActivity",
            "AscendedStatusFieldPrototypeActivity",
        ).forEach { forbidden ->
            assertFalse(
                "AscendApp must not reference $forbidden — the production route is the only entry point",
                app.contains(forbidden),
            )
        }
    }

    @Test
    fun `navigating to YourAscended registers the route and Back returns to Status`() {
        lateinit var navController: NavHostController
        compose.setContent {
            navController = rememberNavController()
            AscendTheme(darkTheme = true) {
                NavHost(navController = navController, startDestination = Status) {
                    composable<Status> { Text("status") }
                    composable<YourAscended> { Text("your-ascended") }
                }
            }
        }
        compose.runOnIdle {
            navController.navigate(YourAscended)
        }
        compose.runOnIdle {
            assertTrue(
                "YourAscended must be the current destination after navigate",
                navController.currentDestination?.hasRoute(YourAscended::class) == true,
            )
            assertTrue("Back must pop YourAscended", navController.popBackStack())
        }
        compose.runOnIdle {
            assertTrue(
                "Back must return to Status",
                navController.currentDestination?.hasRoute(Status::class) == true,
            )
        }
    }
}
