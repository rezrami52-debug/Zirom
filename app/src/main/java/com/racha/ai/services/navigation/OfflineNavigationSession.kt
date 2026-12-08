package com.racha.ai.services.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** حالة ملاحة محلية مستقلة عن Google Maps وGoogle Earth. */
data class OfflineNavigationState(
    val active: Boolean = false,
    val destination: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val distanceMeters: Double? = null,
    val remainingSeconds: Long? = null,
    val instruction: String? = null,
    val routeReady: Boolean = false,
    val mapDataReady: Boolean = false,
    val muted: Boolean = false,
    val error: String? = null
)

object OfflineNavigationSession {
    private val _state = MutableStateFlow(OfflineNavigationState())
    val state: StateFlow<OfflineNavigationState> = _state.asStateFlow()

    fun start(destination: String) {
        _state.value = OfflineNavigationState(
            active = true,
            destination = destination.trim(),
            instruction = "جارٍ تجهيز المسار المحلي…"
        )
    }

    fun updateLocation(latitude: Double, longitude: Double) {
        _state.value = _state.value.copy(latitude = latitude, longitude = longitude)
    }

    fun setRouteStatus(ready: Boolean, mapDataReady: Boolean, error: String? = null) {
        _state.value = _state.value.copy(
            routeReady = ready,
            mapDataReady = mapDataReady,
            error = error,
            instruction = when {
                error != null -> error
                !mapDataReady -> "نزّل حزمة خريطة المنطقة لبدء الملاحة دون إنترنت."
                !ready -> "جارٍ حساب المسار المحلي…"
                else -> _state.value.instruction
            }
        )
    }

    fun setInstruction(instruction: String, distanceMeters: Double? = null, remainingSeconds: Long? = null) {
        _state.value = _state.value.copy(
            instruction = instruction,
            distanceMeters = distanceMeters,
            remainingSeconds = remainingSeconds
        )
    }

    fun toggleMute() {
        _state.value = _state.value.copy(muted = !_state.value.muted)
    }

    fun stop() {
        _state.value = OfflineNavigationState()
    }
}
