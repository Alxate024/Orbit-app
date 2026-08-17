package com.orbita.mobility.presentation.driver

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.orbita.mobility.data.remote.supabase.RideRepository
import com.orbita.mobility.domain.model.OrbitRide
import com.orbita.mobility.domain.model.RideStatus
import com.orbita.mobility.utils.Pricing
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@HiltViewModel
class DriverViewModel @Inject constructor(
    private val rideRepository: RideRepository,
) : ViewModel() {

    var recentRides by mutableStateOf<List<OrbitRide>>(emptyList())
        private set

    var todayEarnings by mutableDoubleStateOf(0.0)
        private set

    var totalBalance by mutableDoubleStateOf(0.0)
        private set

    var totalCashbackEarned by mutableDoubleStateOf(0.0)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var pendingRide by mutableStateOf<OrbitRide?>(null)
        private set

    init {
        loadDriverData()
        startPollingRides()
    }

    private fun startPollingRides() {
        viewModelScope.launch {
            while (true) {
                rideRepository.getAvailableRides().onSuccess { rides ->
                    pendingRide = rides.firstOrNull()
                }
                delay(5000) 
            }
        }
    }

    fun acceptCurrentRide(onSuccess: (OrbitRide) -> Unit) {
        val ride = pendingRide ?: return
        viewModelScope.launch {
            rideRepository.acceptRide(ride.id).onSuccess {
                pendingRide = null
                onSuccess(it)
            }
        }
    }

    fun rejectCurrentRide() {
        pendingRide = null
    }

    fun loadDriverData() {
        viewModelScope.launch {
            isLoading = true
            rideRepository.myRides().onSuccess { rides ->
                val completedRides = rides.filter { it.status == RideStatus.COMPLETED }
                recentRides = completedRides.sortedByDescending { it.createdAt }.take(10)
                
                var totalAcc = 0.0
                var todayAcc = 0.0
                var cashbackAcc = 0.0
                
                val now = java.time.LocalDate.now()
                
                completedRides.forEach { ride ->
                    val breakdown = Pricing.calculateFare(ride.fare)
                    val driverNet = breakdown.driverPayout + breakdown.driverBonus
                    
                    totalAcc += driverNet
                    cashbackAcc += breakdown.driverBonus
                    
                    val rideDate = runCatching { 
                        java.time.ZonedDateTime.parse(ride.createdAt).toLocalDate() 
                    }.getOrNull()
                    
                    if (rideDate == now) {
                        todayAcc += driverNet
                    }
                }
                
                totalBalance = totalAcc
                todayEarnings = todayAcc
                totalCashbackEarned = cashbackAcc
            }
            isLoading = false
        }
    }
}
