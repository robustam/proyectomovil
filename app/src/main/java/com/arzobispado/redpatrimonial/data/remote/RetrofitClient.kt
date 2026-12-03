package com.arzobispado.redpatrimonial.data.remote

import com.arzobispado.redpatrimonial.BuildConfig
import com.arzobispado.redpatrimonial.data.local.SesionStore
import com.arzobispado.redpatrimonial.util.Idioma
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/** Crea un cliente Retrofit por cada microservicio, con el token y el idioma en cada petición. */
object RetrofitClient {

    /**
     * Agrega a cada petición:
     *  - Authorization: Bearer <token>   (si hay sesión)
     *  - Accept-Language: es | en        (el backend responde los mensajes en ese idioma)
     * Si el servidor responde 401 a una petición con token, la sesión venció: se cierra.
     */
    private val autenticacion = Interceptor { cadena ->
        val token = SesionStore.token()
        val peticion = cadena.request().newBuilder()
            .header("Accept-Language", Idioma.codigoActual())
            .apply { if (token != null) header("Authorization", "Bearer $token") }
            .build()
        val respuesta = cadena.proceed(peticion)
        if (respuesta.code == 401 && token != null) SesionStore.marcarExpirada()
        respuesta
    }

    private val http: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(ApiConfig.TIMEOUT_SEGUNDOS, TimeUnit.SECONDS)
            .readTimeout(ApiConfig.TIMEOUT_SEGUNDOS * 2, TimeUnit.SECONDS)
            .addInterceptor(autenticacion)
            .apply {
                // Registro de peticiones SOLO en debug y sin cabeceras (no se imprime el token en el Logcat)
                if (BuildConfig.DEBUG) addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
            }
            .build()
    }

    private fun retrofit(baseUrl: String): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    val usuarioApi: UsuarioApi by lazy { retrofit(ApiConfig.URL_USUARIOS).create(UsuarioApi::class.java) }
    val nodoApi: NodoApi by lazy { retrofit(ApiConfig.URL_NODOS).create(NodoApi::class.java) }
    val eventoApi: EventoApi by lazy { retrofit(ApiConfig.URL_EVENTOS).create(EventoApi::class.java) }
    val rutaApi: RutaApi by lazy { retrofit(ApiConfig.URL_RUTAS).create(RutaApi::class.java) }
    val avisoApi: AvisoApi by lazy { retrofit(ApiConfig.URL_AVISOS).create(AvisoApi::class.java) }
}
