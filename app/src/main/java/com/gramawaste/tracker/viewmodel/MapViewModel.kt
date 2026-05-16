package com.gramawaste.tracker.viewmodel

import android.annotation.SuppressLint
import android.location.Location
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.gramawaste.tracker.data.model.TractorLocation
import com.gramawaste.tracker.data.repository.TractorRepository
import com.gramawaste.tracker.utils.LocationUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlin.math.max

data class MapUiState(
    val tractor: TractorLocation? = null,
    val myLocation: Pair<Double, Double>? = null,
    val distanceMeters: Int? = null,
    val loading: Boolean = true,
    val error: String? = null,
)

class MapViewModel : ViewModel() {

    private val tractorRepository = TractorRepository()

    private val _state = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = _state.asStateFlow()

    private var lastTractorEmitMs: Long = 0L

    init {

        viewModelScope.launch {

            tractorRepository.observeTractorLocation().collect { loc ->

                val now =
                    android.os.SystemClock.elapsedRealtime()

                if (
                    loc != null &&
                    (
                            now - lastTractorEmitMs >= 5_000L ||
                                    lastTractorEmitMs == 0L
                            )
                ) {

                    lastTractorEmitMs = now

                    _state.update { s ->

                        val dist =
                            computeDistance(
                                s.myLocation,
                                loc
                            )

                        s.copy(
                            tractor = loc,
                            distanceMeters = dist,
                            loading = false
                        )
                    }

                } else if (loc == null) {

                    _state.update {
                        it.copy(
                            tractor = null,
                            loading = false
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshDeviceLocation(context: android.content.Context) {

        viewModelScope.launch {

            runCatching {

                val fused =
                    LocationServices
                        .getFusedLocationProviderClient(context)

                val token =
                    CancellationTokenSource()

                fused.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    token.token
                ).await()

            }.onSuccess { location: Location? ->

                if (location != null) {

                    val pair =
                        location.latitude to location.longitude

                    _state.update { s ->

                        val dist =
                            computeDistance(
                                pair,
                                s.tractor
                            )

                        s.copy(
                            myLocation = pair,
                            distanceMeters = dist
                        )
                    }
                }
            }
        }
    }

    private fun computeDistance(
        me: Pair<Double, Double>?,
        tractor: TractorLocation?,
    ): Int? {

        if (
            me == null ||
            tractor == null ||
            !tractor.isOnline
        ) {
            return null
        }

        return LocationUtils.distanceMeters(
            me.first,
            me.second,
            tractor.lat,
            tractor.lng,
        ).let {
            max(it, 0)
        }
    }
}