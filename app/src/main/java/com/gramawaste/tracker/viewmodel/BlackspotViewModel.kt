package com.gramawaste.tracker.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gramawaste.tracker.data.model.BlackspotReport
import com.gramawaste.tracker.data.repository.BlackspotRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BlackspotUiState(
    val submitting: Boolean = false,
    val message: String? = null,
    val isError: Boolean = false,
    val reports: List<BlackspotReport> = emptyList(),
    val reportsLoading: Boolean = false,
    val filter: String? = null,
)

class BlackspotViewModel : ViewModel() {

    private val repository = BlackspotRepository()

    private val _state =
        MutableStateFlow(BlackspotUiState())

    val state: StateFlow<BlackspotUiState> =
        _state.asStateFlow()

    private var reportsJob: Job? = null

    fun submitReport(
        uri: Uri,
        lat: Double,
        lng: Double,
        userId: String
    ) {

        viewModelScope.launch {

            _state.update {
                it.copy(
                    submitting = true,
                    message = null,
                    isError = false
                )
            }

            repository.submitReport(
                uri,
                lat,
                lng,
                userId
            ).fold(

                onSuccess = {

                    _state.update {
                        it.copy(
                            submitting = false,
                            message = "Report submitted successfully",
                            isError = false,
                        )
                    }
                },

                onFailure = { e ->

                    _state.update {
                        it.copy(
                            submitting = false,
                            message =
                                e.message ?: "Submission failed",
                            isError = true,
                        )
                    }
                },
            )
        }
    }

    fun observeAdminReports(filter: String?) {

        reportsJob?.cancel()

        reportsJob = viewModelScope.launch {

            _state.update {
                it.copy(
                    filter = filter,
                    reportsLoading = true
                )
            }

            repository.observeReports(filter)
                .collect { list ->

                    _state.update {
                        it.copy(
                            reports = list,
                            reportsLoading = false
                        )
                    }
                }
        }
    }

    fun markResolved(id: String) {

        viewModelScope.launch {

            repository.markResolved(id).fold(

                onSuccess = {},

                onFailure = { e ->

                    _state.update {
                        it.copy(
                            message = e.message,
                            isError = true
                        )
                    }
                },
            )
        }
    }

    fun consumeMessage() {

        _state.update {
            it.copy(
                message = null,
                isError = false
            )
        }
    }
}