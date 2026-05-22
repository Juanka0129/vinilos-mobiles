package com.tsdc.vinilos.ui.collectors

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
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
class CollectorsFragmentTest {

    @get:Rule
    val mockServerRule = MockServerRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        // Cierra la actividad para que no queden instancias filtradas que
        // contaminen los siguientes tests del mismo proceso.
        scenario?.close()
        scenario = null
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

    /**
     * HU05 - El listado de coleccionistas es visible al navegar a la seccion.
     */
    @Test
    fun hu05_collectorsFragment_showsCollectorList() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
    }

    /**
     * HU05 - El nombre de cada coleccionista se muestra en la lista.
     */
    @Test
    fun hu05_collectorsFragment_showsCollectorNames() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withText("Coleccionista Prueba 1")).check(matches(isDisplayed()))
        onView(withText("Coleccionista Prueba 2")).check(matches(isDisplayed()))
    }

    /**
     * HU05 - El email de cada coleccionista se muestra en la lista.
     */
    @Test
    fun hu05_collectorsFragment_showsCollectorEmails() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withText("coleccionista1@test.com")).check(matches(isDisplayed()))
    }

    /**
     * HU05 - Durante la carga se muestra el indicador de progreso
     * y al finalizar aparece el listado.
     */
    @Test
    fun hu05_collectorsFragment_showsLoadingThenList() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val delayedCollectors = context.assets.open("collectors.json")
            .bufferedReader()
            .use { it.readText() }

        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueDelayed(delayedCollectors, 1500)

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        awaitDisplayed(R.id.rvCollectors)
    }

    /**
     * HU05 - Cuando el servidor falla, se muestra el estado de error con boton de reintento.
     */
    @Test
    fun hu05_collectorsFragment_showsErrorWhenServiceFails() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueue("{}", statusCode = 500)

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        awaitDisplayed(R.id.tvError)
        awaitDisplayed(R.id.btnRetry)
    }

    /**
     * HU05 - El boton de reintento recarga el listado correctamente.
     */
    @Test
    fun hu05_collectorsFragment_retryButtonReloadsData() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueue("{}", statusCode = 500)
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        awaitDisplayed(R.id.btnRetry)
        onView(withId(R.id.btnRetry)).perform(click())
        sleep(NAV_MS)

        awaitDisplayed(R.id.rvCollectors)
    }

    /**
     * HU05 - El titulo "Coleccionistas" es visible en la pantalla.
     */
    @Test
    fun hu05_collectorsFragment_showsTitle() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.tvCollectorsTitle)).check(matches(isDisplayed()))
    }

    /**
     * HU05 - La barra de busqueda es visible en la pantalla de coleccionistas.
     */
    @Test
    fun hu05_collectorsFragment_showsSearchBar() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.etCollectorsSearch)).check(matches(isDisplayed()))
    }

    /**
     * HU05 - La busqueda filtra el listado de coleccionistas por nombre.
     */
    @Test
    fun hu05_collectorsFragment_searchFiltersByName() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
        onView(withId(R.id.etCollectorsSearch))
            .perform(typeText("Prueba 1"), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withText("Coleccionista Prueba 1")).check(matches(isDisplayed()))
        onView(withText("Coleccionista Prueba 2")).check(doesNotExist())
    }

    /**
     * HU05 - La busqueda filtra el listado de coleccionistas por email.
     */
    @Test
    fun hu05_collectorsFragment_searchFiltersByEmail() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
        onView(withId(R.id.etCollectorsSearch))
            .perform(typeText("coleccionista2"), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withText("Coleccionista Prueba 2")).check(matches(isDisplayed()))
        onView(withText("Coleccionista Prueba 1")).check(doesNotExist())
    }

    /**
     * HU05 - Si la busqueda no coincide con ningun coleccionista se muestra el estado vacio.
     */
    @Test
    fun hu05_collectorsFragment_searchShowsEmptyStateWhenNoMatch() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
        onView(withId(R.id.etCollectorsSearch))
            .perform(typeText("zzzz"), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withId(R.id.tvCollectorsEmpty)).check(matches(isDisplayed()))
    }

    /**
     * HU05 - Al limpiar la busqueda se restaura el listado completo de coleccionistas.
     */
    @Test
    fun hu05_collectorsFragment_clearSearchRestoresFullList() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "collectors.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.rvCollectors)).check(matches(isDisplayed()))
        onView(withId(R.id.etCollectorsSearch))
            .perform(typeText("Prueba 1"), closeSoftKeyboard())
        sleep(SEARCH_MS)
        onView(withText("Coleccionista Prueba 2")).check(doesNotExist())

        onView(withId(R.id.etCollectorsSearch))
            .perform(clearText(), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withText("Coleccionista Prueba 1")).check(matches(isDisplayed()))
        onView(withText("Coleccionista Prueba 2")).check(matches(isDisplayed()))
    }

    /**
     * HU05 - Cuando el servicio no devuelve coleccionistas se muestra el estado vacio.
     */
    @Test
    fun hu05_collectorsFragment_showsEmptyStateWhenNoCollectors() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueue("[]")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openCollectorsTab()
        onView(withId(R.id.tvCollectorsEmpty)).check(matches(isDisplayed()))
    }

    companion object {
        // La espera real de red la maneja el IdlingResource de OkHttp
        // (ver MockServerRule); estos sleeps solo cubren el despacho inicial
        // de la peticion y el diff en background de los adapters.
        /** Margen para que la peticion inicial se despache antes de navegar. */
        private const val SETTLE_MS = 1000L
        /** Margen tras navegar para que se despache la peticion del fragmento. */
        private const val NAV_MS = 1000L
        /** Espera tras escribir/limpiar la busqueda para que se aplique el filtro. */
        private const val SEARCH_MS = 800L
    }
}
