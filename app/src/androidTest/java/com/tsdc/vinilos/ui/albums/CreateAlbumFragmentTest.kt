package com.tsdc.vinilos.ui.albums

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.filters.LargeTest
import androidx.test.internal.runner.junit4.AndroidJUnit4ClassRunner
import androidx.test.platform.app.InstrumentationRegistry
import com.tsdc.vinilos.MainActivity
import com.tsdc.vinilos.R
import com.tsdc.vinilos.RoleManager
import com.tsdc.vinilos.UserRole
import com.tsdc.vinilos.util.MockServerRule
import com.tsdc.vinilos.util.awaitDisplayed
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.hamcrest.Matchers.containsString
import java.lang.Thread.sleep

@RunWith(AndroidJUnit4ClassRunner::class)
@LargeTest
class CreateAlbumFragmentTest {

    @get:Rule
    val mockServerRule = MockServerRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        RoleManager.setRole(ctx, UserRole.VISITANTE)
        scenario?.close()
        scenario = null
    }

    /**
     * Configura rol Coleccionista, usa route dispatcher para servir GET /albums
     * multiples veces (carga inicial + recarga al volver con popBackStack),
     * y abre el formulario de creacion via el FAB.
     */
    private fun openCreateAlbumForm() {
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        val testCtx = InstrumentationRegistry.getInstrumentation().context
        RoleManager.setRole(targetCtx, UserRole.COLECCIONISTA)
        // Un solo enqueue: AlbumsFragment ya no refresca al volver del formulario
        // (usa cache del ViewModel), por lo que solo necesitamos la carga inicial.
        mockServerRule.enqueueFromFile(testCtx, "albums.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.rvAlbums)).check(matches(isDisplayed()))
        onView(withId(R.id.fabAddAlbum)).perform(click())
        sleep(NAV_MS)

        onView(withId(R.id.etName)).check(matches(isDisplayed()))
    }

    /**
     * HU07 - El formulario de creacion muestra todos los campos necesarios.
     */
    @Test
    fun hu07_crearAlbum_formularioEsVisible() {
        openCreateAlbumForm()

        onView(withId(R.id.etName)).check(matches(isDisplayed()))
        onView(withId(R.id.etCover)).check(matches(isDisplayed()))
        onView(withId(R.id.etDate)).check(matches(isDisplayed()))
        onView(withId(R.id.spinnerLabel)).check(matches(isDisplayed()))
        onView(withId(R.id.spinnerGenre)).check(matches(isDisplayed()))
        onView(withId(R.id.btnSave)).perform(scrollTo()).check(matches(isDisplayed()))
        onView(withId(R.id.btnCancel)).perform(scrollTo()).check(matches(isDisplayed()))
    }

    /**
     * HU07 - Enviar el formulario sin nombre muestra el error de validacion.
     */
    @Test
    fun hu07_crearAlbum_validacionNombreVacio() {
        openCreateAlbumForm()

        onView(withId(R.id.btnSave)).perform(scrollTo(), click())

        onView(withId(R.id.tvCreateAlbumError))
            .check(matches(isDisplayed()))
            .check(matches(withText("El nombre es obligatorio")))
    }

    /**
     * HU07 - Enviar con nombre pero sin URL de portada muestra el error correspondiente.
     */
    @Test
    fun hu07_crearAlbum_validacionPortadaVacia() {
        openCreateAlbumForm()

        onView(withId(R.id.etName)).perform(typeText("Mi Album"), closeSoftKeyboard())
        onView(withId(R.id.btnSave)).perform(scrollTo(), click())

        onView(withId(R.id.tvCreateAlbumError))
            .check(matches(isDisplayed()))
            .check(matches(withText("La URL de portada es obligatoria")))
    }

    /**
     * HU07 - Enviar con nombre y portada pero sin fecha muestra el error correspondiente.
     */
    @Test
    fun hu07_crearAlbum_validacionFechaVacia() {
        openCreateAlbumForm()

        onView(withId(R.id.etName)).perform(typeText("Mi Album"), closeSoftKeyboard())
        onView(withId(R.id.etCover)).perform(typeText("https://example.com/cover.jpg"), closeSoftKeyboard())
        onView(withId(R.id.btnSave)).perform(scrollTo(), click())

        onView(withId(R.id.tvCreateAlbumError))
            .check(matches(isDisplayed()))
            .check(matches(withText("La fecha es obligatoria")))
    }

    /**
     * HU07 - Fecha con formato incorrecto (DD-MM-YYYY) muestra el error de formato.
     */
    @Test
    fun hu07_crearAlbum_validacionFormatoFechaInvalido() {
        openCreateAlbumForm()

        onView(withId(R.id.etName)).perform(typeText("Mi Album"), closeSoftKeyboard())
        onView(withId(R.id.etCover)).perform(typeText("https://example.com/cover.jpg"), closeSoftKeyboard())
        onView(withId(R.id.etDate)).perform(typeText("15-01-2023"), closeSoftKeyboard())
        onView(withId(R.id.btnSave)).perform(scrollTo(), click())

        onView(withId(R.id.tvCreateAlbumError))
            .check(matches(isDisplayed()))
            .check(matches(withText("Formato inválido. Usa AAAA-MM-DD (ej. 1984-01-01)")))
    }

    /**
     * HU07 - Al guardar con datos validos y respuesta exitosa del servidor,
     * la app regresa al catalogo de albumes.
     */
    @Test
    fun hu07_crearAlbum_guardarAlbumExitoso() {
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        val testCtx = InstrumentationRegistry.getInstrumentation().context
        RoleManager.setRole(targetCtx, UserRole.COLECCIONISTA)
        mockServerRule.enqueueFromFile(testCtx, "albums.json")   // GET /albums inicial
        mockServerRule.enqueue(
            """{"id":3,"name":"Mi Album","cover":"https://example.com/cover.jpg",
               "releaseDate":"2023-01-15T00:00:00.000Z","genre":"Rock",
               "recordLabel":"Sony Music","description":"","tracks":[],"performers":[]}""",
            201
        )                                                          // POST /albums exitoso

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.fabAddAlbum)).perform(click())
        sleep(NAV_MS)

        onView(withId(R.id.etName)).check(matches(isDisplayed()))
        onView(withId(R.id.etName)).perform(typeText("Mi Album"), closeSoftKeyboard())
        onView(withId(R.id.etCover)).perform(typeText("https://example.com/cover.jpg"), closeSoftKeyboard())
        onView(withId(R.id.etDate)).perform(typeText("2023-01-15"), closeSoftKeyboard())
        onView(withId(R.id.btnSave)).perform(scrollTo(), click())
        awaitDisplayed(R.id.rvAlbums)
    }

    /**
     * HU07 - Si el backend rechaza la creacion, el formulario conserva la pantalla
     * y muestra un error persistente para accesibilidad y recuperacion.
     */
    @Test
    fun hu07_crearAlbum_muestraErrorCuandoServidorFalla() {
        openCreateAlbumForm()
        mockServerRule.enqueue("""{"error":"server"}""", 500)

        onView(withId(R.id.etName)).perform(typeText("Mi Album"), closeSoftKeyboard())
        onView(withId(R.id.etCover)).perform(typeText("https://example.com/cover.jpg"), closeSoftKeyboard())
        onView(withId(R.id.etDate)).perform(typeText("2023-01-15"), closeSoftKeyboard())
        onView(withId(R.id.btnSave)).perform(scrollTo(), click())

        awaitDisplayed(R.id.tvCreateAlbumError)
        onView(withId(R.id.tvCreateAlbumError))
            .check(matches(withText(containsString("Error al crear"))))
    }

    /**
     * HU07 - El boton Cancelar regresa al catalogo sin enviar el formulario.
     */
    @Test
    fun hu07_crearAlbum_cancelarRegresaAlCatalogo() {
        openCreateAlbumForm()

        onView(withId(R.id.btnCancel)).perform(scrollTo(), click())
        awaitDisplayed(R.id.rvAlbums)
    }

    companion object {
        private const val SETTLE_MS = 1000L
        private const val NAV_MS = 1000L
    }
}
