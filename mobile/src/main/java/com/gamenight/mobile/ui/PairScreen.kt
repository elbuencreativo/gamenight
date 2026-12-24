package com.gamenight.mobile.ui

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.gamenight.mobile.GameNightApp
import com.gamenight.mobile.link.FoundTv
import com.gamenight.mobile.link.LinkStatus
import com.gamenight.mobile.link.TvDiscovery
import com.gamenight.shared.protocol.DEFAULT_PORT
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import kotlinx.coroutines.launch

@Composable
fun PairScreen(app: GameNightApp, nav: Nav) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val discovery = remember { TvDiscovery(context) }
    DisposableEffect(Unit) { discovery.start(); onDispose { discovery.stop() } }
    val tvs by discovery.tvs.collectAsStateWithLifecycle()
    val status by app.tvLink.status.collectAsStateWithLifecycle()
    var codeFor by remember { mutableStateOf<FoundTv?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(status) { if (status == LinkStatus.CONNECTED) nav.back() }

    Page("Emparejar TV", nav, maxWidth = 560.dp) { pad ->
        PageColumn(pad) {
            Text(linkLabel(status), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Button(onClick = {
                // El escáner lo pone Google Play Services: si falta o falla en este dispositivo, se ofrece el código, sin cerrar la app.
                val failed = { e: Exception -> Log.w("GameNight", "No se leyó el QR", e); error = "No se leyó ningún código. Si el escáner no abre, usa \"Escribir IP y código de la TV\"." }
                try {
                    val options = GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build()
                    GmsBarcodeScanning.getClient(context, options).startScan()
                        .addOnSuccessListener { code -> if (!app.tvLink.pairWithUri(code.rawValue.orEmpty())) error = "Ese no es un código de GameNight." }
                        .addOnFailureListener { failed(it) }
                } catch (e: Exception) { failed(e) }
            }, Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(12.dp)) { Text("Escanear QR de la TV") }
            Text("TVs en tu red", style = MaterialTheme.typography.titleMedium)
            if (tvs.isEmpty()) Text("Buscando… abre GameNight en la TV.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            tvs.forEach { tv ->
                Column(Modifier.fillMaxWidth().clickable { codeFor = tv }.padding(vertical = 12.dp)) {
                    Text("${tv.name}", style = MaterialTheme.typography.titleMedium)
                    Text("Tocar para escribir el código", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            QuietButton(onClick = { codeFor = FoundTv("", "", DEFAULT_PORT) }, Modifier.fillMaxWidth()) { Text("Escribir IP y código de la TV") }
            QuietButton(onClick = { scope.launch { app.forgetTv() } }, Modifier.fillMaxWidth()) { Text("Olvidar la TV guardada") }
        }
    }

    codeFor?.let { tv ->
        val manual = tv.host.isEmpty()
        var code by remember { mutableStateOf("") }
        var host by remember { mutableStateOf(tv.host) }
        AlertDialog(
            onDismissRequest = { codeFor = null },
            title = { Text(if (manual) "Conectar con la TV" else "Código de ${tv.name}") },
            text = {
                Column {
                    if (manual) {
                        Text("La TV muestra su IP y el código en la pantalla de espera.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        OutlinedTextField(host, { host = it.filter { c -> c.isDigit() || c == '.' }.take(15) }, label = { Text("IP de la TV (ej. 192.168.1.20)") },
                            singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    }
                    OutlinedTextField(code, { code = it.filter(Char::isDigit).take(4) }, label = { Text("Código de 4 dígitos") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword))
                }
            },
            confirmButton = {
                TextButton(enabled = code.length == 4 && isIpv4(host), onClick = { codeFor = null; app.tvLink.pairWithCode(host, tv.port, code) }) { Text("Conectar") }
            },
            dismissButton = { TextButton(onClick = { codeFor = null }) { Text("Cancelar") } },
        )
    }
    error?.let { e ->
        AlertDialog(onDismissRequest = { error = null }, text = { Text(e) }, confirmButton = { TextButton(onClick = { error = null }) { Text("OK") } })
    }
}

/** "192.168.1.20" sí; "192.168.1" o "300.1.1.1" no. */
fun isIpv4(s: String): Boolean {
    val parts = s.split('.')
    return parts.size == 4 && parts.all { p -> p.isNotEmpty() && p.length <= 3 && (p.toIntOrNull() ?: 256) in 0..255 }
}
