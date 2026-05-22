package com.tsdc.vinilos.util

import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId

/**
 * Verifica que la vista [viewId] este visible, reintentando varias veces.
 *
 * Cubre la ventana en la que una vista de estado (error, lista, boton de
 * reintento) se renderiza unos milisegundos despues de que el IdlingResource
 * de OkHttp ya reporto la red como ociosa: la respuesta HTTP ya llego, pero
 * la corrutina/LiveData aun no propago el cambio a la UI.
 */
fun awaitDisplayed(viewId: Int, attempts: Int = 8, gapMs: Long = 500L) {
    repeat(attempts - 1) {
        try {
            onView(withId(viewId)).check(matches(isDisplayed()))
            return
        } catch (e: Throwable) {
            Thread.sleep(gapMs)
        }
    }
    // Ultimo intento: si falla, propaga el error con el detalle de Espresso.
    onView(withId(viewId)).check(matches(isDisplayed()))
}
