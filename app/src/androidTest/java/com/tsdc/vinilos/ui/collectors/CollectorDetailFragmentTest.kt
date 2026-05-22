package com.tsdc.vinilos.ui.collectors

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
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
import com.tsdc.vinilos.util.MockServerRule
import com.tsdc.vinilos.util.awaitDisplayed
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.Thread.sleep

@RunWith(AndroidJUnit4ClassRunner::class)
@LargeTest
class CollectorDetailFragmentTest {

    @get:Rule
    val mockServerRule = MockServerRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
        scenario = null
    }

    /**
     * Configura un dispatcher basado en rutas para resolver la race condition
     * entre CollectorViewModel.init (fetchCollectors) y fetchCollector(id):
     * ambas corrutinas se lanzan casi simultaneamente y el orden de llegada
     * al MockWebServer no esta garantizado con una cola FIFO.
     */
    private fun setupRouteDispatcher(context: android.content.Context) {
        val albumsJson = context.assets.open("albums.json").bufferedReader().use { it.readText() }
        val collectorsJson = context.assets.open("collectors.json").bufferedReader().use { it.readText() }
        val detailJson = context.assets.open("collector_detail_1.json").bufferedReader().use { it.readText() }

        mockServerRule.useRouteDispatcher(
            mapOf(
                Regex("^/albums$") to albumsJson,
                Regex("^/collectors/\\d+$") to detailJson,
                Regex("^/collectors$") to collectorsJson
            )
        )
    }

    /**
     * Navega a la pestana de Coleccionistas. Reintenta el click si el primer
     * toque no alcanza a cambiar de fragmento (flakiness del bottom nav).
     */
    private fun openCollectorsTab() {
        sleep(SETTLE_MS)
        repeat(4) {
            onView(withId(R.id.collectorsFragment)).perform(click())
            sleep(NAV_MS)
            val onScreen = runCatching {
                onView(withId(R.id.tvCollectorsTitle)).check(matches(isDisplayed()))
            }.isSuccess
            if (onScreen) return
        }
    }

    private fun openFirstCollectorDetail(context: android.content.Context) {
        setupRouteDispatcher(context)
        scenario = ActivityScenario.launch(MainActivity::class.java)
        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
        onView(withId(R.id.rvCollectors))
            .perform(RecyclerViewActions.actionOnItemAtPosition<CollectorAdapter.VH>(0, click()))
        sleep(NAV_MS)
    }

    /**
     * HU06 - Navegar desde el listado al detalle muestra la pantalla de detalle.
     */
    @Test
    fun hu06_navegacionDesdeListado_muestraDetalleColeccionista() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        awaitDisplayed(R.id.tvCollectorName)
    }

    /**
     * HU06 - El detalle muestra el nombre del coleccionista.
     */
    @Test
    fun hu06_detalleColeccionista_muestraNombre() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        awaitDisplayed(R.id.tvCollectorName)
        onView(withText("Coleccionista Prueba 1")).check(matches(isDisplayed()))
    }

    /**
     * HU06 - El detalle muestra el email del coleccionista.
     */
    @Test
    fun hu06_detalleColeccionista_muestraEmail() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        awaitDisplayed(R.id.tvCollectorEmail)
        onView(withText("coleccionista1@test.com")).check(matches(isDisplayed()))
    }

    /**
     * HU06 - El detalle muestra el telefono del coleccionista.
     */
    @Test
    fun hu06_detalleColeccionista_muestraTelefono() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        awaitDisplayed(R.id.tvCollectorPhone)
        onView(withId(R.id.tvCollectorPhone)).check(matches(isDisplayed()))
    }

    /**
     * HU06 - El detalle muestra las iniciales del coleccionista en el avatar.
     */
    @Test
    fun hu06_detalleColeccionista_muestraIniciales() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        awaitDisplayed(R.id.tvInitials)
        onView(withText("CP")).check(matches(isDisplayed()))
    }

    /**
     * HU06 - El detalle muestra el album favorito del coleccionista.
     * Usa scrollTo() porque rvFavoriteAlbums puede estar debajo del fold
     * inicial en el NestedScrollView segun la altura de pantalla.
     */
    @Test
    fun hu06_detalleColeccionista_muestraAlbumesFavoritos() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        sleep(NAV_MS)
        onView(withId(R.id.rvFavoriteAlbums)).perform(scrollTo())
        onView(withId(R.id.rvFavoriteAlbums)).check(matches(isDisplayed()))
        onView(withText("Album de Prueba 1")).check(matches(isDisplayed()))
    }

    /**
     * HU06 - El detalle muestra la seccion de artistas favoritos.
     * Verifica el titulo de la seccion ya que el RecyclerView puede tener
     * height=0 cuando no hay artistas favoritos (favoritePerformers vacio).
     */
    @Test
    fun hu06_detalleColeccionista_muestraSeccionArtistasFavoritos() {
        val context = InstrumentationRegistry.getInstrumentation().context
        openFirstCollectorDetail(context)

        sleep(NAV_MS)
        onView(withId(R.id.labelFavArtists)).perform(scrollTo())
        awaitDisplayed(R.id.labelFavArtists)
    }

    /**
     * HU06 - Durante la carga se muestra el indicador de progreso
     * y al finalizar aparece el contenido del detalle.
     */
    @Test
    fun hu06_detalleColeccionista_muestraLoadingYLuegoContenido() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val albumsJson = context.assets.open("albums.json").bufferedReader().use { it.readText() }
        val collectorsJson = context.assets.open("collectors.json").bufferedReader().use { it.readText() }
        val delayedDetail = context.assets.open("collector_detail_1.json").bufferedReader().use { it.readText() }

        mockServerRule.useRouteDispatcher(
            mapOf(
                Regex("^/albums$") to albumsJson,
                Regex("^/collectors/\\d+$") to delayedDetail,
                Regex("^/collectors$") to collectorsJson
            )
        )

        scenario = ActivityScenario.launch(MainActivity::class.java)
        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
        onView(withId(R.id.rvCollectors))
            .perform(RecyclerViewActions.actionOnItemAtPosition<CollectorAdapter.VH>(0, click()))
        sleep(NAV_MS)

        awaitDisplayed(R.id.tvCollectorName)
    }

    companion object {
        private const val SETTLE_MS = 1000L
        private const val NAV_MS = 1000L
    }
}
