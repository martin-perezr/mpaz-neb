package cl.duoc.mpazneb.ui.screens.auth

import androidx.compose.foundation.background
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
import cl.duoc.mpazneb.ui.theme.Grafito
import cl.duoc.mpazneb.viewmodel.RegistroViewModel

@Composable
fun RegistroScreen(
    onVolver: () -> Unit,
    vm: RegistroViewModel = viewModel(factory = RegistroViewModel.Factory)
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

            Text("MPAZ NEB", style = MaterialTheme.typography.titleLarge)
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
                    if (estado.registrado) "¡Registro exitoso!"
                    else "Crear cuenta",
                    style = MaterialTheme.typography.headlineMedium
                )

                if (estado.registrado) {

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Column(
                            Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                "Tu cuenta de docente fue creada correctamente. " +
                                        "Ya puedes ingresar con tu alias y contraseña.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Grafito
                            )

                            BotonPrincipal(
                                texto = "Volver al inicio de sesión",
                                onClick = onVolver,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                } else {

                    Text(
                        "Completa los datos para crear tu cuenta docente.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Grafito
                    )

                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = Color.White
                        )
                    ) {
                        Column(
                            Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {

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

                            CampoValidado(
                                valor = estado.clave,
                                onCambio = vm::cambiarClave,
                                etiqueta = "Contraseña",
                                error = estado.errorClave,
                                iconoInicio = Icons.Filled.Lock,
                                mostrarValido = true,
                                transformacion = PasswordVisualTransformation(),
                                teclado = KeyboardOptions(
                                    keyboardType = KeyboardType.Password
                                )
                            )

                            CampoValidado(
                                valor = estado.confirmarClave,
                                onCambio = vm::cambiarConfirmacion,
                                etiqueta = "Confirmar contraseña",
                                error = estado.errorConfirmacion,
                                iconoInicio = Icons.Filled.Lock,
                                mostrarValido = true,
                                transformacion = PasswordVisualTransformation(),
                                teclado = KeyboardOptions(
                                    keyboardType = KeyboardType.Password
                                )
                            )

                            if (estado.mensaje != null) {
                                Text(
                                    estado.mensaje.orEmpty(),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            BotonPrincipal(
                                texto = if (estado.cargando) "Registrando..."
                                else "Crear cuenta",
                                onClick = vm::registrar,
                                enabled = !estado.cargando,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Text(
                                "Las cuentas creadas desde este formulario " +
                                        "tienen el perfil Docente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = Grafito
                            )
                        }
                    }
                }
            }
        }
    }
}