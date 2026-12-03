package com.arzobispado.redpatrimonial.data.repository

import android.content.Context
import com.arzobispado.redpatrimonial.data.local.AppDatabase
import com.arzobispado.redpatrimonial.data.local.FavoritosRepository
import com.arzobispado.redpatrimonial.data.local.SesionStore
import com.arzobispado.redpatrimonial.data.remote.RetrofitClient

/**
 * Contenedor simple de dependencias (inyección manual).
 * Crea una sola instancia de cada repositorio y los ViewModels la reciben por constructor.
 * Se inicia una vez en [com.arzobispado.redpatrimonial.RedPatrimonialApp.onCreate].
 */
object AppContainer {
    private var base: AppDatabase? = null

    fun iniciar(contexto: Context) {
        SesionStore.iniciar(contexto.applicationContext)
        if (base == null) base = AppDatabase.crear(contexto.applicationContext)
    }

    // "by lazy" = el repositorio se crea la primera vez que se usa, no antes.
    val authRepository by lazy { AuthRepository(RetrofitClient.usuarioApi) }
    val nodoRepository by lazy { NodoRepository(RetrofitClient.nodoApi) }
    val eventoRepository by lazy { EventoRepository(RetrofitClient.eventoApi) }
    val rutaRepository by lazy { RutaRepository(RetrofitClient.rutaApi) }
    val avisoRepository by lazy { AvisoRepository(RetrofitClient.avisoApi) }

    /** Favoritos guardados en Room (en el teléfono). */
    val favoritosRepository: FavoritosRepository by lazy { FavoritosRepository(base?.favoritoDao()) }
}
