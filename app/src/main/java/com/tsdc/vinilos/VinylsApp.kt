package com.tsdc.vinilos

import android.app.Application
import com.tsdc.vinilos.database.VinylsDatabase

class VinylsApp : Application() {

    val database: VinylsDatabase by lazy {
        VinylsDatabase.getInstance(this)
    }

    override fun onCreate() {
        super.onCreate()
        // Inicializa la base de datos Room al arrancar la app
        database
    }
}
