package cl.duoc.mpazneb.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.mpazneb.contenedor
import cl.duoc.mpazneb.data.repository.AuthRepository
import cl.duoc.mpazneb.data.repository.ResultadoRegistro
import cl.duoc.mpazneb.domain.validation.LoginValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistroUiState(
    val alias: String = "",
    val clave: String = "",
    val confirmarClave: String = "",
    val cargando: Boolean = false,
    val intentoEnviar: Boolean = false,
    val mensaje: String? = null,
    val registrado: Boolean = false
) {
    val errorAlias: String?
        get() = if (alias.isNotEmpty() || intentoEnviar)
            LoginValidator.validarAlias(alias) else null

    val errorClave: String?
        get() = if (clave.isNotEmpty() || intentoEnviar)
            LoginValidator.validarClave(clave) else null

    val errorConfirmacion: String?
        get() = if (confirmarClave.isNotEmpty() || intentoEnviar) {
            when {
                confirmarClave.isEmpty() -> "Confirma tu contraseña"
                confirmarClave != clave -> "Las contraseñas no coinciden"
                else -> null
            }
        } else null

    val puedeRegistrar: Boolean
        get() = errorAlias == null &&
                errorClave == null &&
                confirmarClave.isNotEmpty() &&
                confirmarClave == clave &&
                !cargando
}

class RegistroViewModel(
    private val auth: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(RegistroUiState())
    val estado: StateFlow<RegistroUiState> = _estado.asStateFlow()

    fun cambiarAlias(valor: String) =
        _estado.update { it.copy(alias = valor, mensaje = null) }

    fun cambiarClave(valor: String) =
        _estado.update { it.copy(clave = valor, mensaje = null) }

    fun cambiarConfirmacion(valor: String) =
        _estado.update { it.copy(confirmarClave = valor, mensaje = null) }

    fun registrar() {
        _estado.update { it.copy(intentoEnviar = true) }

        val actual = _estado.value
        if (!actual.puedeRegistrar) return

        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, mensaje = null) }

            when (val resultado = auth.registrarDocente(actual.alias, actual.clave)) {
                is ResultadoRegistro.Exito -> {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            registrado = true
                        )
                    }
                }

                ResultadoRegistro.AliasExistente -> {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            mensaje = "Este alias ya está registrado."
                        )
                    }
                }

                is ResultadoRegistro.DatosInvalidos -> {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            mensaje = "Revisa los datos ingresados."
                        )
                    }
                }
                ResultadoRegistro.ErrorConexion -> {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            mensaje = "No se pudo conectar al servidor.",
                            registrado = false
                        )
                    }
                }

                is ResultadoRegistro.ErrorServidor -> {
                    _estado.update {
                        it.copy(
                            cargando = false,
                            mensaje = resultado.mensaje,
                            registrado = false
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                RegistroViewModel(contenedor().authRepository)
            }
        }
    }
}