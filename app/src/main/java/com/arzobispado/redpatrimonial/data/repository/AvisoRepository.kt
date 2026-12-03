package com.arzobispado.redpatrimonial.data.repository

import com.arzobispado.redpatrimonial.data.model.*
import com.arzobispado.redpatrimonial.data.remote.AvisoApi

/** Repositorio de avisos comunitarios en tiempo real (ms-avisos). */
class AvisoRepository(private val api: AvisoApi) {

    suspend fun listar(): List<Aviso> = llamar { api.listar(true) }

    /** CU14: publicar aviso / alerta. */
    suspend fun publicar(req: AvisoRequest): Aviso = llamar { api.publicar(req) }

    suspend fun retirar(id: Long): Aviso = llamar { api.retirar(id) }

    suspend fun reportar(id: Long, idUsuario: Long, motivo: String) = llamar { api.reportar(id, ReporteRequest(idUsuario, motivo)) }
}
