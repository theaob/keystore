package com.onurbaykal.keystoremanager.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.onurbaykal.keystoremanager.ui.theme.KeystoreTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * Apps targeting Android 15+ are drawn edge to edge: behind the status bar, navigation bar and
 * display cutout. These tests hand the app the insets a real device reports and check that no
 * text lands underneath them. They also render each case to `docs/screenshots` with the
 * system-bar and cutout areas tinted red, for review.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class EdgeToEdgeTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val outputDir = File(System.getProperty("screenshotDir") ?: "build/screenshots").apply { mkdirs() }

    private val density get() = compose.activity.resources.displayMetrics.density
    private fun px(dp: Int) = (dp * density).toInt()

    private fun settle() {
        compose.mainClock.advanceTimeBy(2_000)
        ShadowLooper.idleMainLooper()
        compose.waitForIdle()
    }

    /** Shows the app edge to edge and dispatches the given insets (in dp) to the window. */
    private fun show(
        statusBar: Int,
        navigationBar: Int,
        cutoutLeft: Int = 0,
        setUp: KeystoreViewModel.() -> Unit = {},
    ): Insets {
        compose.activity.enableEdgeToEdge()
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication()).apply(setUp)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KeystoreTheme(darkTheme = false, dynamicColor = false) { KeystoreApp(viewModel) }
        }
        settle()

        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, px(statusBar), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, px(navigationBar)))
            .setInsets(WindowInsetsCompat.Type.displayCutout(), Insets.of(px(cutoutLeft), 0, 0, 0))
            .build()
        ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets)
        settle()
        return Insets.of(px(cutoutLeft), px(statusBar), 0, px(navigationBar))
    }

    @Test
    @Config(qualifiers = "w360dp-h900dp-xxhdpi")
    fun `portrait home stays clear of the status and navigation bars`() {
        val bars = show(statusBar = 24, navigationBar = 48)
        save("07-edge-to-edge-portrait", bars)

        val root = compose.activity.window.decorView
        val title = bounds("Keystore Manager")
        assertTrue("App bar title is under the status bar: $title", title.top >= bars.top)
        for (text in listOf("Restore from a backup", "Settings")) {
            val node = bounds(text)
            assertTrue(
                "\"$text\" is under the navigation bar: $node vs ${root.height - bars.bottom}",
                node.bottom <= root.height - bars.bottom,
            )
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h360dp-land-xxhdpi")
    fun `landscape form stays clear of a camera cutout`() {
        val bars = show(statusBar = 24, navigationBar = 24, cutoutLeft = 40) { open(Screen.Generate) }
        save("07-edge-to-edge-landscape", bars)

        for (text in listOf("New keystore", "Choose the key", "Format", "Next")) {
            val node = bounds(text)
            assertTrue("\"$text\" is under the cutout: $node", node.left >= bars.left)
        }
        val title = bounds("New keystore")
        assertTrue("App bar title is under the status bar: $title", title.top >= bars.top)
        val next = bounds("Next")
        val root = compose.activity.window.decorView
        assertTrue("Wizard button is under the navigation bar: $next", next.bottom <= root.height - bars.bottom)
    }

    /** Reads the layout tree directly; the test framework's idle sync is unreliable under Robolectric. */
    private fun bounds(text: String): Rect {
        fun findRoot(view: View): ViewRootForTest? = when (view) {
            is ViewRootForTest -> view
            is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findRoot(view.getChildAt(it)) }
            else -> null
        }

        fun search(node: SemanticsNode): SemanticsNode? {
            val texts = node.config.getOrNull(SemanticsProperties.Text).orEmpty()
            if (texts.any { it.text == text }) return node
            return node.children.firstNotNullOfOrNull { search(it) }
        }
        val root = checkNotNull(findRoot(compose.activity.window.decorView)) { "No Compose root" }
        return checkNotNull(search(root.semanticsOwner.unmergedRootSemanticsNode)) { "No node \"$text\"" }
            .boundsInRoot
    }

    private fun save(name: String, bars: Insets) {
        val view = compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).apply {
            view.draw(this)
            val paint = Paint().apply { color = Color.argb(90, 255, 0, 0) }
            drawRect(0f, 0f, view.width.toFloat(), bars.top.toFloat(), paint)
            drawRect(0f, (view.height - bars.bottom).toFloat(), view.width.toFloat(), view.height.toFloat(), paint)
            drawRect(0f, 0f, bars.left.toFloat(), view.height.toFloat(), paint)
        }
        File(outputDir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
