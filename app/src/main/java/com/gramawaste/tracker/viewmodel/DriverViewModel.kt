package com.gramawaste.tracker.viewmodel

import android.annotation.SuppressLint
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.gramawaste.tracker.service.DriverLocationForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

data class DriverUiState(
    val tracking: Boolean = false,
    val lat: Double? = null,
    val lng: Double? = null,
    val error: String? = null,
)

class DriverViewModel : ViewModel() {

    private val _state = MutableStateFlow(DriverUiState())
    val state: StateFlow<DriverUiState> = _state.asStateFlow()

    @SuppressLint("MissingPermission")
    fun refreshLocation(context: Context) {

        viewModelScope.launch {

            runCatching {

                val fused =
                    LocationServices
                        .getFusedLocationProviderClient(context)

                val token =
                    CancellationTokenSource()

                fused.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    token.token
                ).await()

            }.onSuccess { loc ->

                if (loc != null) {

                    _state.update {
                        it.copy(
                            lat = loc.latitude,
                            lng = loc.longitude
                        )
                    }
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(error = e.message)
                }
            }
        }
    }

    fun setTracking(
        context: Context,
        active: Boolean
    ) {

        if (active) {

            runCatching {
                DriverLocationForegroundService.start(context)
            }.onFailure { e ->
                _state.update {
                    it.copy(
                        tracking = false,
                        error = e.message
                    )
                }
                return
            }

            _state.update {
                it.copy(tracking = true, error = null)
            }

        } else {

            runCatching {
                DriverLocationForegroundService.stop(context)
            }.onFailure { e ->
                _state.update {
                    it.copy(error = e.message)
                }
            }

            _state.update {
                it.copy(tracking = false)
            }
        }

        refreshLocation(context)
    }
}
