package cl.duoc.mpazneb.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import cl.duoc.mpazneb.ui.components.MarcoAdulto
import cl.duoc.mpazneb.viewmodel.UsuariosViewModel

@Composable
fun UsuariosScreen(
    onVolver: () -> Unit,
    vm: UsuariosViewModel = viewModel(factory = UsuariosViewModel.Factory)
) {
    val estado by vm.estado.collectAsStateWithLifecycle()

    LaunchedEffect(estado.sinPermiso) {
        if (estado.sinPermiso) onVolver()
    }

    if (estado.usuarioSeleccionado != null) {
        AlertDialog(
            onDismissRequest = vm::cancelarRestablecimiento,
            title = { Text("Restablecer contraseña") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Usuario: ${estado.usuarioSeleccionado?.alias}")

                    OutlinedTextField(
                        value = estado.claveTemporal,
                        onValueChange = vm::cambiarClaveTemporal,
                        label = { Text("Contraseña temporal") },
                        visualTransformation = PasswordVisualTransformation(),
                        isError = estado.errorClave != null,
                        supportingText = {
                            Text(
                                estado.errorClave
                                    ?: "Mínimo 6 caracteres, letras y números"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (estado.mensajeEsError && estado.mensaje != null) {
                        Text(
                            estado.mensaje.orEmpty(),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = vm::restablecerClave,
                    enabled = !estado.guardando &&
                            estado.claveTemporal.isNotBlank() &&
                            estado.errorClave == null
                ) {
                    Text(if (estado.guardando) "Guardando..." else "Restablecer")
                }
            },
            dismissButton = {
                TextButton(onClick = vm::cancelarRestablecimiento) {
                    Text("Cancelar")
                }
            }
        )
    }

    MarcoAdulto(
        titulo = "Administración de usuarios",
        onVolver = onVolver
    ) { padding ->

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                "Cuentas registradas",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(Modifier.height(12.dp))

            if (estado.cargando) {
                CircularProgressIndicator()
            } else if (estado.usuarios.isEmpty()) {
                Text("No hay usuarios registrados.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(estado.usuarios, key = { it.id }) { usuario ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(
                                Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    usuario.alias,
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Text("Perfil: ${usuario.rol.etiqueta}")
                                Text(
                                    if (usuario.activo) "Cuenta activa"
                                    else "Cuenta desactivada"
                                )

                                TextButton(
                                    onClick = {
                                        vm.seleccionarUsuario(usuario)
                                    }
                                ) {
                                    Text("Restablecer contraseña")
                                }
                            }
                        }
                    }
                }
            }

            if (estado.mensaje != null) {
                Spacer(Modifier.height(12.dp))
                Text(
                    estado.mensaje.orEmpty(),
                    color = if (estado.mensajeEsError)
                        MaterialTheme.colorScheme.error
                    else
                        MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}