package com.orbita.mobility.presentation.driver

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.orbita.mobility.domain.model.VehicleType
import com.orbita.mobility.presentation.auth.AuthViewModel
import com.orbita.mobility.presentation.driver.DriverViewModel
import com.orbita.mobility.presentation.components.TornadoBackground
import com.orbita.mobility.presentation.theme.*

@Composable
fun DriverProfileScreen(
    authViewModel: AuthViewModel = hiltViewModel(),
    driverViewModel: DriverViewModel = hiltViewModel()
) {
    val session by authViewModel.session.collectAsState()
    val uiState by driverViewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    val todayEarnings = uiState.todayEarnings
    val totalEarnings = uiState.totalBalance
    val totalCashback = uiState.totalCashbackEarned

    TornadoBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Good morning, driver",
                        style = MaterialTheme.typography.labelLarge,
                        color = OrbitMuted
                    )
                    Text(
                        text = "Your command center",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = OrbitInk
                    )
                }
                Surface(
                    color = OrbitLime.copy(alpha = 0.14f),
                    shape = CircleShape,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("ON", color = OrbitLime, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // Earnings Card
            EarningsSummaryCard(todayEarnings, totalEarnings, totalCashback)

            if (uiState.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    color = OrbitLime,
                    trackColor = OrbitPanel
                )
            }

            uiState.errorMessage?.let { message ->
                Spacer(Modifier.height(12.dp))
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Vehicle Section
            Text(
                text = "My Vehicle",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OrbitInk
            )
            Spacer(Modifier.height(12.dp))
            
            VehicleManagementCard()

            Spacer(Modifier.height(20.dp))

            // Recent Earnings List
            Text(
                text = "Recent Payouts",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = OrbitInk
            )
            Spacer(Modifier.height(12.dp))
            
            if (uiState.recentRides.isEmpty() && !uiState.isLoading) {
                Text(
                    "No completed rides yet. Start driving to see your earnings!",
                    color = OrbitMuted,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                uiState.recentRides.forEach { ride ->
                    val breakdown = com.orbita.mobility.utils.Pricing.calculateFare(ride.fare)
                    val driverNet = breakdown.driverPayout + breakdown.driverBonus
                    val date = runCatching { 
                        java.time.ZonedDateTime.parse(ride.createdAt)
                            .format(java.time.format.DateTimeFormatter.ofPattern("MMM dd, hh:mm a"))
                    }.getOrDefault(ride.createdAt.take(10))

                    PayoutItem(
                        date = date,
                        amount = "US$${"%.2f".format(driverNet)}",
                        description = "Ride #${ride.id.take(5).uppercase()}"
                    )
                }
            }
        }
    }
}

@Composable
fun EarningsSummaryCard(today: Double, total: Double, cashback: Double) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = OrbitPanel),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TODAY'S EARNINGS", fontSize = 10.sp, letterSpacing = 1.5.sp, color = OrbitMuted)
                    Text("US$${"%.2f".format(today)}", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = OrbitLime)
                }
                Icon(
                    Icons.Default.Payments,
                    contentDescription = null,
                    tint = OrbitAccent,
                    modifier = Modifier.size(40.dp)
                )
            }
            
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
            Spacer(Modifier.height(20.dp))

            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("TOTAL BALANCE", fontSize = 10.sp, color = OrbitMuted)
                    Text("US$${"%.2f".format(total)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = OrbitInk)
                }
                Column(Modifier.weight(1f)) {
                    Text("CASHBACK EARNED", fontSize = 10.sp, color = OrbitMuted)
                    Text("US$${"%.2f".format(cashback)}", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = OrbitLime)
                }
            }
        }
    }
}

@Composable
fun VehicleManagementCard() {
    var vehicleType by remember { mutableStateOf(VehicleType.X) }
    var plate by remember { mutableStateOf("ABC-1234") }
    var model by remember { mutableStateOf("Toyota Corolla") }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = OrbitPanel),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(20.dp)) {
            // Vehicle Image Upload Mock
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(OrbitSurfaceLight)
                    .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(16.dp))
                    .clickable { /* Upload photo */ },
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.AddAPhoto, null, tint = OrbitAccent, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("Upload Vehicle Photo", color = OrbitMuted, fontSize = 12.sp)
                }
            }

            Spacer(Modifier.height(20.dp))

            // Vehicle Details Form
            OutlinedTextField(
                value = model,
                onValueChange = { model = it },
                label = { Text("Vehicle Model", color = OrbitMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = OrbitInk,
                    unfocusedTextColor = OrbitInk,
                    focusedBorderColor = OrbitAccent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                )
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = plate,
                onValueChange = { plate = it },
                label = { Text("License Plate (USA)", color = OrbitMuted) },
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = OrbitInk,
                    unfocusedTextColor = OrbitInk,
                    focusedBorderColor = OrbitAccent,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.1f)
                )
            )

            Spacer(Modifier.height(20.dp))

            Text("Vehicle Category", color = OrbitMuted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VehicleTypeChip(VehicleType.MOTO, vehicleType == VehicleType.MOTO) { vehicleType = VehicleType.MOTO }
                VehicleTypeChip(VehicleType.X, vehicleType == VehicleType.X) { vehicleType = VehicleType.X }
                VehicleTypeChip(VehicleType.HEAVY, vehicleType == VehicleType.HEAVY) { vehicleType = VehicleType.HEAVY }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = { /* Save changes */ },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = OrbitAccent),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Update Vehicle Info", color = OrbitNight, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun VehicleTypeChip(type: VehicleType, selected: Boolean, onClick: () -> Unit) {
    val color = if (selected) OrbitAccent else OrbitSurfaceLight
    val textColor = if (selected) OrbitNight else OrbitInk
    
    Surface(
        onClick = onClick,
        color = color,
        shape = RoundedCornerShape(12.dp),
        border = if (!selected) BorderStroke(1.dp, Color.White.copy(alpha = 0.1f)) else null,
        modifier = Modifier.height(40.dp)
    ) {
        Box(Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
            Text(type.name, color = textColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

@Composable
fun PayoutItem(date: String, amount: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(OrbitPanel)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .background(OrbitAccent.copy(alpha = 0.1f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.DirectionsCar, null, tint = OrbitAccent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(description, color = OrbitInk, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(date, color = OrbitMuted, fontSize = 12.sp)
        }
        Text(amount, color = OrbitLime, fontWeight = FontWeight.Bold, fontSize = 16.sp)
    }
}
