package cl.duoc.mpazneb.data.repository

import cl.duoc.mpazneb.data.local.UsuarioDao
import cl.duoc.mpazneb.data.seguridad.Hash
import cl.duoc.mpazneb.data.sesion.SesionUsuario
import cl.duoc.mpazneb.data.sesion.SessionManager
import cl.duoc.mpazneb.domain.validation.LoginValidator
import cl.duoc.mpazneb.model.Rol
import cl.duoc.mpazneb.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import cl.duoc.mpazneb.data.remote.ApiService
import cl.duoc.mpazneb.data.remote.dto.CredencialesRequest
import java.io.IOException
import cl.duoc.mpazneb.data.remote.dto.ActualizarPerfilRemotoRequest
import cl.duoc.mpazneb.data.remote.dto.UsuarioRemotoDto
import cl.duoc.mpazneb.data.remote.dto.RestablecerClaveRemotaRequest
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
sealed interface ResultadoLogin {
    data class Exito(val usuario: Usuario) : ResultadoLogin
    data object CredencialesInvalidas : ResultadoLogin
    data object CuentaInactiva : ResultadoLogin
    data object ErrorConexion : ResultadoLogin
    data class ErrorServidor(val mensaje: String) : ResultadoLogin
    data class Bloqueado(val segundos: Int) : ResultadoLogin
}

sealed interface ResultadoRegistro {
    data class Exito(val usuarioId: Long) : ResultadoRegistro
    data object AliasExistente : ResultadoRegistro
    data object ErrorConexion : ResultadoRegistro
    data class ErrorServidor(val mensaje: String) : ResultadoRegistro

    data class DatosInvalidos(
        val alias: String?,
        val clave: String?
    ) : ResultadoRegistro
}

sealed interface ResultadoPerfil {
    data class Exito(val usuario: Usuario) : ResultadoPerfil
    data object ErrorConexion : ResultadoPerfil
    data class ErrorServidor(val mensaje: String) : ResultadoPerfil
    data class DatosInvalidos(
        val alias: String? = null,
        val clave: String? = null
    ) : ResultadoPerfil

    data object AliasExistente : ResultadoPerfil
    data object SesionNoDisponible : ResultadoPerfil
    data object ClaveActualIncorrecta : ResultadoPerfil
}
sealed interface ResultadoRestablecerClave {
    data object Exito : ResultadoRestablecerClave
    data object SinPermiso : ResultadoRestablecerClave
    data object UsuarioNoEncontrado : ResultadoRestablecerClave
    data class DatosInvalidos(val mensaje: String) : ResultadoRestablecerClave
    data object ErrorConexion : ResultadoRestablecerClave
    data class ErrorServidor(val mensaje: String) : ResultadoRestablecerClave
}
class AuthRepository(
    private val dao: UsuarioDao,
    private val sesion: SessionManager,
    private val reloj: () -> Long = System::currentTimeMillis,
    private val api: ApiService? = null
) {
    private var fallidos = 0
    private var bloqueadoHasta = 0L

    val sesionActual: Flow<SesionUsuario?> = sesion.sesion

    fun observarUsuarios(): Flow<List<Usuario>> = flow {
        if (api != null) {
            val actual = sesionActual.first()

            val token = actual?.token
                ?: throw IOException(
                    "Debes iniciar sesión nuevamente para consultar los usuarios del servidor."
                )

            if (actual.rol != Rol.ADMIN) {
                throw IOException("Solo UTP puede consultar los usuarios.")
            }

            val respuesta = api.listarUsuariosRemotos(
                "Bearer $token"
            )

            if (!respuesta.isSuccessful) {
                throw IOException(
                    "No se pudieron consultar los usuarios. HTTP ${respuesta.code()}"
                )
            }

            val usuarios = respuesta.body()
                ?: throw IOException("El servidor devolvió una lista vacía no válida.")

            emit(usuarios.mapNotNull(::convertirUsuarioRemoto))
        } else {
            emitAll(dao.observarUsuarios())
        }
    }

    suspend fun ingresar(alias: String, clave: String): ResultadoLogin {
        val ahora = reloj()

        if (ahora < bloqueadoHasta) {
            return ResultadoLogin.Bloqueado(
                ((bloqueadoHasta - ahora) / 1000).toInt() + 1
            )
        }

        var falloRed = false

        // Primero intentamos autenticar contra Spring Boot.
        if (api != null) {
            try {
                val respuesta = api.ingresarUsuario(
                    CredencialesRequest(alias.trim(), clave)
                )

                if (respuesta.isSuccessful) {
                    val remoto = respuesta.body()
                        ?: return ResultadoLogin.ErrorServidor(
                            "El servidor devolvió una respuesta vacía."
                        )

                    val usuarioRemoto = remoto.usuario

                    val rol = runCatching {
                        Rol.valueOf(usuarioRemoto.rol)
                    }.getOrNull() ?: return ResultadoLogin.ErrorServidor(
                        "El servidor devolvió un rol desconocido."
                    )

                    if (!usuarioRemoto.activo) {
                        return ResultadoLogin.CuentaInactiva
                    }

                    sesion.guardarRemota(
                        id = usuarioRemoto.id,
                        alias = usuarioRemoto.alias,
                        rol = rol,
                        token = remoto.token
                    )

                    fallidos = 0

                    return ResultadoLogin.Exito(
                        Usuario(
                            id = usuarioRemoto.id,
                            alias = usuarioRemoto.alias,
                            rol = rol,
                            hashClave = "",
                            sal = "",
                            activo = true,
                            ultimoAcceso = usuarioRemoto.ultimoAcceso
                        )
                    )
                }

                return when (respuesta.code()) {
                    401 -> ResultadoLogin.CredencialesInvalidas
                    403 -> ResultadoLogin.CuentaInactiva
                    else -> ResultadoLogin.ErrorServidor(
                        "Error del servidor: ${respuesta.code()}"
                    )
                }

            } catch (e: IOException) {
                falloRed = true
            }
        }

        // Respaldo local si el servidor no está disponible.
        val usuario = dao.buscarPorAlias(alias.trim())

        if (usuario == null ||
            Hash.sha256(clave, usuario.sal) != usuario.hashClave
        ) {
            if (falloRed) return ResultadoLogin.ErrorConexion

            fallidos++

            if (fallidos >= 3) {
                fallidos = 0
                bloqueadoHasta = ahora + 60_000
                return ResultadoLogin.Bloqueado(60)
            }

            return ResultadoLogin.CredencialesInvalidas
        }

        if (!usuario.activo) return ResultadoLogin.CuentaInactiva

        fallidos = 0
        dao.registrarAcceso(usuario.id, ahora)
        sesion.guardar(usuario)

        return ResultadoLogin.Exito(usuario)
    }

    /**
     * Registro público.
     * Las cuentas nuevas reciben el rol DOCENTE.
     */
    suspend fun registrarDocente(
        alias: String,
        clave: String
    ): ResultadoRegistro {

        val aliasLimpio = alias.trim()
        val errores = LoginValidator.validar(aliasLimpio, clave)

        if (!errores.valido) {
            return ResultadoRegistro.DatosInvalidos(
                alias = errores.alias,
                clave = errores.clave
            )
        }

        // Registro remoto cuando Retrofit está configurado.
        if (api != null) {
            return try {
                val respuesta = api.registrarUsuario(
                    CredencialesRequest(aliasLimpio, clave)
                )

                when {
                    respuesta.isSuccessful -> {
                        val remoto = respuesta.body()
                            ?: return ResultadoRegistro.ErrorServidor(
                                "El servidor devolvió una respuesta vacía."
                            )

                        val usuario = remoto.usuario

                        val rol = runCatching {
                            Rol.valueOf(usuario.rol)
                        }.getOrNull()

                        if (rol != Rol.DOCENTE || !usuario.activo) {
                            return ResultadoRegistro.ErrorServidor(
                                "El servidor devolvió un perfil no válido."
                            )
                        }

                        sesion.guardarRemota(
                            id = usuario.id,
                            alias = usuario.alias,
                            rol = rol,
                            token = remoto.token
                        )

                        ResultadoRegistro.Exito(usuario.id)
                    }

                    respuesta.code() == 409 ->
                        ResultadoRegistro.AliasExistente

                    respuesta.code() == 400 ->
                        ResultadoRegistro.DatosInvalidos(
                            alias = null,
                            clave = "El servidor rechazó los datos ingresados."
                        )

                    else -> ResultadoRegistro.ErrorServidor(
                        "Error del servidor: ${respuesta.code()}"
                    )
                }
            } catch (e: IOException) {
                ResultadoRegistro.ErrorConexion
            } catch (e: Exception) {
                ResultadoRegistro.ErrorServidor(
                    e.localizedMessage ?: "No se pudo completar el registro."
                )
            }
        }

        // Respaldo para pruebas unitarias sin API configurada.
        if (dao.contarPorAlias(aliasLimpio) > 0) {
            return ResultadoRegistro.AliasExistente
        }

        val sal = Hash.nuevaSal()

        val usuario = Usuario(
            alias = aliasLimpio,
            rol = Rol.DOCENTE,
            hashClave = Hash.sha256(clave, sal),
            sal = sal
        )

        val id = dao.insertar(usuario)

        return ResultadoRegistro.Exito(id)
    }

    suspend fun obtenerPerfilActual(): Usuario? {
        val actual = sesionActual.first() ?: return null

        if (api != null && actual.token != null) {
            return try {
                val respuesta = api.obtenerPerfilRemoto(
                    "Bearer ${actual.token}"
                )

                if (!respuesta.isSuccessful) return null

                val remoto = respuesta.body() ?: return null
                val usuario = convertirUsuarioRemoto(remoto) ?: return null

                sesion.guardarRemota(
                    usuario.id,
                    usuario.alias,
                    usuario.rol,
                    actual.token
                )
                usuario
            } catch (e: IOException) {
                null
            }
        }
        return dao.buscarPorId(actual.id)
    }
    suspend fun actualizarPerfil(
        alias: String,
        claveActual: String,
        nuevaClave: String?
    ): ResultadoPerfil {

        val actual = sesionActual.first()
            ?: return ResultadoPerfil.SesionNoDisponible
        if (api != null && actual.token != null) {
            return try {
                val respuesta = api.actualizarPerfilRemoto(
                    token = "Bearer ${actual.token}",
                    solicitud = ActualizarPerfilRemotoRequest(
                        alias = alias.trim(),
                        claveActual = claveActual,
                        nuevaClave = nuevaClave?.takeIf { it.isNotBlank() }
                    )
                )

                when {
                    respuesta.isSuccessful -> {
                        val remoto = respuesta.body()
                            ?: return ResultadoPerfil.ErrorServidor(
                                "El servidor devolvió una respuesta vacía."
                            )

                        val usuario = convertirUsuarioRemoto(remoto)
                            ?: return ResultadoPerfil.ErrorServidor(
                                "El servidor devolvió un rol desconocido."
                            )

                        sesion.guardarRemota(
                            usuario.id,
                            usuario.alias,
                            usuario.rol,
                            actual.token
                        )

                        ResultadoPerfil.Exito(usuario)
                    }

                    respuesta.code() == 409 -> ResultadoPerfil.AliasExistente

                    respuesta.code() == 401 -> ResultadoPerfil.ErrorServidor(
                        "La sesión venció o la contraseña actual es incorrecta."
                    )

                    respuesta.code() == 400 -> ResultadoPerfil.DatosInvalidos(
                        alias = "Revisa los datos ingresados."
                    )

                    else -> ResultadoPerfil.ErrorServidor(
                        "Error del servidor: ${respuesta.code()}"
                    )
                }
            } catch (e: IOException) {
                ResultadoPerfil.ErrorConexion
            } catch (e: Exception) {
                ResultadoPerfil.ErrorServidor(
                    e.localizedMessage ?: "No se pudo actualizar el perfil."
                )
            }
        }

        val usuario = dao.buscarPorId(actual.id)
            ?: return ResultadoPerfil.SesionNoDisponible

        val aliasLimpio = alias.trim()
        val errorAlias = LoginValidator.validarAlias(aliasLimpio)

        val claveNueva = nuevaClave?.takeIf { it.isNotBlank() }
        val errorClave = claveNueva?.let {
            LoginValidator.validarClave(it)
        }

        if (errorAlias != null || errorClave != null) {
            return ResultadoPerfil.DatosInvalidos(
                alias = errorAlias,
                clave = errorClave
            )
        }

        if (Hash.sha256(claveActual, usuario.sal) != usuario.hashClave) {
            return ResultadoPerfil.ClaveActualIncorrecta
        }

        if (dao.aliasUsadoPorOtro(aliasLimpio, usuario.id) > 0) {
            return ResultadoPerfil.AliasExistente
        }

        if (aliasLimpio != usuario.alias) {
            dao.actualizarAlias(usuario.id, aliasLimpio)
        }

        if (claveNueva != null) {
            val nuevaSal = Hash.nuevaSal()
            dao.actualizarClave(
                usuario.id,
                Hash.sha256(claveNueva, nuevaSal),
                nuevaSal
            )
        }

        val actualizado = dao.buscarPorId(usuario.id)
            ?: return ResultadoPerfil.SesionNoDisponible

        sesion.guardar(actualizado)

        return ResultadoPerfil.Exito(actualizado)
    }
    suspend fun restablecerClave(
        usuarioId: Long,
        alias: String,
        nuevaClave: String
    ): ResultadoRestablecerClave {

        val actual = sesionActual.first()
            ?: return ResultadoRestablecerClave.SinPermiso

        if (actual.rol != Rol.ADMIN) {
            return ResultadoRestablecerClave.SinPermiso
        }

        val error = LoginValidator.validarClave(nuevaClave)

        if (error != null) {
            return ResultadoRestablecerClave.DatosInvalidos(error)
        }

        // Operación remota.
        if (api != null) {
            val token = actual.token
                ?: return ResultadoRestablecerClave.ErrorServidor(
                    "Inicia sesión nuevamente con tu cuenta UTP."
                )

            return try {
                val respuesta = api.restablecerClaveRemota(
                    token = "Bearer $token",
                    id = usuarioId,
                    solicitud = RestablecerClaveRemotaRequest(nuevaClave)
                )

                when {
                    respuesta.isSuccessful ->
                        ResultadoRestablecerClave.Exito

                    respuesta.code() == 401 || respuesta.code() == 403 ->
                        ResultadoRestablecerClave.SinPermiso

                    respuesta.code() == 404 ->
                        ResultadoRestablecerClave.UsuarioNoEncontrado

                    respuesta.code() == 400 ->
                        ResultadoRestablecerClave.DatosInvalidos(
                            "La contraseña no cumple los requisitos."
                        )

                    else ->
                        ResultadoRestablecerClave.ErrorServidor(
                            "Error del servidor: ${respuesta.code()}"
                        )
                }
            } catch (e: IOException) {
                ResultadoRestablecerClave.ErrorConexion
            } catch (e: Exception) {
                ResultadoRestablecerClave.ErrorServidor(
                    e.localizedMessage ?: "No se pudo restablecer la contraseña."
                )
            }
        }

        // Respaldo local para pruebas sin Retrofit.
        val usuario = dao.buscarPorAlias(alias.trim())
            ?: return ResultadoRestablecerClave.UsuarioNoEncontrado

        val sal = Hash.nuevaSal()

        dao.actualizarClave(
            usuario.id,
            Hash.sha256(nuevaClave, sal),
            sal
        )

        return ResultadoRestablecerClave.Exito
    }
    private fun convertirUsuarioRemoto(dto: UsuarioRemotoDto): Usuario? {
        val rol = runCatching { Rol.valueOf(dto.rol) }.getOrNull()
            ?: return null

        return Usuario(
            id = dto.id,
            alias = dto.alias,
            rol = rol,
            hashClave = "",
            sal = "",
            activo = dto.activo,
            ultimoAcceso = dto.ultimoAcceso
        )
    }
    suspend fun cerrarSesion() = sesion.cerrar()
}