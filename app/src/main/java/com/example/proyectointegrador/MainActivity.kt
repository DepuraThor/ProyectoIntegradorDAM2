package com.example.proyectointegrador

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.proyectointegrador.ui.theme.ProyectoIntegradorTheme
import com.example.proyectointegrador.ui.viewmodels.PrestamoView

class MainActivity : ComponentActivity() {

    private var nfcAdapter: NfcAdapter? = null
    private var prestamoViewModelRef: PrestamoView? = null
    private var nfcCallback: ((String) -> Unit)? = null

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }

        setContent {
            val prestamoViewModel: PrestamoView = viewModel()
            prestamoViewModelRef = prestamoViewModel

            ProyectoIntegradorTheme {
                MainAppHost(
                    prestamoViewModel = prestamoViewModel,
                    onRegisterNfcCallback = { callback ->
                        nfcCallback = callback
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        nfcAdapter?.let { adapter ->
            val intent = Intent(this, javaClass).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            val pendingIntent = PendingIntent.getActivity(
                this, 0, intent, PendingIntent.FLAG_MUTABLE
            )
            adapter.enableForegroundDispatch(this, pendingIntent, null, null)
        }
    }

    override fun onPause() {
        super.onPause()
        nfcAdapter?.disableForegroundDispatch(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (NfcAdapter.ACTION_TAG_DISCOVERED == intent.action ||
            NfcAdapter.ACTION_TECH_DISCOVERED == intent.action) {
            val tagId = intent.getByteArrayExtra(NfcAdapter.EXTRA_ID)
            val hexId = tagId?.joinToString(":") { "%02X".format(it) } ?: "TAG-NFC-BE205"
            prestamoViewModelRef?.onNfcTagDetected(hexId)
            nfcCallback?.invoke(hexId)
        }
    }
}

@Composable
fun MainAppHost(
    prestamoViewModel: PrestamoView = viewModel(),
    onRegisterNfcCallback: (((String) -> Unit) -> Unit)? = null
) {
    // Creamos el NavController, que es el que lleva la cuenta de por qué pantalla vamos
    val navController = rememberNavController()

    // Guardamos el NFC leído y pasamos a la cámara para leer el carnet
    fun handleNfcDetected(nfcId: String) {
        prestamoViewModel.onNfcTagDetected(nfcId)
        navController.navigate(RutaCamara)
    }

    LaunchedEffect(Unit) {
        onRegisterNfcCallback?.invoke { nfcId ->
            handleNfcDetected(nfcId)
        }
    }

    // Definimos todas las pantallas de la app, empezando por el Login
    NavHost(navController = navController, startDestination = RutaLogin) {

        composable<RutaLogin> {
            Scaffold(containerColor = FondoPantalla) { innerPadding ->
                LoginHeaderScreen(
                    modifier = Modifier.padding(innerPadding),
                    onAcceder = {
                        // Quitamos el Login de la pila para que al darle atrás se salga de la app
                        navController.navigate(RutaConsultaLlaves) {
                            popUpTo(RutaLogin) { inclusive = true }
                        }
                    }
                )
            }
        }

        composable<RutaConsultaLlaves> {
            ConsultaLlavesScreen(
                onNavegar = { ruta -> navegarPestana(navController, ruta) }
            )
        }

        composable<RutaNfc> {
            NfcScreen(
                onNfcDetected = { nfcId -> handleNfcDetected(nfcId) },
                onNavegar = { ruta -> navegarPestana(navController, ruta) }
            )
        }

        composable<RutaPrestamos> {
            PrestamosActivosScreen(
                viewModel = prestamoViewModel,
                onNavegar = { ruta -> navegarPestana(navController, ruta) }
            )
        }

        composable<RutaIncidencias> {
            PantallaIncidenciasScreen(
                onNavegar = { ruta -> navegarPestana(navController, ruta) }
            )
        }

        composable<RutaCamara> {
            CamaraCarnet(
                onCodigoLeido = { codigo ->
                    prestamoViewModel.onBarcodeScanned(codigo)
                    navegarPestana(navController, RutaPrestamos)
                },
                onCancelar = {
                    navController.popBackStack()
                }
            )
        }
    }
}
