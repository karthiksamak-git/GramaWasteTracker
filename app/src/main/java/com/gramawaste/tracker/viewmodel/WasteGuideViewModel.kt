package com.gramawaste.tracker.viewmodel

import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabel
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.gramawaste.tracker.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class WasteCategory {
    DRY,
    WET,
    HAZARDOUS,
    UNKNOWN,
}

data class WasteGuideUiState(
    val loading: Boolean = false,
    val category: WasteCategory? = null,
    val topLabels: List<String> = emptyList(),
    val instructions: String? = null,
    val error: String? = null,
)

class WasteGuideViewModel : ViewModel() {

    private val labeler = ImageLabeling.getClient(
        ImageLabelerOptions.Builder().setConfidenceThreshold(0.5f).build(),
    )

    private val _state = MutableStateFlow(WasteGuideUiState())
    val state: StateFlow<WasteGuideUiState> = _state.asStateFlow()

    fun analyze(
        bitmap: Bitmap,
        context: Context,
    ) {
        viewModelScope.launch {
            _state.update { WasteGuideUiState(loading = true) }
            runCatching {
                val image = InputImage.fromBitmap(bitmap, 0)
                processLabels(image)
            }.onSuccess { labels ->
                val category = classify(labels)
                val ctx = context.applicationContext
                val instructions = when (category) {
                    WasteCategory.DRY -> ctx.getString(R.string.waste_guide_instructions_dry)
                    WasteCategory.WET -> ctx.getString(R.string.waste_guide_instructions_wet)
                    WasteCategory.HAZARDOUS -> ctx.getString(R.string.waste_guide_instructions_hazardous)
                    WasteCategory.UNKNOWN -> ctx.getString(R.string.waste_guide_instructions_unknown)
                }
                _state.update {
                    it.copy(
                        loading = false,
                        category = category,
                        topLabels = labels.take(5).map { l -> l.text },
                        instructions = instructions,
                        error = null,
                    )
                }
            }.onFailure { e ->
                _state.update {
                    it.copy(loading = false, error = e.message)
                }
            }
        }
    }

    private fun classify(labels: List<ImageLabel>): WasteCategory {
        val text = labels.joinToString(" ") { it.text.lowercase() }
        val hazardousKeys = listOf(
            "battery", "chemical", "medicine", "pill", "syringe", "aerosol", "paint",
            "pesticide", "flammable", "hazard", "toxic",
        )
        val wetKeys = listOf(
            "food", "fruit", "vegetable", "meat", "drink", "liquid", "coffee", "banana",
            "kitchen", "organic",
        )
        val dryKeys = listOf(
            "paper", "cardboard", "plastic", "bottle", "metal", "can", "bag", "box",
            "newspaper", "container",
        )
        return when {
            hazardousKeys.any { text.contains(it) } -> WasteCategory.HAZARDOUS
            wetKeys.any { text.contains(it) } -> WasteCategory.WET
            dryKeys.any { text.contains(it) } -> WasteCategory.DRY
            else -> WasteCategory.UNKNOWN
        }
    }

    private suspend fun processLabels(image: InputImage): List<ImageLabel> =
        suspendCancellableCoroutine { cont ->
            labeler.process(image)
                .addOnSuccessListener { labels -> cont.resume(labels) }
                .addOnFailureListener { e -> cont.resumeWithException(e) }
        }

    override fun onCleared() {
        labeler.close()
        super.onCleared()
    }
}
