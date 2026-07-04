package com.example.pc2calderon24100471

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.launch


val monedas = listOf("USD", "EUR", "PEN", "GBP", "JPY")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversionScreen(onLogout: () -> Unit) {
    var monto by remember { mutableStateOf("") }
    var monedaOrigen by remember { mutableStateOf("USD") }
    var monedaDestino by remember { mutableStateOf("EUR") }
    var resultadoTexto by remember { mutableStateOf<String?>(null) }
    var expandedOrigen by remember { mutableStateOf(false) }
    var expandedDestino by remember { mutableStateOf(false) }
    var guardando by remember { mutableStateOf(false) }

    // Estado de las tasas traídas de la API
    var tasas by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var cargandoTasas by remember { mutableStateOf(true) }
    var errorTasas by remember { mutableStateOf<String?>(null) }

    val db = FirebaseFirestore.getInstance()
    val auth = FirebaseAuth.getInstance()
    val scope = rememberCoroutineScope()

    fun cargarTasas() {
        cargandoTasas = true
        errorTasas = null
        scope.launch {
            try {
                tasas = RatesApi.obtenerTasas("USD")
            } catch (e: Exception) {
                errorTasas = "No se pudo cargar tasas: ${e.localizedMessage}"
            } finally {
                cargandoTasas = false
            }
        }
    }

    LaunchedEffect(Unit) {
        cargarTasas()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Conversor de Divisas", style = MaterialTheme.typography.headlineSmall)
            TextButton(onClick = {
                onLogout()
            }) {
                Text("Cerrar sesión")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // estado de las tasas
        Row(verticalAlignment = Alignment.CenterVertically) {
            when {
                cargandoTasas -> {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Actualizando tasas...", style = MaterialTheme.typography.bodySmall)
                }
                errorTasas != null -> {
                    Text(errorTasas!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { cargarTasas() }) { Text("Reintentar") }
                }
                else -> {
                    Text("Tasas actualizadas ✓", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = { cargarTasas() }) { Text("Actualizar") }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedTextField(
            value = monto,
            onValueChange = { monto = it },
            label = { Text("Monto") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("De")
        ExposedDropdownMenuBox(
            expanded = expandedOrigen,
            onExpandedChange = { expandedOrigen = it }
        ) {
            OutlinedTextField(
                value = monedaOrigen,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedOrigen,
                onDismissRequest = { expandedOrigen = false }
            ) {
                monedas.forEach { moneda ->
                    DropdownMenuItem(
                        text = { Text(moneda) },
                        onClick = {
                            monedaOrigen = moneda
                            expandedOrigen = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Botón Swap ⇄
        IconButton(onClick = {
            val temp = monedaOrigen
            monedaOrigen = monedaDestino
            monedaDestino = temp
        }) {
            Text("⇄", style = MaterialTheme.typography.titleLarge)
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text("A")
        ExposedDropdownMenuBox(
            expanded = expandedDestino,
            onExpandedChange = { expandedDestino = it }
        ) {
            OutlinedTextField(
                value = monedaDestino,
                onValueChange = {},
                readOnly = true,
                modifier = Modifier.fillMaxWidth().menuAnchor()
            )
            ExposedDropdownMenu(
                expanded = expandedDestino,
                onDismissRequest = { expandedDestino = false }
            ) {
                monedas.forEach { moneda ->
                    DropdownMenuItem(
                        text = { Text(moneda) },
                        onClick = {
                            monedaDestino = moneda
                            expandedDestino = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = {
                val montoDouble = monto.toDoubleOrNull()
                if (montoDouble == null) {
                    resultadoTexto = "Ingresa un monto válido"
                    return@Button
                }
                if (tasas.isEmpty()) {
                    resultadoTexto = "Espera a que carguen las tasas"
                    return@Button
                }

                // tasas están en base USD: 1 USD = tasas[X] unidades de X
                val tasaOrigen = tasas[monedaOrigen] ?: 1.0
                val tasaDestino = tasas[monedaDestino] ?: 1.0
                val montoEnUsd = montoDouble / tasaOrigen
                val resultado = montoEnUsd * tasaDestino

                resultadoTexto = "%.2f %s equivalen a %.2f %s".format(
                    montoDouble, monedaOrigen, resultado, monedaDestino
                )

                val uid = auth.currentUser?.uid ?: return@Button
                guardando = true
                val conversion = hashMapOf(
                    "uid" to uid,
                    "fechaHora" to FieldValue.serverTimestamp(),
                    "monto" to montoDouble,
                    "monedaOrigen" to monedaOrigen,
                    "monedaDestino" to monedaDestino,
                    "resultado" to resultado
                )
                db.collection("conversions")
                    .add(conversion)
                    .addOnCompleteListener { guardando = false }
            },
            enabled = !cargandoTasas,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (guardando) "Guardando..." else "Convertir")
        }

        Spacer(modifier = Modifier.height(16.dp))

        resultadoTexto?.let {
            Text(it, style = MaterialTheme.typography.bodyLarge)
        }
    }
}