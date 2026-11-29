package cl.myciclo.eva.ui.screens.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import cl.myciclo.eva.data.remote.ClimaActual
import cl.myciclo.eva.data.remote.ClimaRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ClimaEstado {
    data object Cargando : ClimaEstado
    data object Error : ClimaEstado
    data class Disponible(val clima: ClimaActual) : ClimaEstado
}

class ClimaViewModel(private val repository: ClimaRepository) : ViewModel() {
    private val _estado = MutableStateFlow<ClimaEstado>(ClimaEstado.Error)
    val estado = _estado.asStateFlow()

    init { consultar() }

    fun consultar() {
        if (_estado.value == ClimaEstado.Cargando) return
        _estado.value = ClimaEstado.Cargando
        viewModelScope.launch {
            try {
                _estado.value = ClimaEstado.Disponible(repository.consultar())
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _estado.value = ClimaEstado.Error
            }
        }
    }
}
