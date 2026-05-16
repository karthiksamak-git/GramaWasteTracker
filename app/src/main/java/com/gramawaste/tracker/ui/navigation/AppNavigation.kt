package com.gramawaste.tracker.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.gramawaste.tracker.data.model.UserRole
import com.gramawaste.tracker.ui.screens.LoginScreen
import com.gramawaste.tracker.ui.screens.SplashScreen
import com.gramawaste.tracker.ui.screens.admin.AdminDashboardScreen
import com.gramawaste.tracker.ui.screens.driver.DriverScreen
import com.gramawaste.tracker.ui.screens.resident.ResidentHomeScreen
import com.gramawaste.tracker.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

object AppDestinations {
    const val SPLASH = "splash"
    const val LOGIN = "login"
    const val RESIDENT = "resident"
    const val DRIVER = "driver"
    const val ADMIN = "admin"
}

@Composable
fun AppNavigation(
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel = viewModel(),
    navController: NavHostController = rememberNavController(),
) {
    NavHost(
        navController = navController,
        startDestination = AppDestinations.SPLASH,
        modifier = modifier,
    ) {
        composable(AppDestinations.SPLASH) {
            SplashScreen(
                authViewModel = authViewModel,
                onNavigateLogin = {
                    navController.navigate(AppDestinations.LOGIN) {
                        popUpTo(AppDestinations.SPLASH) { inclusive = true }
                    }
                },
                onNavigateResident = {
                    navController.navigate(AppDestinations.RESIDENT) {
                        popUpTo(AppDestinations.SPLASH) { inclusive = true }
                    }
                },
                onNavigateDriver = {
                    navController.navigate(AppDestinations.DRIVER) {
                        popUpTo(AppDestinations.SPLASH) { inclusive = true }
                    }
                },
                onNavigateAdmin = {
                    navController.navigate(AppDestinations.ADMIN) {
                        popUpTo(AppDestinations.SPLASH) { inclusive = true }
                    }
                },
            )
        }
        composable(AppDestinations.LOGIN) {
            LoginScreen(
                authViewModel = authViewModel,
                onLoggedIn = { role ->
                    val dest = when (role) {
                        UserRole.RESIDENT -> AppDestinations.RESIDENT
                        UserRole.DRIVER -> AppDestinations.DRIVER
                        UserRole.ADMIN -> AppDestinations.ADMIN
                    }
                    navController.navigate(dest) {
                        popUpTo(AppDestinations.LOGIN) { inclusive = true }
                    }
                },
            )
        }
        composable(AppDestinations.RESIDENT) {
            ResidentHomeScreen(
                authViewModel = authViewModel,
                onLogout = {
                    navController.navigate(AppDestinations.LOGIN) {
                        popUpTo(AppDestinations.RESIDENT) { inclusive = true }
                    }
                },
            )
        }
        composable(AppDestinations.DRIVER) {
            DriverScreen(
                authViewModel = authViewModel,
                onLogout = {
                    navController.navigate(AppDestinations.LOGIN) {
                        popUpTo(AppDestinations.DRIVER) { inclusive = true }
                    }
                },
            )
        }
        composable(AppDestinations.ADMIN) {
            AdminDashboardScreen(
                authViewModel = authViewModel,
                onLogout = {
                    navController.navigate(AppDestinations.LOGIN) {
                        popUpTo(AppDestinations.ADMIN) { inclusive = true }
                    }
                },
            )
        }
    }
}
