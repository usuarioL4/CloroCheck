package com.clorocheck.app.ui.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.clorocheck.app.ui.screens.*
import com.clorocheck.app.ui.viewmodel.AuthViewModel
import com.clorocheck.app.ui.viewmodel.MedicionViewModel
import com.clorocheck.app.util.NotificacionesAlerta

private val RUTAS_AUTH = setOf("login", "crear_cuenta", "recuperar")
private const val DURACION = 300

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppNavigation(viewModel: MedicionViewModel, authViewModel: AuthViewModel, borradorViewModel: com.clorocheck.app.ui.viewmodel.BorradorViewModel, climaViewModel: com.clorocheck.app.ui.viewmodel.ClimaViewModel) {

    val navController = rememberNavController()
    val context = LocalContext.current

    val mediciones by viewModel.mediciones.collectAsStateWithLifecycle()
    val alertas by viewModel.alertasAbiertas.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val cargando by viewModel.cargando.collectAsStateWithLifecycle()
    val registro by viewModel.registro.collectAsStateWithLifecycle()
    val erroresAccion by viewModel.erroresAccion.collectAsStateWithLifecycle()

    val clima by climaViewModel.estado.collectAsStateWithLifecycle()
    val sesion by authViewModel.sesion.collectAsStateWithLifecycle()
    val rol = sesion?.rol
    val puedeEscribir = rol?.puedeEscribir == true
    val formLogin by authViewModel.login.collectAsStateWithLifecycle()
    val formCuenta by authViewModel.cuenta.collectAsStateWithLifecycle()
    val inicial = remember { if (authViewModel.sesion.value != null) "inicio" else "login" }

    val entrada by navController.currentBackStackEntryAsState()
    val rutaActual = entrada?.destination?.route

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    // Notificación local cuando el servidor crea una alerta tras registrar una medición.
    LaunchedEffect(Unit) {
        NotificacionesAlerta.crearCanal(context)
        viewModel.nuevasAlertas.collect { NotificacionesAlerta.mostrar(context, it) }
    }

    // Sesión iniciada → cargar datos y salir de login. Sesión cerrada o vencida → volver a login.
    LaunchedEffect(sesion?.id) {
        borradorViewModel.abrir(sesion?.id)
        viewModel.limpiar()
        val ruta = navController.currentDestination?.route
        if (sesion != null) {
            viewModel.cargarDatos()
            climaViewModel.cargar()
            if (ruta in RUTAS_AUTH) {
                navController.navigate("inicio") { popUpTo(0) { inclusive = true } }
            }
        } else {
            viewModel.limpiar()
            if (ruta != null && ruta !in RUTAS_AUTH) {
                navController.navigate("login") { popUpTo(0) { inclusive = true } }
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(snackbarHostState)
        },
        topBar = {
            if (rutaActual != null && rutaActual !in RUTAS_AUTH) {
                TopAppBar(
                    title = {
                        Text("Medición de cloro")
                    },
                    navigationIcon = {
                        if (rutaActual == "alertas") {
                            IconButton(
                                onClick = {
                                    navController.popBackStack()
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ArrowBack,
                                    contentDescription = "Volver"
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { viewModel.cargarDatos() }) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "Actualizar datos"
                            )
                        }
                        BadgedBox(
                            badge = {
                                if (alertas.isNotEmpty()) {
                                    Badge(
                                        containerColor = Color.Red,
                                        contentColor = Color.White
                                    ) {
                                        Text(alertas.size.toString())
                                    }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = {
                                    if (rutaActual != "alertas") {
                                        navController.navigate("alertas") {
                                            launchSingleTop = true
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Ver alertas"
                                )
                            }
                        }
                        IconButton(onClick = { authViewModel.cerrarSesion() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                contentDescription = "Cerrar sesión"
                            )
                        }
                    }
                )
            }
        }
    ) { padding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            NavHost(
                navController = navController,
                startDestination = inicial,
                modifier = Modifier.fillMaxSize(),
                // Animaciones básicas al cambiar de pantalla: desliza + desvanece.
                enterTransition = { slideInHorizontally(tween(DURACION)) { it / 4 } + fadeIn(tween(DURACION)) },
                exitTransition = { slideOutHorizontally(tween(DURACION)) { -it / 4 } + fadeOut(tween(DURACION)) },
                popEnterTransition = { slideInHorizontally(tween(DURACION)) { -it / 4 } + fadeIn(tween(DURACION)) },
                popExitTransition = { slideOutHorizontally(tween(DURACION)) { it / 4 } + fadeOut(tween(DURACION)) }
            ) {

                composable("login") {
                    LoginScreen(
                        form = formLogin,
                        onEmail = authViewModel::onLoginEmail,
                        onPassword = authViewModel::onLoginPassword,
                        onIngresar = authViewModel::iniciarSesion,
                        onCrearCuenta = { navController.navigate("crear_cuenta") },
                        onRecuperar = { navController.navigate("recuperar") }
                    )
                }

                composable("crear_cuenta") {
                    CrearCuentaScreen(
                        form = formCuenta,
                        onNombre = authViewModel::onCuentaNombre,
                        onEmail = authViewModel::onCuentaEmail,
                        onPassword = authViewModel::onCuentaPassword,
                        onConfirmar = authViewModel::onCuentaConfirmar,
                        onCrear = authViewModel::crearCuenta,
                        onVolverALogin = { navController.popBackStack() }
                    )
                }

                composable("recuperar") { GestionCuentaScreen(authViewModel, false, { navController.popBackStack() }) }
                composable("perfil") {
                    if (sesion != null) GestionCuentaScreen(authViewModel, true, { navController.popBackStack() }, { navController.navigate("usuarios") })
                }
                composable("usuarios") {
                    if (rol?.administraUsuarios == true) UsuariosScreen(authViewModel) { navController.popBackStack() }
                }
                composable("borradores") {
                    if (puedeEscribir) BorradoresScreen(borradorViewModel, { navController.popBackStack() }, { viewModel.refrescarTrasBorrador() })
                }
                composable("inicio") {
                    InicioScreen(
                        mediciones = mediciones,
                        onVerMediciones = {
                            navController.navigate("mediciones")
                        },
                        onRegistrar = {
                            viewModel.limpiarFormularioRegistro()
                            navController.navigate("registro")
                        },
                        totalAlertasAbiertas = alertas.size,
                        puedeRegistrar = puedeEscribir, rol = rol?.name.orEmpty(),
                        onPerfil = { navController.navigate("perfil") },
                        onBorradores = { navController.navigate("borradores") },
                        clima = clima,
                        onActualizarClima = { climaViewModel.cargar() }
                    )
                }

                composable("alertas") {
                    AlertasScreen(viewModel = viewModel, puedeEscribir = puedeEscribir, puedeCerrar = rol?.puedeCerrar == true)
                }

                composable("mediciones") {
                    MedicionesScreen(
                        mediciones = mediciones,
                        onRegistrar = {
                            viewModel.limpiarFormularioRegistro()
                            navController.navigate("registro")
                        },
                        puedeRegistrar = puedeEscribir,
                        onVerDetalle = { id ->
                            navController.navigate("detalle/$id")
                        },
                        onVolver = {
                            navController.popBackStack()
                        }
                    )
                }

                composable("registro") {
                    if (puedeEscribir) RegistroScreen(
                        cargando = cargando,
                        form = registro,
                        onGranja = viewModel::onGranja,
                        onPunto = viewModel::onPunto,
                        onNivel = viewModel::onNivel,
                        onGuardar = {
                            viewModel.guardarRegistro(
                                onSuccess = {
                                    navController.popBackStack()
                                }
                            )
                        },
                        onVolver = {
                            viewModel.limpiarFormularioRegistro()
                            navController.popBackStack()
                        }
                    )
                }

                composable("editar/{medicionId}", arguments = listOf(navArgument("medicionId") { type = NavType.LongType })) { entrada ->
                    val id = entrada.arguments?.getLong("medicionId")
                    if (puedeEscribir && id != null) RegistroScreen(
                        form = registro, onGranja = viewModel::onGranja, onPunto = viewModel::onPunto, onNivel = viewModel::onNivel,
                        onGuardar = { viewModel.guardarEdicion(id) { navController.popBackStack() } },
                        onVolver = { viewModel.limpiarFormularioRegistro(); navController.popBackStack() }, titulo = "Editar medición", cargando = cargando)
                }
                composable(
                    route = "detalle/{medicionId}",
                    arguments = listOf(
                        navArgument("medicionId") {
                            type = NavType.LongType
                        }
                    )
                ) { entradaDetalle ->

                    val id = entradaDetalle.arguments
                        ?.getLong("medicionId")

                    val medicion = mediciones.find {
                        it.id == id
                    }

                    if (medicion != null) {
                        val clave = "medicion-${medicion.id}"
                        DetalleScreen(
                            medicion = medicion,
                            puedeEscribir = puedeEscribir, puedeEliminar = rol?.puedeEliminar == true,
                            onEditar = { viewModel.prepararEdicion(medicion); navController.navigate("editar/${medicion.id}") },
                            errorAccion = erroresAccion[clave],
                            onAccionChange = { viewModel.limpiarErrorAccion(clave) },
                            onGuardarAccion = { accion ->
                                viewModel.guardarAccionMedicion(medicion.id, accion)
                            },
                            onAdjuntarFoto = { uri ->
                                viewModel.adjuntarFoto(medicion.id, uri, context.contentResolver)
                            },
                            onVolver = {
                                navController.popBackStack()
                            },
                            onEliminar = {
                                viewModel.eliminarMedicion(medicion.id) {
                                    navController.popBackStack()
                                }
                            }
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (cargando) "Cargando medición..." else "No se encontró la medición. Actualiza los datos e inténtalo de nuevo.")
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = cargando,
                modifier = Modifier.align(Alignment.Center),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                CircularProgressIndicator()
            }
        }
    }
}
