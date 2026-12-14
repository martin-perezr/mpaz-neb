package cl.duoc.mpazneb.data.remote

import cl.duoc.mpazneb.data.remote.dto.ActividadDto
import cl.duoc.mpazneb.data.remote.dto.ActividadRequest
import cl.duoc.mpazneb.data.remote.dto.AsignacionDto
import cl.duoc.mpazneb.data.remote.dto.AsignacionRequest
import cl.duoc.mpazneb.data.remote.dto.ValidarCodigoRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import cl.duoc.mpazneb.data.remote.dto.UsuarioRemotoDto
import cl.duoc.mpazneb.data.remote.dto.RespuestaSesionRemotaDto
import cl.duoc.mpazneb.data.remote.dto.CredencialesRequest
import cl.duoc.mpazneb.data.remote.dto.ActualizarPerfilRemotoRequest
import cl.duoc.mpazneb.data.remote.dto.RestablecerClaveRemotaRequest
import retrofit2.http.Header

interface ApiService {
    @GET("api/salud")
    suspend fun salud(): SaludDto

    @GET("api/actividades")
    suspend fun listarActividades(): List<ActividadDto>

    @POST("api/actividades")
    suspend fun crearActividad(@Body solicitud: ActividadRequest): Response<ActividadDto>

    @PUT("api/actividades/{id}")
    suspend fun editarActividad(
        @Path("id") id: Long,
        @Body solicitud: ActividadRequest
    ): Response<ActividadDto>

    @DELETE("api/actividades/{id}")
    suspend fun eliminarActividad(@Path("id") id: Long): Response<Unit>

    @POST("api/asignaciones")
    suspend fun crearAsignacion(@Body solicitud: AsignacionRequest): Response<AsignacionDto>

    @POST("api/codigos/validar")
    suspend fun validarCodigo(@Body solicitud: ValidarCodigoRequest): Response<AsignacionDto>

    // REGISTRO
    @POST("api/usuarios/registro")
    suspend fun registrarUsuario(
        @Body solicitud: CredencialesRequest
    ): Response<RespuestaSesionRemotaDto>

    // INICIO DE SESIÓN
    @POST("api/usuarios/login")
    suspend fun ingresarUsuario(
        @Body solicitud: CredencialesRequest
    ): Response<RespuestaSesionRemotaDto>

    // CONSULTAR PERFIL
    @GET("api/usuarios/perfil")
    suspend fun obtenerPerfilRemoto(
        @Header("Authorization") token: String
    ): Response<UsuarioRemotoDto>

    // MODIFICAR PERFIL
    @PUT("api/usuarios/perfil")
    suspend fun actualizarPerfilRemoto(
        @Header("Authorization") token: String,
        @Body solicitud: ActualizarPerfilRemotoRequest
    ): Response<UsuarioRemotoDto>

    // LISTAR USUARIOS (UTP)
    @GET("api/usuarios")
    suspend fun listarUsuariosRemotos(
        @Header("Authorization") token: String
    ): Response<List<UsuarioRemotoDto>>

    // RESTABLECER CONTRASEÑA (UTP)
    @PUT("api/usuarios/{id}/clave")
    suspend fun restablecerClaveRemota(
        @Header("Authorization") token: String,
        @Path("id") id: Long,
        @Body solicitud: RestablecerClaveRemotaRequest
    ): Response<Unit>

    // CERRAR SESIÓN
    @POST("api/usuarios/logout")
    suspend fun cerrarSesionRemota(
        @Header("Authorization") token: String
    ): Response<Unit>
}

data class SaludDto(val estado: String)

