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
import kotlinx.coroutines.launch

@HiltViewModel
class DriverViewModel @Inject constructor(
    private val rideRepository: RideRepository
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

    init {
        loadDriverData()
    }

    fun loadDriverData() {
        viewModelScope.launch {
            isLoading = true
            rideRepository.myRides().onSuccess { rides ->
                // Filtramos solo las completadas para ganancias reales
                val completedRides = rides.filter { it.status == RideStatus.COMPLETED }
                recentRides = completedRides.sortedByDescending { it.createdAt }.take(10)
                
                // Cálculos basados en la lógica de Pricing (80% para el conductor)
                var totalAcc = 0.0
                var todayAcc = 0.0
                var cashbackAcc = 0.0
                
                val now = java.time.LocalDate.now()
                
                completedRides.forEach { ride ->
                    val breakdown = Pricing.calculateFare(ride.fare)
                    val driverNet = breakdown.driverPayout + breakdown.driverBonus
                    
                    totalAcc += driverNet
                    cashbackAcc += breakdown.driverBonus // Asumimos que el bono cuenta como su cashback/incentivo
                    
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
