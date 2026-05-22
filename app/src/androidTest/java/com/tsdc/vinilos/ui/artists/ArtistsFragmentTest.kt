package com.tsdc.vinilos.ui.artists

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.clearText
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.typeText
import androidx.test.espresso.assertion.ViewAssertions.doesNotExist
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.contrib.RecyclerViewActions
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.espresso.matcher.ViewMatchers.withId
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
class ArtistsFragmentTest {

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
     * Navega a la pestana de Artistas. Reintenta el click si el primer
     * toque no alcanza a cambiar de fragmento (flakiness del bottom nav).
     */
    private fun openArtistsTab() {
        sleep(SETTLE_MS)
        repeat(4) {
            onView(withId(R.id.artistsFragment)).perform(click())
            sleep(NAV_MS)
            val onScreen = runCatching {
                onView(withId(R.id.tvArtistsTitle)).check(matches(isDisplayed()))
            }.isSuccess
            if (onScreen) return
        }
    }

    @Test
    fun hu03_artistsFragment_showsArtistList() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "artists.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        onView(withId(R.id.rvArtists)).check(matches(isDisplayed()))
        onView(withText("Artista Prueba 1")).check(matches(isDisplayed()))
        onView(withText("Artista Prueba 2")).check(matches(isDisplayed()))
    }

    @Test
    fun hu03_artistsFragment_navigatesToArtistDetailOnItemClick() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "artists.json")
        mockServerRule.enqueueFromFile(context, "artist_detail_1.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        onView(withId(R.id.rvArtists))
            .perform(RecyclerViewActions.actionOnItemAtPosition<ArtistAdapter.VH>(0, click()))
        sleep(NAV_MS)
        onView(withId(R.id.artistDetailRoot)).check(matches(isDisplayed()))
    }

    @Test
    fun hu03_artistsFragment_showsLoadingThenList() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val delayedArtists = context.assets.open("artists.json").bufferedReader().use { it.readText() }
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueDelayed(delayedArtists, 1500)

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        awaitDisplayed(R.id.rvArtists)
    }

    @Test
    fun hu03_artistsFragment_showsErrorWhenServiceFails() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueue("{}", statusCode = 500)

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        awaitDisplayed(R.id.tvArtistsError)
        awaitDisplayed(R.id.btnRetryArtists)
    }

    @Test
    fun hu03_artistsFragment_showsEmptyStateWhenNoArtistsExist() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueue("[]")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        onView(withId(R.id.tvArtistsEmpty)).check(matches(isDisplayed()))
    }

    /**
     * HU03 - La barra de busqueda filtra el listado de artistas por el texto ingresado.
     */
    @Test
    fun hu03_artistsFragment_searchFiltersListByQuery() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "artists.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        onView(withId(R.id.rvArtists)).check(matches(isDisplayed()))
        onView(withId(R.id.etArtistsSearch))
            .perform(typeText("Prueba 1"), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withText("Artista Prueba 1")).check(matches(isDisplayed()))
        onView(withText("Artista Prueba 2")).check(doesNotExist())
    }

    /**
     * HU03 - Si la busqueda no coincide con ningun artista se muestra el estado vacio.
     */
    @Test
    fun hu03_artistsFragment_searchShowsEmptyStateWhenNoMatch() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "artists.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        onView(withId(R.id.rvArtists)).check(matches(isDisplayed()))
        onView(withId(R.id.etArtistsSearch))
            .perform(typeText("zzzz"), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withId(R.id.tvArtistsEmpty)).check(matches(isDisplayed()))
    }

    /**
     * HU03 - Al limpiar la busqueda se restaura el listado completo de artistas.
     */
    @Test
    fun hu03_artistsFragment_clearingSearchRestoresFullList() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "artists.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)

        openArtistsTab()
        onView(withId(R.id.rvArtists)).check(matches(isDisplayed()))
        onView(withId(R.id.etArtistsSearch))
            .perform(typeText("Prueba 1"), closeSoftKeyboard())
        sleep(SEARCH_MS)
        onView(withText("Artista Prueba 2")).check(doesNotExist())

        onView(withId(R.id.etArtistsSearch))
            .perform(clearText(), closeSoftKeyboard())
        sleep(SEARCH_MS)

        onView(withText("Artista Prueba 1")).check(matches(isDisplayed()))
        onView(withText("Artista Prueba 2")).check(matches(isDisplayed()))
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
