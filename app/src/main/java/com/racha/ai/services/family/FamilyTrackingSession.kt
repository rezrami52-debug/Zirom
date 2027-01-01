package com.racha.ai.services.family

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** مشاركة عائلية شفافة؛ لا تبدأ إلا بعد موافقة واضحة من صاحب الجهاز. */
data class FamilyTrackingState(
    val enabled: Boolean = false,
    val profileName: String = "",
    val role: Role = Role.CHILD,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val lastUpdateMillis: Long? = null,
    val batteryPercent: Int? = null,
    val error: String? = null
) {
    enum class Role { CHILD, GUARDIAN }
}

object FamilyTrackingSession {
    private val _state = MutableStateFlow(FamilyTrackingState())
    val state: StateFlow<FamilyTrackingState> = _state.asStateFlow()

    fun start(profileName: String, role: FamilyTrackingState.Role) {
        _state.value = _state.value.copy(
            enabled = true,
            profileName = profileName.trim(),
            role = role,
            error = null
        )
    }

    fun updateLocation(latitude: Double, longitude: Double, timestamp: Long = System.currentTimeMillis()) {
        _state.value = _state.value.copy(
            latitude = latitude,
            longitude = longitude,
            lastUpdateMillis = timestamp,
            error = null
        )
    }

    fun updateBattery(percent: Int?) {
        _state.value = _state.value.copy(batteryPercent = percent)
    }

    fun setError(message: String) {
        _state.value = _state.value.copy(error = message)
    }

    fun stop() {
        _state.value = FamilyTrackingState()
    }
}
