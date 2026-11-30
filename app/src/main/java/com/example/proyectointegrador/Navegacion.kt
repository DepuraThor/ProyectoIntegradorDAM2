package com.example.proyectointegrador

import androidx.navigation.NavController
import kotlinx.serialization.Serializable

// Definimos cada pantalla de la app como una ruta Type-Safe
@Serializable
object RutaLogin

@Serializable
object RutaConsultaLlaves

@Serializable
object RutaNfc

@Serializable
object RutaPrestamos

@Serializable
object RutaIncidencias

@Serializable
object RutaCamara

// Navegamos a una pestaña de la barra inferior, dejando Consulta de llaves como base
// para que al darle atrás se vuelva ahí y, desde ahí, se salga de la app
fun navegarPestana(navController: NavController, ruta: Any) {
    navController.navigate(ruta) {
        popUpTo(RutaConsultaLlaves)
        launchSingleTop = true
    }
}
