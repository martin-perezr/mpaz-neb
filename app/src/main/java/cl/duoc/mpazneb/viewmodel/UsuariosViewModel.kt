package cl.duoc.mpazneb.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.mpazneb.contenedor
import cl.duoc.mpazneb.data.repository.AuthRepository
import cl.duoc.mpazneb.data.repository.ResultadoRestablecerClave
import cl.duoc.mpazneb.domain.validation.LoginValidator
import cl.duoc.mpazneb.model.Rol
import cl.duoc.mpazneb.model.Usuario
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class UsuarioAdministrado(
    val id: Long,
    val alias: String,
    val rol: Rol,
    val activo: Boolean
)

data class UsuariosUiState(
    val usuarios: List<UsuarioAdministrado> = emptyList(),
    val usuarioSeleccionado: UsuarioAdministrado? = null,
    val claveTemporal: String = "",
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val sinPermiso: Boolean = false,
    val mensaje: String? = null,
    val mensajeEsError: Boolean = false
) {
    val errorClave: String?
        get() = if (claveTemporal.isNotEmpty()) {
            LoginValidator.validarClave(claveTemporal)
        } else null
}

class UsuariosViewModel(
    private val auth: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(UsuariosUiState())
    val estado: StateFlow<UsuariosUiState> = _estado.asStateFlow()

    init {
        cargarUsuarios()
    }

    private fun cargarUsuarios() {
        viewModelScope.launch {
            val sesion = auth.sesionActual.first()

            if (sesion?.rol != Rol.ADMIN) {
                _estado.update {
                    it.copy(cargando = false, sinPermiso = true)
                }
                return@launch
            }

            auth.observarUsuarios()
                .map { lista ->
                    lista.map { usuario ->
                        UsuarioAdministrado(
                            id = usuario.id,
                            alias = usuario.alias,
                            rol = usuario.rol,
                            activo = usuario.activo
                        )
                    }
                }
                .catch { error ->
                    _estado.update {
                        it.copy(
                            cargando = false,
                            mensaje = error.message
                                ?: "No se pudieron cargar los usuarios.",
                            mensajeEsError = true
                        )
                    }
                }
                .collect { usuarios ->
                    _estado.update {
                        it.copy(
                            usuarios = usuarios,
                            cargando = false
                        )
                    }
                }
        }
    }

    fun seleccionarUsuario(usuario: UsuarioAdministrado) {
        _estado.update {
            it.copy(
                usuarioSeleccionado = usuario,
                claveTemporal = "",
                mensaje = null
            )
        }
    }

    fun cambiarClaveTemporal(valor: String) {
        _estado.update {
            it.copy(claveTemporal = valor, mensaje = null)
        }
    }

    fun cancelarRestablecimiento() {
        _estado.update {
            it.copy(
                usuarioSeleccionado = null,
                claveTemporal = "",
                mensaje = null
            )
        }
    }

    fun restablecerClave() {
        val actual = _estado.value
        val usuario = actual.usuarioSeleccionado ?: return

        val error = LoginValidator.validarClave(actual.claveTemporal)

        if (error != null) {
            _estado.update {
                it.copy(mensaje = error, mensajeEsError = true)
            }
            return
        }

        viewModelScope.launch {
            _estado.update {
                it.copy(guardando = true, mensaje = null)
            }

            when (
                val resultado = auth.restablecerClave(
                    usuarioId = usuario.id,
                    alias = usuario.alias,
                    nuevaClave = actual.claveTemporal
                )
            ) {
                ResultadoRestablecerClave.Exito -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            usuarioSeleccionado = null,
                            claveTemporal = "",
                            mensaje = "Contraseña restablecida. Comunica la contraseña temporal al usuario de forma segura.",
                            mensajeEsError = false
                        )
                    }
                }

                ResultadoRestablecerClave.SinPermiso -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            sinPermiso = true,
                            mensajeEsError = true
                        )
                    }
                }

                ResultadoRestablecerClave.UsuarioNoEncontrado -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "No se encontró al usuario.",
                            mensajeEsError = true
                        )
                    }
                }

                is ResultadoRestablecerClave.DatosInvalidos -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = (it.mensaje
                                ?: "Contraseña no válida."),
                            mensajeEsError = true
                        )
                    }
                }
                ResultadoRestablecerClave.ErrorConexion -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "No se pudo conectar al servidor.",
                            mensajeEsError = true
                        )
                    }
                }

                is ResultadoRestablecerClave.ErrorServidor -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = resultado.mensaje,
                            mensajeEsError = true
                        )
                    }
                }
            }

        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                UsuariosViewModel(contenedor().authRepository)
            }
        }
    }
}