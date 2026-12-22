package com.onurbaykal.keystoremanager.ui

import com.onurbaykal.keystoremanager.core.DistinguishedName
import com.onurbaykal.keystoremanager.core.KeystoreVault
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import com.onurbaykal.keystoremanager.core.ValidationError
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeystoreViewModelTest {
    private val dir = kotlin.io.path.createTempDirectory("vault").toFile()

    @After
    fun cleanUp() {
        dir.deleteRecursively()
    }

    /** Runs main-thread work until [condition] holds; background work happens on real threads. */
    private fun waitUntil(description: String, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + 30_000
        while (!condition()) {
            if (System.currentTimeMillis() > deadline) fail("Timed out waiting until $description")
            ShadowLooper.idleMainLooper()
            Thread.sleep(20)
        }
    }

    @Test
    fun `a generated keystore is listed on the home screen without restarting`() {
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication())
        viewModel.useVault(KeystoreVault(dir, SoftwareKeyWrapper()))
        viewModel.updateForm { it.copy(storePassword = "store-secret", commonName = "Jane Doe") }

        viewModel.generate()
        waitUntil("the keystore is generated") { viewModel.state.value.screen is Screen.Details }
        val details = (viewModel.state.value.screen as Screen.Details).details
        assertNotNull("generated keystore should be kept in the app", details.storedId)

        viewModel.goHome()
        waitUntil("the home list shows it") { viewModel.state.value.vault.entries.isNotEmpty() }
        val entries = viewModel.state.value.vault.entries
        assertEquals(listOf("upload.jks"), entries.map { it.fileName })
        assertEquals(details.storedId, entries.single().id)
    }

    @Test
    fun `the wizard only moves on when the step is valid`() {
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication())
        viewModel.useVault(KeystoreVault(dir, SoftwareKeyWrapper()))
        viewModel.open(Screen.Generate)

        viewModel.updateForm { it.copy(alias = "") }
        viewModel.nextStep()
        assertEquals(GenerateStep.KEY, viewModel.state.value.generateStep)
        assertTrue(ValidationError.Field.ALIAS in viewModel.state.value.errors)

        viewModel.updateForm { it.copy(alias = "upload") }
        viewModel.nextStep()
        assertEquals(GenerateStep.CERTIFICATE, viewModel.state.value.generateStep)

        // No certificate fields yet.
        viewModel.nextStep()
        assertEquals(GenerateStep.CERTIFICATE, viewModel.state.value.generateStep)
        assertTrue(ValidationError.Field.DISTINGUISHED_NAME in viewModel.state.value.errors)

        viewModel.updateForm { it.copy(commonName = "Jane Doe") }
        viewModel.nextStep()
        assertEquals(GenerateStep.PASSWORD, viewModel.state.value.generateStep)

        viewModel.back()
        assertEquals(GenerateStep.CERTIFICATE, viewModel.state.value.generateStep)
        viewModel.goToStep(GenerateStep.PASSWORD)
        assertEquals("can't skip ahead", GenerateStep.CERTIFICATE, viewModel.state.value.generateStep)
    }

    @Test
    fun `generating with errors jumps to the step that has them`() {
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication())
        viewModel.useVault(KeystoreVault(dir, SoftwareKeyWrapper()))
        viewModel.open(Screen.Generate)
        viewModel.updateForm { it.copy(storePassword = "store-secret", commonName = "", alias = "upload") }
        viewModel.generate()
        assertEquals(GenerateStep.CERTIFICATE, viewModel.state.value.generateStep)
        assertTrue(viewModel.state.value.screen is Screen.Generate)
    }

    @Test
    fun `switching tabs forgets typed passwords`() {
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication())
        viewModel.open(Screen.Generate)
        viewModel.updateForm { it.copy(storePassword = "store-secret") }
        viewModel.openTab(Screen.Settings)
        assertEquals(Screen.Settings, viewModel.state.value.screen)
        assertEquals("", viewModel.state.value.form.storePassword)
        viewModel.back()
        assertEquals(Screen.Home, viewModel.state.value.screen)
    }

    @Test
    fun `editing the profile the form uses updates the form`() {
        val viewModel = KeystoreViewModel(RuntimeEnvironment.getApplication())
        viewModel.saveProfile("Work", DistinguishedName(commonName = "Jane Doe"))
        waitUntil("the profile is saved") { viewModel.state.value.profiles.isNotEmpty() }
        viewModel.newKeystoreWithProfile(viewModel.state.value.profiles.single().id)
        viewModel.openTab(Screen.Profiles)
        assertEquals("tabs keep the profiles", 1, viewModel.state.value.profiles.size)

        viewModel.saveProfile("Work", DistinguishedName(commonName = "John Roe"))
        waitUntil("the form follows the edit") { viewModel.state.value.form.commonName == "John Roe" }
        assertEquals(viewModel.state.value.profiles.single().id, viewModel.state.value.form.profileId)
    }
}
