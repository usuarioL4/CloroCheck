package com.example.myapplication

import android.os.Bundle
import android.os.Build
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.data.remote.RetroFitInstance
import com.example.myapplication.data.repository.AlertaRepository
import com.example.myapplication.data.repository.MedicionRepository
import com.example.myapplication.ui.navigation.AppNavigation
import com.example.myapplication.ui.viewmodel.MedicionViewModel
import com.example.myapplication.ui.viewmodel.MedicionViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Android 17+ restringe el acceso a servidores en la red local.
        if (Build.VERSION.SDK_INT >= 37 &&
            checkSelfPermission("android.permission.ACCESS_LOCAL_NETWORK") != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf("android.permission.ACCESS_LOCAL_NETWORK"), 1001)
        }

        val medicionApi = RetroFitInstance.medicionApi
        val alertaApi = RetroFitInstance.alertaApi

        val medicionRepository = MedicionRepository(medicionApi)
        val alertaRepository = AlertaRepository(alertaApi)

        val factory = MedicionViewModelFactory(
            medicionRepository,alertaRepository
        )
        val viewModel = ViewModelProvider(
            this,
            factory
        )[MedicionViewModel::class.java]

        setContent {
            showw(viewModel)
        }
    }
}
@Composable
fun showw(viewModel: MedicionViewModel) {
    MaterialTheme {
        AppNavigation(viewModel = viewModel)
    }
}
