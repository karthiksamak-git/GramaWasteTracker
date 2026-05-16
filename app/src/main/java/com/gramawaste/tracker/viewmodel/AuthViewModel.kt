package com.gramawaste.tracker.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramawaste.tracker.data.model.User
import com.gramawaste.tracker.data.model.UserRole
import com.gramawaste.tracker.data.repository.AuthRepository
import com.gramawaste.tracker.utils.ProximityScheduler
import com.gramawaste.tracker.utils.UserPreferencesStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val user: User? = null,
    val isAuthenticated: Boolean = false,
)

class AuthViewModel : ViewModel() {

    private val authRepository = AuthRepository()

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            authRepository.authStateFlow().collect { fbUser ->

                if (fbUser == null) {

                    _state.update {
                        it.copy(
                            user = null,
                            isAuthenticated = false,
                            loading = false
                        )
                    }

                } else {

                    loadProfile(fbUser.uid)
                }
            }
        }
    }

    private fun loadProfile(uid: String) {

        viewModelScope.launch {

            _state.update {
                it.copy(
                    loading = true,
                    errorMessage = null
                )
            }

            authRepository.loadUser(uid).fold(

                onSuccess = { user ->

                    _state.update {
                        it.copy(
                            user = user,
                            isAuthenticated = true,
                            loading = false
                        )
                    }
                },

                onFailure = { e ->

                    _state.update {

                        it.copy(
                            loading = false,
                            errorMessage = e.message,
                            isAuthenticated =
                                authRepository.currentFirebaseUser != null,
                            user = null,
                        )
                    }
                },
            )
        }
    }

    fun login(
        email: String,
        password: String
    ) {

        viewModelScope.launch {

            _state.update {
                it.copy(
                    loading = true,
                    errorMessage = null
                )
            }

            authRepository.signIn(email, password).fold(

                onSuccess = {
                    // auth listener handles state
                },

                onFailure = { e ->

                    _state.update {
                        it.copy(
                            loading = false,
                            errorMessage = e.message
                        )
                    }
                },
            )
        }
    }

    fun register(
        email: String,
        password: String,
        name: String,
        role: UserRole
    ) {

        viewModelScope.launch {

            _state.update {
                it.copy(
                    loading = true,
                    errorMessage = null
                )
            }

            authRepository.register(
                email,
                password,
                name,
                role
            ).fold(

                onSuccess = {

                    authRepository.signIn(
                        email,
                        password
                    )
                },

                onFailure = { e ->

                    _state.update {
                        it.copy(
                            loading = false,
                            errorMessage = e.message
                        )
                    }
                },
            )
        }
    }

    fun logout() {

        authRepository.signOut()

        _state.value = AuthUiState()
    }

    fun saveHomeLocation(
        lat: Double,
        lng: Double
    ) {

        val uid =
            authRepository.currentFirebaseUser?.uid ?: return

        viewModelScope.launch {

            authRepository.updateHomeLocation(
                uid,
                lat,
                lng
            ).onSuccess {

                loadProfile(uid)
            }
        }
    }

    fun clearError() {

        _state.update {
            it.copy(errorMessage = null)
        }
    }
}