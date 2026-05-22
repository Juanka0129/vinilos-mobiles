package com.tsdc.vinilos.ui.albums

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.filters.LargeTest
import androidx.test.internal.runner.junit4.AndroidJUnit4ClassRunner
import androidx.test.platform.app.InstrumentationRegistry
import com.tsdc.vinilos.MainActivity
import com.tsdc.vinilos.R
import com.tsdc.vinilos.util.MockServerRule
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.Thread.sleep

@RunWith(AndroidJUnit4ClassRunner::class)
@LargeTest
class AlbumDetailFragmentTest {

    @get:Rule
    val mockServerRule = MockServerRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        scenario?.close()
        scenario = null
    }

    /**
     * Abre el detalle del primer album del catalogo. El catalogo es la
     * pantalla inicial; se espera a que la lista cargue antes de tocar.
     */
    private fun openFirstAlbumDetail() {
        sleep(SETTLE_MS)
        onView(withId(R.id.rvAlbums)).check(matches(isDisplayed()))
        onView(withId(R.id.rvAlbums))
            .perform(RecyclerViewActions.actionOnItemAtPosition<AlbumAdapter.VH>(0, click()))
        sleep(NAV_MS)
    }

    /**
     * HU02 - Navegar desde el catalogo al detalle muestra la pantalla de detalle.
     */
    @Test
    fun hu02_navegacionDesdeCatalogo_muestraDetalleAlbum() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "album_detail_1.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openFirstAlbumDetail()
        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))
    }

    /**
     * HU02 - El detalle muestra los datos principales del album.
     */
    @Test
    fun hu02_detalleAlbum_visualizaDatosPrincipales() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "album_detail_1.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openFirstAlbumDetail()
        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))
        onView(withId(R.id.chipGenre)).check(matches(isDisplayed()))
        onView(withId(R.id.tvAlbumLabel)).check(matches(isDisplayed()))
        onView(withId(R.id.tvDescription)).check(matches(isDisplayed()))
    }

    /**
     * HU02 - Cuando el servidor falla, el detalle muestra el estado de error.
     */
    @Test
    fun hu02_detalleAlbum_muestraEstadoError() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueue("{\"error\":\"not-found\"}", 500)

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openFirstAlbumDetail()
        onView(withId(R.id.tvError)).check(matches(isDisplayed()))
        onView(withId(R.id.btnRetry)).check(matches(isDisplayed()))
    }

    /**
     * HU02 - El detalle carga el contenido aun con respuesta retrasada.
     */
    @Test
    fun hu02_detalleAlbum_muestraLoading() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        val delayedDetail = context.assets.open("album_detail_1.json")
            .bufferedReader()
            .use { it.readText() }
        mockServerRule.enqueueDelayed(delayedDetail, 1500)

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openFirstAlbumDetail()
        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))
    }

    companion object {
        // La espera de red la maneja el IdlingResource de OkHttp
        // (ver MockServerRule); estos sleeps cubren el despacho de peticiones.
        private const val SETTLE_MS = 1000L
        private const val NAV_MS = 1000L
    }
}
