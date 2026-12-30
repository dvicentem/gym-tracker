package com.dvicentem.gymtracker.app.ui.routineimport

import android.net.Uri
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.result.ActivityResultRegistry
import androidx.activity.result.ActivityResultRegistryOwner
import androidx.activity.result.contract.ActivityResultContract
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.app.ActivityOptionsCompat
import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.app.navigation.AppNavHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** Imports files through the real navigation graph and database; only the system's file picker is fake. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h900dp")
class RoutineImportScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val app get() = RuntimeEnvironment.getApplication() as GymTrackerApplication
    private var pickedFile: Uri? = null

    private val filePicker = object : ActivityResultRegistryOwner {
        override val activityResultRegistry = object : ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: ActivityResultContract<I, O>,
                input: I,
                options: ActivityOptionsCompat?
            ) {
                dispatchResult(requestCode, pickedFile)
            }
        }
    }

    /** The app's database is a singleton that outlives each test. */
    @Before
    fun deleteRoutines() = savedRoutines().forEach { runBlocking { app.routineRepository.deleteRoutine(it.id) } }

    private fun openImportScreen() {
        composeRule.setContent {
            CompositionLocalProvider(LocalActivityResultRegistryOwner provides filePicker) { AppNavHost() }
        }
        click("Importar")
    }

    private fun pick(content: String, button: String = "Elegir archivo") {
        val uri = Uri.parse("content://test/${content.hashCode()}")
        shadowOf(app.contentResolver).registerInputStream(uri, content.byteInputStream())
        pickedFile = uri
        click(button)
    }

    private fun click(text: String) {
        waitFor(text)
        composeRule.onNodeWithText(text).performClick()
    }

    private fun waitFor(text: String, substring: Boolean = false) =
        composeRule.waitUntilAtLeastOneExists(hasText(text, substring = substring), TIMEOUT)

    private fun savedRoutines() = runBlocking { app.routineRepository.observeAll().first() }

    @Test
    fun `a file is previewed, saved only on confirmation and shown in the list`() {
        openImportScreen()
        pick(
            """
            rutina;ejercicio;series;reps;peso
            Pierna;Sentadilla;5;5;142,5
            Pierna;Prensa;3;12;180
            Pierna;Gemelo;3;;40
            Tirón;Dominadas;3;8;0
            """.trimIndent()
        )

        waitFor("Sentadilla: 5 × 5, 142.5 kg")
        waitFor("Prensa: 3 × 12, 180 kg")
        waitFor("repeticiones: Gemelo.", substring = true)
        assertEquals(0, savedRoutines().size)

        click("Importar 2 rutinas")

        waitFor("Mis rutinas")
        waitFor("Pierna")
        waitFor("Tirón")
        assertEquals(listOf("Pierna", "Tirón"), savedRoutines().map { it.name })
    }

    @Test
    fun `a routine with a name already in use is pointed out`() {
        runBlocking { app.routineRepository.saveRoutine(routineId = null, name = "Pierna", exercises = emptyList()) }
        openImportScreen()

        pick("""{ "name": "pierna", "exercises": ["Sentadilla"] }""")

        waitFor("Ya tienes una rutina con este nombre. Se creará otra.")
    }

    @Test
    fun `a file without routines says so and lets the user choose another`() {
        openImportScreen()

        pick("esto no es una rutina")
        waitFor("No se ha encontrado ninguna rutina en el archivo.")

        pick("""{ "name": "Pierna", "exercises": ["Sentadilla"] }""")
        waitFor("Importar 1 rutina")
    }

    @Test
    fun `closing the file picker without choosing changes nothing`() {
        openImportScreen()

        click("Elegir archivo")

        waitFor("Elegir archivo")
        assertEquals(0, savedRoutines().size)
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
