package cl.duoc.mpazneb.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import cl.duoc.mpazneb.model.Rol
import cl.duoc.mpazneb.model.Usuario
import kotlinx.coroutines.flow.Flow

@Dao
interface UsuarioDao {

    @Insert
    suspend fun insertar(usuario: Usuario): Long

    @Query("SELECT * FROM usuarios WHERE alias = :alias LIMIT 1")
    suspend fun buscarPorAlias(alias: String): Usuario?

    @Query("SELECT * FROM usuarios WHERE id = :id LIMIT 1")
    suspend fun buscarPorId(id: Long): Usuario?

    @Query("SELECT * FROM usuarios ORDER BY alias")
    fun observarUsuarios(): Flow<List<Usuario>>

    @Query("SELECT COUNT(*) FROM usuarios WHERE alias = :alias")
    suspend fun contarPorAlias(alias: String): Int

    @Query("SELECT COUNT(*) FROM usuarios WHERE alias = :alias AND id != :id")
    suspend fun aliasUsadoPorOtro(alias: String, id: Long): Int

    @Query("UPDATE usuarios SET alias = :alias WHERE id = :id")
    suspend fun actualizarAlias(id: Long, alias: String)

    @Query("UPDATE usuarios SET hashClave = :hashClave, sal = :sal WHERE id = :id")
    suspend fun actualizarClave(id: Long, hashClave: String, sal: String)

    @Query("UPDATE usuarios SET rol = :rol WHERE id = :id")
    suspend fun actualizarRol(id: Long, rol: Rol)

    @Query("UPDATE usuarios SET activo = :activo WHERE id = :id")
    suspend fun actualizarEstado(id: Long, activo: Boolean)

    @Query("UPDATE usuarios SET ultimoAcceso = :fecha WHERE id = :id")
    suspend fun registrarAcceso(id: Long, fecha: Long)
}