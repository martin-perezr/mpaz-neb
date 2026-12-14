package cl.duoc.mpazneb.data.remote.dto

data class UsuarioRemotoDto(
    val id: Long,
    val alias: String,
    val rol: String,
    val activo: Boolean,
    val ultimoAcceso: Long? = null
)

data class RespuestaSesionRemotaDto(
    val usuario: UsuarioRemotoDto,
    val token: String,
    val venceEn: Long
)

data class CredencialesRequest(
    val alias: String,
    val clave: String
)

data class ActualizarPerfilRemotoRequest(
    val alias: String,
    val claveActual: String,
    val nuevaClave: String? = null
)

data class RestablecerClaveRemotaRequest(
    val nuevaClave: String
)