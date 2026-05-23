package com.tsdc.vinilos.util

import android.content.Context
import androidx.test.espresso.IdlingRegistry
import androidx.test.espresso.IdlingResource
import com.jakewharton.espresso.OkHttp3IdlingResource
import com.tsdc.vinilos.network.NetworkModule
import com.tsdc.vinilos.network.VinylsApiService
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.RecordedRequest
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class MockServerRule : TestWatcher() {

    lateinit var server: MockWebServer
        private set

    lateinit var api: VinylsApiService
        private set

    private var _baseUrl: String = ""

    // IdlingResource que mantiene a Espresso esperando mientras OkHttp tenga
    // llamadas en curso. Elimina la dependencia de sleeps para la red.
    private var idlingResource: IdlingResource? = null

    override fun starting(description: Description) {
        super.starting(description)
        server = MockWebServer()
        server.start()
        _baseUrl = server.url("/").toString()

        val client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BODY
            })
            .build()

        api = Retrofit.Builder()
            .baseUrl(_baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(VinylsApiService::class.java)

        NetworkModule.setBaseUrlForTesting(_baseUrl)

        // Espresso esperara automaticamente a que terminen las llamadas HTTP
        // del cliente de la app antes de ejecutar cada accion/asercion.
        OkHttp3IdlingResource.create("okhttp", NetworkModule.client).also {
            idlingResource = it
            IdlingRegistry.getInstance().register(it)
        }
    }

    override fun finished(description: Description) {
        super.finished(description)
        idlingResource?.let { IdlingRegistry.getInstance().unregister(it) }
        idlingResource = null
        NetworkModule.resetBaseUrl()
        server.shutdown()
    }

    fun enqueue(jsonResponse: String, statusCode: Int = 200) {
        server.enqueue(
            MockResponse()
                .setResponseCode(statusCode)
                .setBody(jsonResponse)
                .addHeader("Content-Type", "application/json")
        )
    }

    fun enqueueFromFile(context: Context, fileName: String, statusCode: Int = 200) {
        val inputStream = context.assets.open(fileName)
        val jsonResponse = inputStream.bufferedReader().use { it.readText() }
        enqueue(jsonResponse, statusCode)
    }

    fun enqueueDelayed(
        jsonResponse: String,
        delayMs: Long,
        statusCode: Int = 200
    ) {
        server.enqueue(
            MockResponse()
                .setResponseCode(statusCode)
                .setBody(jsonResponse)
                .setHeadersDelay(delayMs, TimeUnit.MILLISECONDS)
                .addHeader("Content-Type", "application/json")
        )
    }

    /**
     * Configura un dispatcher basado en rutas URL en lugar de una cola FIFO.
     * Util cuando multiples corrutinas hacen peticiones concurrentes y el orden
     * de llegada al servidor no esta garantizado (ej. CollectorViewModel.init).
     *
     * @param routes Mapa de patron Regex → cuerpo JSON de respuesta (codigo 200).
     * @param fallbackStatusCode Codigo devuelto si ninguna ruta coincide.
     */
    fun useRouteDispatcher(
        routes: Map<Regex, String>,
        fallbackStatusCode: Int = 404
    ) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path ?: ""
                for ((pattern, body) in routes) {
                    if (pattern.containsMatchIn(path)) {
                        return MockResponse()
                            .setResponseCode(200)
                            .setBody(body)
                            .addHeader("Content-Type", "application/json")
                    }
                }
                return MockResponse()
                    .setResponseCode(fallbackStatusCode)
                    .setBody("{}")
            }
        }
    }

    /**
     * Igual que useRouteDispatcher pero permite especificar el codigo HTTP
     * por ruta. Util para endpoints POST/PUT que deben responder con 201.
     *
     * @param routes Mapa de patron Regex → Pair(statusCode, cuerpo JSON).
     * @param fallbackStatusCode Codigo devuelto si ninguna ruta coincide.
     */
    fun useRouteDispatcherWithStatus(
        routes: Map<Regex, Pair<Int, String>>,
        fallbackStatusCode: Int = 404
    ) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path ?: ""
                for ((pattern, response) in routes) {
                    if (pattern.containsMatchIn(path)) {
                        val (statusCode, body) = response
                        return MockResponse()
                            .setResponseCode(statusCode)
                            .setBody(body)
                            .addHeader("Content-Type", "application/json")
                    }
                }
                return MockResponse()
                    .setResponseCode(fallbackStatusCode)
                    .setBody("{}")
            }
        }
    }
}
