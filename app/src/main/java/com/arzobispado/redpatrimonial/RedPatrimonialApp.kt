package com.arzobispado.redpatrimonial

import android.app.Application
import com.arzobispado.redpatrimonial.data.repository.AppContainer

/** Punto de entrada de la app: prepara la base Room y la sesión guardada antes de abrir cualquier pantalla. */
class RedPatrimonialApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContainer.iniciar(this)
    }
}
