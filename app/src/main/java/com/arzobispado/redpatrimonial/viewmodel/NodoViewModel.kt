package com.arzobispado.redpatrimonial.viewmodel

import com.arzobispado.redpatrimonial.R
import com.arzobispado.redpatrimonial.util.texto
import com.arzobispado.redpatrimonial.data.model.*
import com.arzobispado.redpatrimonial.data.repository.AppContainer
import com.arzobispado.redpatrimonial.data.repository.NodoRepository
import com.arzobispado.redpatrimonial.util.Formatos
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.viewModelScope
import com.arzobispado.redpatrimonial.data.local.FavoritosRepository
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Filtros de la pantalla Explorar (CU02). */
data class FiltrosNodo(
    val texto: String = "",
    val tipo: String? = null,
    val comuna: String? = null,
    val soloAbiertos: Boolean = false
)

/**
 * Fichas patrimoniales: mapa, búsqueda con filtros, detalle, favoritos
 * y las acciones del encargado de templo.
 */
class NodoViewModel(
    private val repo: NodoRepository = AppContainer.nodoRepository,
    // Repositorio de favoritos (Room). Se puede reemplazar por otro en pruebas.
    private val repoFavoritos: FavoritosRepository = AppContainer.favoritosRepository
) : BaseViewModel() {

    private val _nodos = MutableStateFlow<List<NodoPatrimonial>>(emptyList())
    val nodos: StateFlow<List<NodoPatrimonial>> = _nodos.asStateFlow()

    private val _filtros = MutableStateFlow(FiltrosNodo())
    val filtros: StateFlow<FiltrosNodo> = _filtros.asStateFlow()

    /** Lista filtrada: se recalcula cada vez que cambian los nodos o los filtros. */
    private val _nodosFiltrados = MutableStateFlow<List<NodoPatrimonial>>(emptyList())
    val nodosFiltrados: StateFlow<List<NodoPatrimonial>> = _nodosFiltrados.asStateFlow()

    private val _comunas = MutableStateFlow<List<String>>(emptyList())
    val comunas: StateFlow<List<String>> = _comunas.asStateFlow()

    /** Guarda la lista de nodos y actualiza las listas que dependen de ella. */
    private fun ponerNodos(lista: List<NodoPatrimonial>) {
        _nodos.value = lista
        _comunas.value = lista.map { it.comuna }.distinct().sorted()
        _nodosFiltrados.value = aplicarFiltros(lista, _filtros.value)
    }

    private val _seleccionado = MutableStateFlow<NodoPatrimonial?>(null)
    val seleccionado: StateFlow<NodoPatrimonial?> = _seleccionado.asStateFlow()

    /** Favoritos guardados en Room: sobreviven aunque se cierre la app. */
    private val _favoritos = MutableStateFlow<Set<Long>>(emptySet())
    val favoritos: StateFlow<Set<Long>> = _favoritos.asStateFlow()

    init {
        cargar()
        // Escucha la base Room: cada cambio en favoritos actualiza _favoritos y la pantalla.
        viewModelScope.launch { repoFavoritos.observar().collect { _favoritos.value = it } }
    }

    fun cargar() = ejecutar { ponerNodos(repo.listar()) }

    fun cargarDetalle(id: Long) {
        _seleccionado.value = _nodos.value.firstOrNull { it.idNodo == id }
        ejecutar { _seleccionado.value = repo.buscar(id) }
    }

    fun nodoPorId(id: Long?): NodoPatrimonial? = _nodos.value.firstOrNull { it.idNodo == id }

    fun actualizarFiltros(f: FiltrosNodo) {
        _filtros.value = f
        _nodosFiltrados.value = aplicarFiltros(_nodos.value, f)
    }

    /** Marca o desmarca el corazón. La escritura va a Room; la pantalla se actualiza sola por el Flow. */
    fun alternarFavorito(id: Long) = viewModelScope.launch { repoFavoritos.alternar(id) }

    // ----- Acciones del encargado de templo -----

    fun cambiarEstado(idNodo: Long, estado: String) =
        ejecutar(exito = texto(R.string.msg_estado_actualizado)) {
            refrescar(repo.cambiarEstado(idNodo, estado))
        }

    fun agregarHorario(idNodo: Long, fecha: String, inicio: String, fin: String, estado: String, motivo: String, alGuardar: () -> Unit) {
        val error = when {
            !Formatos.esFechaValida(fecha) -> R.string.val_fecha_formato
            LocalDate.parse(fecha).isBefore(LocalDate.now()) -> R.string.val_fecha_pasada_horario
            !Formatos.esHoraValida(inicio) || !Formatos.esHoraValida(fin) -> R.string.val_horas_formato
            fin <= inicio -> R.string.val_fin_antes_inicio
            else -> null
        }
        if (error != null) {
            avisar(error)
            return
        }
        ejecutar(exito = texto(R.string.msg_horario_publicado), alTerminar = alGuardar) {
            repo.agregarHorario(idNodo, HorarioExcepcionalRequest(fecha, inicio, fin, estado, motivo.trim()))
            refrescar(repo.buscar(idNodo))
        }
    }

    fun eliminarHorario(idNodo: Long, idHorario: Long) = ejecutar(exito = texto(R.string.msg_horario_eliminado)) {
        repo.eliminarHorario(idHorario)
        refrescar(repo.buscar(idNodo))
    }

    fun actualizarFicha(nodo: NodoPatrimonial, nombre: String, direccion: String, resena: String, estilo: String, anio: Int?, alGuardar: () -> Unit) =
        ejecutar(exito = texto(R.string.msg_ficha_actualizada), alTerminar = alGuardar) {
            val req = NodoRequest(nombre, direccion, nodo.comuna, nodo.tipoNodo, nodo.latitud, nodo.longitud, resena, estilo, anio)
            refrescar(repo.actualizar(nodo.idNodo, req))
        }

    fun agregarRecurso(idNodo: Long, tipo: String, titulo: String, url: String) = ejecutar(exito = texto(R.string.msg_recurso_agregado)) {
        repo.agregarRecurso(idNodo, RecursoRequest(tipo, titulo.trim(), url.trim()))
        refrescar(repo.buscar(idNodo))
    }

    fun eliminarRecurso(idNodo: Long, idRecurso: Long) = ejecutar(exito = texto(R.string.msg_recurso_eliminado)) {
        repo.eliminarRecurso(idRecurso)
        refrescar(repo.buscar(idNodo))
    }

    /** Reemplaza el nodo actualizado en la lista y en el detalle. */
    private fun refrescar(nodo: NodoPatrimonial) {
        ponerNodos(_nodos.value.map { if (it.idNodo == nodo.idNodo) nodo else it })
        if (_seleccionado.value?.idNodo == nodo.idNodo) _seleccionado.value = nodo
    }

    companion object {
        fun aplicarFiltros(lista: List<NodoPatrimonial>, f: FiltrosNodo): List<NodoPatrimonial> = lista
            .filter {
                f.texto.isBlank() || it.nombreOficial.contains(f.texto, true) ||
                    it.direccion.contains(f.texto, true) || it.comuna.contains(f.texto, true) ||
                    it.estiloArquitectonico.contains(f.texto, true)
            }
            .filter { f.tipo == null || it.tipoNodo == f.tipo }
            .filter { f.comuna == null || it.comuna == f.comuna }
            .filter { !f.soloAbiertos || it.estadoActual == EstadosApertura.ABIERTO }
            .sortedBy { it.nombreOficial }
    }
}
