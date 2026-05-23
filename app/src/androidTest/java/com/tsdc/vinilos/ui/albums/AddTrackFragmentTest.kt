package com.tsdc.vinilos.ui.albums

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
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
class AddTrackFragmentTest {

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
     * Configura rol Coleccionista, dispatcher por rutas y navega:
     * AlbumsFragment → AlbumDetailFragment → AddTrackFragment.
     *
     * Se usa useRouteDispatcher porque AlbumDetailFragment y AddTrackFragment
     * ambos llaman a GET /albums/1 casi simultaneamente y el orden FIFO
     * no esta garantizado.
     */
    private fun openAddTrackForm(
        trackStatusCode: Int = 201,
        trackResponse: String = """{"id":2,"name":"Nuevo Track","duration":"3:30"}"""
    ) {
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        val testCtx = InstrumentationRegistry.getInstrumentation().context
        RoleManager.setRole(targetCtx, UserRole.COLECCIONISTA)

        val albumsJson = testCtx.assets.open("albums.json").bufferedReader().use { it.readText() }
        val detailJson = testCtx.assets.open("album_detail_1.json").bufferedReader().use { it.readText() }

        mockServerRule.useRouteDispatcherWithStatus(
            mapOf(
                Regex("^/albums/\\d+/tracks") to Pair(trackStatusCode, trackResponse),
                Regex("^/albums/\\d+$") to Pair(200, detailJson),
                Regex("^/albums$") to Pair(200, albumsJson)
            )
        )

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.rvAlbums)).check(matches(isDisplayed()))
        onView(withId(R.id.rvAlbums))
            .perform(RecyclerViewActions.actionOnItemAtPosition<AlbumAdapter.VH>(0, click()))
        sleep(NAV_MS)

        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))
        onView(withId(R.id.btnAddTrack)).perform(click())
        sleep(NAV_MS)

        onView(withId(R.id.etTrackName)).check(matches(isDisplayed()))
    }

    /**
     * HU08 - El formulario de agregar track muestra todos los campos.
     */
    @Test
    fun hu08_agregarTrack_formularioEsVisible() {
        openAddTrackForm()

        onView(withId(R.id.etTrackName)).check(matches(isDisplayed()))
        onView(withId(R.id.etDuration)).check(matches(isDisplayed()))
        onView(withId(R.id.btnAdd)).check(matches(isDisplayed()))
        onView(withId(R.id.btnCancel)).check(matches(isDisplayed()))
    }

    /**
     * HU08 - El formulario muestra los tracks actuales del album.
     */
    @Test
    fun hu08_agregarTrack_muestraTracksActuales() {
        openAddTrackForm()

        awaitDisplayed(R.id.tvCurrentTracks)
        onView(withText(org.hamcrest.Matchers.containsString("Track 1"))).check(matches(isDisplayed()))
    }

    /**
     * HU08 - Enviar sin nombre de track muestra el error de validacion.
     */
    @Test
    fun hu08_agregarTrack_validacionNombreVacio() {
        openAddTrackForm()

        onView(withId(R.id.btnAdd)).perform(click())

        onView(withId(R.id.tvAddTrackError))
            .check(matches(isDisplayed()))
            .check(matches(withText("El nombre es obligatorio")))
    }

    /**
     * HU08 - Enviar con nombre pero sin duracion muestra el error correspondiente.
     */
    @Test
    fun hu08_agregarTrack_validacionDuracionVacia() {
        openAddTrackForm()

        onView(withId(R.id.etTrackName)).perform(typeText("Nuevo Track"), closeSoftKeyboard())
        onView(withId(R.id.btnAdd)).perform(click())

        onView(withId(R.id.tvAddTrackError))
            .check(matches(isDisplayed()))
            .check(matches(withText("La duración es obligatoria")))
    }

    /**
     * HU08 - Duracion con formato incorrecto muestra el error de formato (debe ser mm:ss).
     */
    @Test
    fun hu08_agregarTrack_validacionFormatoDuracionInvalido() {
        openAddTrackForm()

        onView(withId(R.id.etTrackName)).perform(typeText("Nuevo Track"), closeSoftKeyboard())
        onView(withId(R.id.etDuration)).perform(typeText("3.30"), closeSoftKeyboard())
        onView(withId(R.id.btnAdd)).perform(click())

        onView(withId(R.id.tvAddTrackError))
            .check(matches(isDisplayed()))
            .check(matches(withText("Formato inválido. Usa mm:ss")))
    }

    /**
     * HU08 - Al agregar track con datos validos y respuesta exitosa del servidor,
     * la app regresa al detalle del album.
     */
    @Test
    fun hu08_agregarTrack_agregarTrackExitoso() {
        openAddTrackForm()

        onView(withId(R.id.etTrackName)).perform(typeText("Nuevo Track"), closeSoftKeyboard())
        onView(withId(R.id.etDuration)).perform(typeText("3:30"), closeSoftKeyboard())
        onView(withId(R.id.btnAdd)).perform(click())
        awaitDisplayed(R.id.tvAlbumTitle)
    }

    /**
     * HU08 - Si el backend rechaza el track, el formulario permanece visible
     * y muestra un error persistente en pantalla.
     */
    @Test
    fun hu08_agregarTrack_muestraErrorCuandoServidorFalla() {
        openAddTrackForm(
            trackStatusCode = 500,
            trackResponse = """{"error":"server"}"""
        )

        onView(withId(R.id.etTrackName)).perform(typeText("Nuevo Track"), closeSoftKeyboard())
        onView(withId(R.id.etDuration)).perform(typeText("3:30"), closeSoftKeyboard())
        onView(withId(R.id.btnAdd)).perform(click())

        awaitDisplayed(R.id.tvAddTrackError)
        onView(withId(R.id.tvAddTrackError))
            .check(matches(withText(containsString("Error al agregar track"))))
    }

    /**
     * HU08 - El boton Cancelar regresa al detalle del album sin agregar el track.
     */
    @Test
    fun hu08_agregarTrack_cancelarRegresaAlDetalle() {
        openAddTrackForm()

        onView(withId(R.id.btnCancel)).perform(click())
        awaitDisplayed(R.id.tvAlbumTitle)
    }

    companion object {
        private const val SETTLE_MS = 1000L
        private const val NAV_MS = 1000L
    }
}
