package com.orbita.mobility.presentation.driver

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orbita.mobility.data.remote.supabase.RideRepository
import com.orbita.mobility.domain.model.OrbitRide
import com.orbita.mobility.domain.model.RideStatus
import com.orbita.mobility.utils.Pricing
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Single immutable state contract consumed by the driver UI. */
data class DriverUiState(
    val recentRides: List<OrbitRide> = emptyList(),
    val todayEarnings: Double = 0.0,
    val totalBalance: Double = 0.0,
    val totalCashbackEarned: Double = 0.0,
    val pendingRide: OrbitRide? = null,
    val isLoading: Boolean = false,
    val isAcceptingRide: Boolean = false,
    val errorMessage: String? = null,
)

@HiltViewModel
class DriverViewModel @Inject constructor(
    private val rideRepository: RideRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(DriverUiState())
    val uiState: StateFlow<DriverUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /** Explicit refresh avoids an unmanaged infinite polling coroutine. */
    fun refresh() {
        loadDriverData()
        loadAvailableRide()
    }

    fun loadAvailableRide() {
        viewModelScope.launch {
            rideRepository.getAvailableRides()
                .onSuccess { rides -> _uiState.value = _uiState.value.copy(pendingRide = rides.firstOrNull()) }
                .onFailure { error -> setError(error) }
        }
    }

    fun acceptCurrentRide(onSuccess: (OrbitRide) -> Unit = {}) {
        val ride = _uiState.value.pendingRide ?: return
        if (_uiState.value.isAcceptingRide) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isAcceptingRide = true, errorMessage = null)
            rideRepository.acceptRide(ride.id)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(pendingRide = null, isAcceptingRide = false)
                    onSuccess(it)
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isAcceptingRide = false)
                    setError(error)
                }
        }
    }

    fun rejectCurrentRide() {
        _uiState.value = _uiState.value.copy(pendingRide = null)
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    private fun loadDriverData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            rideRepository.myRides()
                .onSuccess { rides ->
                    val completed = rides.filter { it.status == RideStatus.COMPLETED }
                    val earnings = completed.map { ride ->
                        val breakdown = Pricing.calculateFare(ride.fare)
                        breakdown.driverPayout + breakdown.driverBonus
                    }
                    val today = java.time.LocalDate.now()
                    val todayEarnings = completed.zip(earnings).sumOf { (ride, amount) ->
                        val date = runCatching { java.time.ZonedDateTime.parse(ride.createdAt).toLocalDate() }.getOrNull()
                        if (date == today) amount else 0.0
                    }
                    _uiState.value = _uiState.value.copy(
                        recentRides = completed.sortedByDescending { it.createdAt }.take(10),
                        totalBalance = earnings.sum(),
                        todayEarnings = todayEarnings,
                        totalCashbackEarned = completed.sumOf { Pricing.calculateFare(it.fare).driverBonus },
                        isLoading = false,
                    )
                }
                .onFailure { error ->
                    _uiState.value = _uiState.value.copy(isLoading = false)
                    setError(error)
                }
        }
    }

    private fun setError(error: Throwable) {
        _uiState.value = _uiState.value.copy(errorMessage = error.message ?: "Unable to load driver data")
    }
}
