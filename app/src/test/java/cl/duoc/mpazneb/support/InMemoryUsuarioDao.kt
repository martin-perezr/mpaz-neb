
package cl.duoc.mpazneb.support

import cl.duoc.mpazneb.data.local.UsuarioDao
import cl.duoc.mpazneb.model.Rol
import cl.duoc.mpazneb.model.Usuario
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

class InMemoryUsuarioDao : UsuarioDao {

    val usuarios = mutableListOf<Usuario>()
    private val usuariosFlow = MutableStateFlow<List<Usuario>>(emptyList())

    private fun publicarCambios() {
        usuariosFlow.value = usuarios.toList()
    }

    override suspend fun insertar(usuario: Usuario): Long {
        val id = (usuarios.maxOfOrNull { it.id } ?: 0) + 1
        usuarios += usuario.copy(id = id)
        publicarCambios()
        return id
    }

    override suspend fun buscarPorAlias(alias: String): Usuario? =
        usuarios.firstOrNull {
            it.alias.equals(alias.trim(), ignoreCase = true)
        }

    override suspend fun buscarPorId(id: Long): Usuario? =
        usuarios.firstOrNull { it.id == id }

    override fun observarUsuarios(): Flow<List<Usuario>> = usuariosFlow

    override suspend fun contarPorAlias(alias: String): Int =
        usuarios.count { it.alias.equals(alias.trim(), ignoreCase = true) }

    override suspend fun aliasUsadoPorOtro(alias: String, id: Long): Int =
        usuarios.count {
            it.id != id && it.alias.equals(alias.trim(), ignoreCase = true)
        }

    override suspend fun actualizarAlias(id: Long, alias: String) {
        val index = usuarios.indexOfFirst { it.id == id }
        if (index >= 0) {
            usuarios[index] = usuarios[index].copy(alias = alias)
            publicarCambios()
        }
    }

    override suspend fun actualizarClave(id: Long, hashClave: String, sal: String) {
        val index = usuarios.indexOfFirst { it.id == id }
        if (index >= 0) {
            usuarios[index] = usuarios[index].copy(
                hashClave = hashClave,
                sal = sal
            )
            publicarCambios()
        }
    }

    override suspend fun actualizarRol(id: Long, rol: Rol) {
        val index = usuarios.indexOfFirst { it.id == id }
        if (index >= 0) {
            usuarios[index] = usuarios[index].copy(rol = rol)
            publicarCambios()
        }
    }

    override suspend fun actualizarEstado(id: Long, activo: Boolean) {
        val index = usuarios.indexOfFirst { it.id == id }
        if (index >= 0) {
            usuarios[index] = usuarios[index].copy(activo = activo)
            publicarCambios()
        }
    }

    override suspend fun registrarAcceso(id: Long, fecha: Long) {
        val index = usuarios.indexOfFirst { it.id == id }
        if (index >= 0) {
            usuarios[index] = usuarios[index].copy(ultimoAcceso = fecha)
            publicarCambios()
        }
    }
}
