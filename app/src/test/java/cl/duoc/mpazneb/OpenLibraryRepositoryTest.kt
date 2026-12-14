
package cl.duoc.mpazneb

import cl.duoc.mpazneb.data.remote.openlibrary.OpenLibraryLibroDto
import cl.duoc.mpazneb.data.remote.openlibrary.OpenLibrarySearchResponse
import cl.duoc.mpazneb.data.remote.openlibrary.OpenLibraryService
import cl.duoc.mpazneb.data.repository.LibroEncontrado
import cl.duoc.mpazneb.data.repository.OpenLibraryRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenLibraryRepositoryTest {

    private val servicio = mockk<OpenLibraryService>()
    private val repo = OpenLibraryRepository(servicio)

    @Test
    fun convierteLosResultadosEnLibros() = runTest {
        coEvery { servicio.buscarLibros("El principito") } returns
            OpenLibrarySearchResponse(
                listOf(
                    OpenLibraryLibroDto(
                        " El Principito ",
                        listOf("Antoine de Saint-Exupéry")
                    ),
                    OpenLibraryLibroDto("Libro sin autor", null),
                    OpenLibraryLibroDto(null, listOf("Otro autor")),
                    OpenLibraryLibroDto("   ", null)
                )
            )

        val resultado = repo.buscar("  El principito  ")

        assertEquals(
            listOf(
                LibroEncontrado(
                    "El Principito",
                    listOf("Antoine de Saint-Exupéry")
                ),
                LibroEncontrado("Libro sin autor", emptyList())
            ),
            resultado
        )

        coVerify(exactly = 1) {
            servicio.buscarLibros("El principito")
        }
    }

    @Test
    fun devuelveListaVaciaCuandoNoHayCoincidencias() = runTest {
        coEvery { servicio.buscarLibros(any()) } returns
            OpenLibrarySearchResponse(emptyList())

        assertEquals(
            emptyList<LibroEncontrado>(),
            repo.buscar("Sin coincidencias")
        )
    }

    @Test
    fun evitaConsultarSiLaBusquedaEstaVacia() = runTest {
        assertEquals(
            emptyList<LibroEncontrado>(),
            repo.buscar("   ")
        )

        coVerify(exactly = 0) {
            servicio.buscarLibros(any())
        }
    }

    @Test
    fun propagaElErrorDeConexion() = runTest {
        val fallo = IOException("Sin conexión")

        coEvery { servicio.buscarLibros(any()) } throws fallo

        val resultado = assertThrows(IOException::class.java) {
            kotlinx.coroutines.runBlocking {
                repo.buscar("El principito")
            }
        }

        assertSame(fallo, resultado)
        assertTrue(resultado.message!!.contains("Sin conexión"))
    }
}
