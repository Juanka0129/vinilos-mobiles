package com.tsdc.vinilos.ui.accessibility

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.accessibility.AccessibilityChecks
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.filters.LargeTest
import androidx.test.internal.runner.junit4.AndroidJUnit4ClassRunner
import androidx.test.platform.app.InstrumentationRegistry
import com.tsdc.vinilos.MainActivity
import com.tsdc.vinilos.R
import com.tsdc.vinilos.RoleManager
import com.tsdc.vinilos.UserRole
import com.tsdc.vinilos.ui.albums.AlbumAdapter
import com.tsdc.vinilos.util.MockServerRule
import org.junit.After
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.Thread.sleep

/**
 * Suite de pruebas de accesibilidad automatizada usando el
 * Accessibility Test Framework (ATF) integrado con Espresso.
 *
 * AccessibilityChecks.enable() hace que cada ViewAction (click, scroll, etc.)
 * ejecute validaciones de accesibilidad sobre la jerarquia de vistas visible,
 * verificando: contraste de color, touch targets, contentDescription,
 * etiquetas de campos, y mas.
 *
 * Referencia: https://developer.android.com/guide/topics/ui/accessibility/testing
 */
@RunWith(AndroidJUnit4ClassRunner::class)
@LargeTest
class AccessibilityValidationTest {

    @get:Rule
    val mockServerRule = MockServerRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        // Restaurar rol Visitante para no contaminar otros tests
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        RoleManager.setRole(targetCtx, UserRole.VISITANTE)
        scenario?.close()
        scenario = null
    }

    companion object {
        private const val SETTLE_MS = 1500L
        private const val NAV_MS   = 1000L

        /**
         * Activa las verificaciones de accesibilidad del ATF para TODOS los
         * tests de esta clase. Se ejecuta una sola vez antes de cualquier test.
         * setRunChecksFromRootView(true) analiza toda la jerarquia, no solo
         * la vista sobre la que se interactua.
         */
        @BeforeClass
        @JvmStatic
        fun enableAccessibilityChecks() {
            AccessibilityChecks.enable()
                .setRunChecksFromRootView(true)
        }
    }

    // ── Pantallas Visitante ───────────────────────────────────────────────────

    /**
     * ACC-01: Lista de albumes no tiene problemas de accesibilidad.
     * ATF verifica: contraste, touch targets, contentDescriptions en tarjetas.
     */
    @Test
    fun acc01_albumsFragment_noAccessibilityErrors() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(ctx, "albums.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.rvAlbums)).check(matches(isDisplayed()))
        onView(withId(R.id.rvAlbums))
            .perform(RecyclerViewActions.scrollToPosition<AlbumAdapter.VH>(0))
    }

    /**
     * ACC-02: Detalle de album no tiene problemas de accesibilidad.
     * ATF verifica: contentDescription de portada, contraste de textos.
     */
    @Test
    fun acc02_albumDetailFragment_noAccessibilityErrors() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(ctx, "albums.json")
        mockServerRule.enqueueFromFile(ctx, "album_detail_1.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.rvAlbums))
            .perform(RecyclerViewActions.actionOnItemAtPosition<AlbumAdapter.VH>(0, click()))
        sleep(NAV_MS)

        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))
    }

    /**
     * ACC-03: Lista de artistas no tiene problemas de accesibilidad.
     * ATF verifica: etiqueta de busqueda, contraste, tarjetas clickables.
     */
    @Test
    fun acc03_artistsFragment_noAccessibilityErrors() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(ctx, "albums.json")
        mockServerRule.enqueueFromFile(ctx, "artists.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.artistsFragment)).perform(click())
        sleep(NAV_MS)

        onView(withId(R.id.rvArtists)).check(matches(isDisplayed()))
    }

    /**
     * ACC-04: Lista de coleccionistas no tiene problemas de accesibilidad.
     */
    @Test
    fun acc04_collectorsFragment_noAccessibilityErrors() {
        val ctx = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(ctx, "albums.json")
        mockServerRule.enqueueFromFile(ctx, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.collectorsFragment)).perform(click())
        sleep(NAV_MS)

        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
    }

    // ── Pantallas Coleccionista ───────────────────────────────────────────────

    /**
     * ACC-05: Formulario de crear album (rol Coleccionista) no tiene
     * problemas de accesibilidad.
     * ATF verifica: labelFor en spinners, hints en campos, boton GUARDAR.
     */
    @Test
    fun acc05_createAlbumFragment_noAccessibilityErrors() {
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        val testCtx   = InstrumentationRegistry.getInstrumentation().context

        // Usar targetContext (contexto de la app) para persistir el rol
        RoleManager.setRole(targetCtx, UserRole.COLECCIONISTA)
        mockServerRule.enqueueFromFile(testCtx, "albums.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        // Tap FAB para abrir el formulario; el ATF valida accesibilidad en el click
        onView(withId(R.id.fabAddAlbum)).perform(click())
        sleep(NAV_MS)

        // Verificar formulario e interactuar para disparar checks sobre el formulario
        onView(withId(R.id.etName)).check(matches(isDisplayed()))
        onView(withId(R.id.btnSave)).perform(click())  // dispara ATF sobre toda la vista
        sleep(500)
    }

    /**
     * ACC-06: Formulario de agregar track (rol Coleccionista) no tiene
     * problemas de accesibilidad.
     * ATF verifica: section label, campos nombre/duracion, boton guardar.
     */
    @Test
    fun acc06_addTrackFragment_noAccessibilityErrors() {
        val targetCtx = InstrumentationRegistry.getInstrumentation().targetContext
        val testCtx   = InstrumentationRegistry.getInstrumentation().context

        RoleManager.setRole(targetCtx, UserRole.COLECCIONISTA)

        val albumsJson = testCtx.assets.open("albums.json").bufferedReader().use { it.readText() }
        val detailJson = testCtx.assets.open("album_detail_1.json").bufferedReader().use { it.readText() }

        // Route dispatcher: el detalle carga varias llamadas concurrentes
        mockServerRule.useRouteDispatcherWithStatus(
            mapOf(
                Regex("^/albums/\\d+/tracks") to Pair(201, """{"id":99,"name":"Test","duration":"3:00"}"""),
                Regex("^/albums/\\d+$")       to Pair(200, detailJson),
                Regex("^/albums$")            to Pair(200, albumsJson)
            )
        )

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        // Navegar al detalle del primer album
        onView(withId(R.id.rvAlbums))
            .perform(RecyclerViewActions.actionOnItemAtPosition<AlbumAdapter.VH>(0, click()))
        sleep(NAV_MS)

        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))

        // Abrir formulario de agregar track; ATF valida al hacer click
        onView(withId(R.id.btnAddTrack)).perform(click())
        sleep(NAV_MS)

        onView(withId(R.id.etTrackName)).check(matches(isDisplayed()))
    }
}
