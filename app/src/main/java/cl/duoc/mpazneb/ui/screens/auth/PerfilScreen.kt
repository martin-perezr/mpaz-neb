package cl.duoc.mpazneb.ui.screens.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazneb.ui.components.BotonPrincipal
import cl.duoc.mpazneb.ui.components.CampoValidado
import cl.duoc.mpazneb.viewmodel.PerfilViewModel

@Composable
fun PerfilScreen(
    onVolver: () -> Unit,
    vm: PerfilViewModel = viewModel(factory = PerfilViewModel.Factory)
) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {

        Row(
            Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onVolver) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Volver"
                )
            }

            Text("Mi perfil", style = MaterialTheme.typography.titleLarge)
        }

        Box(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                Modifier.widthIn(max = 480.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {

                Text(
                    "Datos de mi cuenta",
                    style = MaterialTheme.typography.headlineMedium
                )

                if (estado.cargando) {

                    CircularProgressIndicator(
                        Modifier.align(Alignment.CenterHorizontally)
                    )

                } else {

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Column(
                            Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {

                            Text(
                                "Perfil: ${estado.rol}",
                                style = MaterialTheme.typography.titleMedium
                            )

                            CampoValidado(
                                valor = estado.alias,
                                onCambio = vm::cambiarAlias,
                                etiqueta = "Alias",
                                error = estado.errorAlias,
                                iconoInicio = Icons.Filled.Person,
                                ayuda = "Entre 4 y 20 caracteres, sin espacios",
                                mostrarValido = true,
                                teclado = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    autoCorrectEnabled = false
                                )
                            )

                            Text(
                                "Para guardar los cambios debes confirmar tu contraseña actual.",
                                style = MaterialTheme.typography.bodyMedium
                            )

                            CampoValidado(
                                valor = estado.claveActual,
                                onCambio = vm::cambiarClaveActual,
                                etiqueta = "Contraseña actual",
                                error = null,
                                iconoInicio = Icons.Filled.Lock,
                                transformacion = PasswordVisualTransformation(),
                                teclado = KeyboardOptions(
                                    keyboardType = KeyboardType.Password
                                )
                            )

                            CampoValidado(
                                valor = estado.nuevaClave,
                                onCambio = vm::cambiarNuevaClave,
                                etiqueta = "Nueva contraseña (opcional)",
                                error = estado.errorNuevaClave,
                                iconoInicio = Icons.Filled.Lock,
                                ayuda = "Mínimo 6 caracteres, letras y números",
                                transformacion = PasswordVisualTransformation(),
                                teclado = KeyboardOptions(
                                    keyboardType = KeyboardType.Password
                                )
                            )

                            if (estado.mensaje != null) {
                                Text(
                                    estado.mensaje.orEmpty(),
                                    color = if (estado.esError)
                                        MaterialTheme.colorScheme.error
                                    else
                                        MaterialTheme.colorScheme.primary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            BotonPrincipal(
                                texto = if (estado.guardando)
                                    "Guardando..."
                                else
                                    "Guardar cambios",
                                onClick = vm::guardar,
                                enabled = estado.puedeGuardar,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}