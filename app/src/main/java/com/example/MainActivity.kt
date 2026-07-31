package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.fragment.app.FragmentActivity
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.local.EncryptedStorage
import com.example.data.remote.PontoApiService
import com.example.data.repository.PontoRepository
import com.example.ui.screens.CadastrarObraScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.MainScreen
import com.example.ui.screens.PermissionGate
import com.example.ui.theme.PontoDeObraTheme

class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val encryptedStorage = EncryptedStorage(applicationContext)
        val apiService = PontoApiService.create()
        val repository = PontoRepository(apiService, encryptedStorage)

        setContent {
            PontoDeObraTheme {
                PermissionGate {
                    val navController = rememberNavController()
                    val savedUsuario = encryptedStorage.getUsuario()
                    val startDestination = if (savedUsuario != null && savedUsuario.cpf.isNotEmpty()) "main" else "login"

                    NavHost(
                        navController = navController,
                        startDestination = startDestination
                    ) {
                        composable("login") {
                            LoginScreen(
                                encryptedStorage = encryptedStorage,
                                onLoginSuccess = {
                                    navController.navigate("main") {
                                        popUpTo("login") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("main") {
                            MainScreen(
                                encryptedStorage = encryptedStorage,
                                repository = repository,
                                onNavigateToCadastrarObra = {
                                    navController.navigate("cadastrar_obra")
                                }
                            )
                        }

                        composable("cadastrar_obra") {
                            CadastrarObraScreen(
                                repository = repository,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
