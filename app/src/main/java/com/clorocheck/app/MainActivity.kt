package com.clorocheck.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider
import com.clorocheck.app.data.local.SesionStore
import com.clorocheck.app.data.remote.RetroFitInstance
import com.clorocheck.app.data.repository.AlertaRepository
import com.clorocheck.app.data.repository.AuthRepository
import com.clorocheck.app.data.repository.MedicionRepository
import com.clorocheck.app.ui.navigation.AppNavigation
import com.clorocheck.app.ui.viewmodel.AuthViewModel
import com.clorocheck.app.ui.viewmodel.AuthViewModelFactory
import com.clorocheck.app.ui.viewmodel.MedicionViewModel
import com.clorocheck.app.ui.viewmodel.MedicionViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        pedirPermisos()

        // --- Autenticación: sesión guardada + JWT en cada petición ---
        val authRepository = AuthRepository(RetroFitInstance.authApi, SesionStore(this))
        val authViewModel = ViewModelProvider(
            this,
            AuthViewModelFactory(authRepository)
        )[AuthViewModel::class.java]

        RetroFitInstance.tokenProvider = { authViewModel.sesion.value?.token }
        RetroFitInstance.onSesionExpirada = {
            val tokenVencido = authViewModel.sesion.value?.token
            runOnUiThread { if (authViewModel.sesion.value?.token == tokenVencido) authViewModel.cerrarSesion() }
        }

        // --- Mediciones y alertas ---
        val medicionRepository = MedicionRepository(RetroFitInstance.medicionApi)
        val alertaRepository = AlertaRepository(RetroFitInstance.alertaApi)

        val viewModel = ViewModelProvider(
            this,
            MedicionViewModelFactory(medicionRepository, alertaRepository)
        )[MedicionViewModel::class.java]

        val borradorViewModel = ViewModelProvider(this, object : ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return com.clorocheck.app.ui.viewmodel.BorradorViewModel(
                    com.clorocheck.app.data.repository.BorradorRepository(com.clorocheck.app.data.local.BorradorDb(applicationContext)),
                    medicionRepository) as T
            }
        })[com.clorocheck.app.ui.viewmodel.BorradorViewModel::class.java]
        val climaViewModel = ViewModelProvider(
            this,
            com.clorocheck.app.ui.viewmodel.ClimaViewModelFactory(
                com.clorocheck.app.data.repository.ClimaRepository(RetroFitInstance.climaApi))
        )[com.clorocheck.app.ui.viewmodel.ClimaViewModel::class.java]
        setContent {
            CloroCheckApp(viewModel, authViewModel, borradorViewModel, climaViewModel)
        }
    }

    private fun pedirPermisos() {
        val pendientes = mutableListOf<String>()
        // Android 17+ restringe el acceso a servidores en la red local.
        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED
        ) {
            pendientes += "android.permission.ACCESS_LOCAL_NETWORK"
        }
        // Android 13+ pide permiso para mostrar notificaciones de alerta.
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            pendientes += Manifest.permission.POST_NOTIFICATIONS
        }
        if (pendientes.isNotEmpty()) {
            requestPermissions(pendientes.toTypedArray(), 1001)
        }
    }
}

@Composable
fun CloroCheckApp(viewModel: MedicionViewModel, authViewModel: AuthViewModel, borradorViewModel: com.clorocheck.app.ui.viewmodel.BorradorViewModel, climaViewModel: com.clorocheck.app.ui.viewmodel.ClimaViewModel) {
    MaterialTheme {
        AppNavigation(viewModel = viewModel, authViewModel = authViewModel, borradorViewModel = borradorViewModel, climaViewModel = climaViewModel)
    }
}
