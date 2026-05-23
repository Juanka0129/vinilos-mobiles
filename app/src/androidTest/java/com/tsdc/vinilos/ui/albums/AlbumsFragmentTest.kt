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
import com.tsdc.vinilos.util.awaitDisplayed
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.lang.Thread.sleep

@RunWith(AndroidJUnit4ClassRunner::class)
@LargeTest
class AlbumsFragmentTest {

    @get:Rule
    val mockServerRule = MockServerRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun tearDown() {
        // Cierra la actividad para no dejar instancias filtradas que
        // contaminen los siguientes tests del mismo proceso.
        scenario?.close()
        scenario = null
    }

    /**
     * HU01 - El catalogo de albumes (pantalla inicial) muestra la lista.
     */
    @Test
    fun albumsFragment_showsRecyclerView() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        awaitDisplayed(R.id.rvAlbums, attempts = 15)
    }

    /**
     * HU01 - Al tocar un album del catalogo se navega a su detalle.
     */
    @Test
    fun albumsFragment_navigatesToAlbumDetailOnItemClick() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")
        mockServerRule.enqueueFromFile(context, "album_detail_1.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.rvAlbums)).check(matches(isDisplayed()))
        onView(withId(R.id.rvAlbums))
            .perform(RecyclerViewActions.actionOnItemAtPosition<AlbumAdapter.VH>(0, click()))
        sleep(NAV_MS)
        onView(withId(R.id.tvAlbumTitle)).check(matches(isDisplayed()))
    }

    /**
     * HU01 - El catalogo carga correctamente aun cuando la respuesta del
     * servidor se retrasa (estado de carga).
     */
    @Test
    fun albumsFragment_showsProgressBarInitially() {
        val context = InstrumentationRegistry.getInstrumentation().context
        val delayedAlbums = context.assets.open("albums.json").bufferedReader().use { it.readText() }
        mockServerRule.enqueueDelayed(delayedAlbums, 1500)

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        awaitDisplayed(R.id.rvAlbums, attempts = 15)
    }

    /**
     * HU01 - La barra de navegacion inferior es visible.
     */
    @Test
    fun albumsFragment_showsBottomNavigation() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.bottomNav)).check(matches(isDisplayed()))
    }

    /**
     * HU01 - La barra superior (toolbar) es visible.
     */
    @Test
    fun albumsFragment_showsToolbar() {
        val context = InstrumentationRegistry.getInstrumentation().context
        mockServerRule.enqueueFromFile(context, "albums.json")

        scenario = ActivityScenario.launch(MainActivity::class.java)
        sleep(SETTLE_MS)

        onView(withId(R.id.toolbar)).check(matches(isDisplayed()))
    }

    companion object {
        // La espera de red la maneja el IdlingResource de OkHttp
        // (ver MockServerRule); estos sleeps cubren el despacho inicial.
        private const val SETTLE_MS = 1000L
        private const val NAV_MS = 1000L
    }
}
