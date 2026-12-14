package cl.duoc.mpazneb.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import cl.duoc.mpazneb.contenedor
import cl.duoc.mpazneb.data.repository.AuthRepository
import cl.duoc.mpazneb.data.repository.ResultadoPerfil
import cl.duoc.mpazneb.domain.validation.LoginValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PerfilUiState(
    val alias: String = "",
    val rol: String = "",
    val claveActual: String = "",
    val nuevaClave: String = "",
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val mensaje: String? = null,
    val esError: Boolean = false
) {
    val errorAlias: String?
        get() = if (alias.isNotEmpty()) {
            LoginValidator.validarAlias(alias)
        } else null

    val errorNuevaClave: String?
        get() = if (nuevaClave.isNotEmpty()) {
            LoginValidator.validarClave(nuevaClave)
        } else null

    val puedeGuardar: Boolean
        get() = alias.isNotBlank() &&
                claveActual.isNotBlank() &&
                errorAlias == null &&
                errorNuevaClave == null &&
                !cargando &&
                !guardando
}

class PerfilViewModel(
    private val auth: AuthRepository
) : ViewModel() {

    private val _estado = MutableStateFlow(PerfilUiState())
    val estado: StateFlow<PerfilUiState> = _estado.asStateFlow()

    init {
        cargarPerfil()
    }

    private fun cargarPerfil() {
        viewModelScope.launch {
            val usuario = auth.obtenerPerfilActual()

            if (usuario == null) {
                _estado.update {
                    it.copy(
                        cargando = false,
                        mensaje = "No se pudo cargar el perfil.",
                        esError = true
                    )
                }
            } else {
                _estado.update {
                    it.copy(
                        alias = usuario.alias,
                        rol = usuario.rol.etiqueta,
                        cargando = false
                    )
                }
            }
        }
    }

    fun cambiarAlias(valor: String) {
        _estado.update {
            it.copy(alias = valor, mensaje = null)
        }
    }

    fun cambiarClaveActual(valor: String) {
        _estado.update {
            it.copy(claveActual = valor, mensaje = null)
        }
    }

    fun cambiarNuevaClave(valor: String) {
        _estado.update {
            it.copy(nuevaClave = valor, mensaje = null)
        }
    }

    fun guardar() {
        val actual = _estado.value

        if (!actual.puedeGuardar) return

        viewModelScope.launch {
            _estado.update {
                it.copy(guardando = true, mensaje = null)
            }

            when (
                val resultado = auth.actualizarPerfil(
                    alias = actual.alias,
                    claveActual = actual.claveActual,
                    nuevaClave = actual.nuevaClave
                        .takeIf { clave -> clave.isNotBlank() }
                )
            ) {
                is ResultadoPerfil.Exito -> {
                    _estado.update {
                        it.copy(
                            alias = resultado.usuario.alias,
                            rol = resultado.usuario.rol.etiqueta,
                            claveActual = "",
                            nuevaClave = "",
                            guardando = false,
                            mensaje = "Tu perfil se actualizó correctamente.",
                            esError = false
                        )
                    }
                }

                ResultadoPerfil.AliasExistente -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "Ese alias ya está registrado.",
                            esError = true
                        )
                    }
                }

                ResultadoPerfil.ClaveActualIncorrecta -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "La contraseña actual es incorrecta.",
                            esError = true
                        )
                    }
                }

                is ResultadoPerfil.DatosInvalidos -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = resultado.alias
                                ?: resultado.clave
                                ?: "Revisa los datos ingresados.",
                            esError = true
                        )
                    }
                }

                ResultadoPerfil.SesionNoDisponible -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "No se encontró una sesión activa.",
                            esError = true
                        )
                    }
                }

                ResultadoPerfil.ErrorConexion -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = "No se pudo conectar al servidor.",
                            esError = true
                        )
                    }
                }

                is ResultadoPerfil.ErrorServidor -> {
                    _estado.update {
                        it.copy(
                            guardando = false,
                            mensaje = resultado.mensaje,
                            esError = true
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                PerfilViewModel(contenedor().authRepository)
            }
        }
    }
}