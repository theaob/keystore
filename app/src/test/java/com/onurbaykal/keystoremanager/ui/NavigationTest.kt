package com.onurbaykal.keystoremanager.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.onurbaykal.keystoremanager.core.DistinguishedName
import com.onurbaykal.keystoremanager.core.KeystoreGenerator
import com.onurbaykal.keystoremanager.core.KeystoreRequest
import com.onurbaykal.keystoremanager.ui.theme.KeystoreTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/** Real taps on the navigation controls, checked against the state they should change. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w400dp-h1300dp-xhdpi")
class NavigationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private fun show(setUp: KeystoreViewModel.() -> Unit): KeystoreViewModel {
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication()).apply(setUp)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            KeystoreTheme(dynamicColor = false) { KeystoreApp(viewModel) }
        }
        settle()
        return viewModel
    }

    private fun settle() = repeat(2) {
        compose.mainClock.advanceTimeBy(1_000)
        ShadowLooper.idleMainLooper()
        compose.waitForIdle()
    }

    private fun tap(text: String) {
        compose.onNodeWithText(text).performClick()
        settle()
    }

    @Test
    fun `details tabs respond to taps`() {
        val keystore = KeystoreGenerator().generate(
            KeystoreRequest(
                alias = "upload",
                storePassword = "secret-pass".toCharArray(),
                keyPassword = "secret-pass".toCharArray(),
                distinguishedName = DistinguishedName(commonName = "Jane Doe"),
            ),
        )
        val viewModel = show {
            open(Screen.Details(KeystoreDetails(keystore, "upload.jks", "secret-pass", "secret-pass", "Ready", "Notice")))
        }
        tap("Certificate")
        assertEquals(DetailsTab.CERTIFICATE, viewModel.state.value.detailsTab)
        compose.onNodeWithText("Fingerprints").assertExists()
        tap("Signing")
        assertEquals(DetailsTab.SIGNING, viewModel.state.value.detailsTab)
        compose.onNodeWithText("keystore.properties").assertExists()
    }

    @Test
    fun `bottom bar and wizard buttons respond to taps`() {
        val viewModel = show { }
        tap("Settings")
        assertEquals(Screen.Settings, viewModel.state.value.screen)
        tap("Keystores")
        tap("Create a new keystore")
        assertEquals(Screen.Generate, viewModel.state.value.screen)
        tap("Next")
        assertEquals(GenerateStep.CERTIFICATE, viewModel.state.value.generateStep)
        tap("Next")
        compose.onNodeWithText("Fill in at least one certificate field").assertExists()
        tap("Back")
        assertEquals(GenerateStep.KEY, viewModel.state.value.generateStep)
    }
}
