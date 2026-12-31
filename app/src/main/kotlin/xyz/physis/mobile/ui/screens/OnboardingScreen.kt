package xyz.physis.mobile.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.physis.mobile.MainViewModel
import xyz.physis.mobile.model.UiProfile
import xyz.physis.mobile.ui.theme.*

@Composable
fun OnboardingScreen(vm: MainViewModel, onComplete: () -> Unit) {
    var selected by remember { mutableStateOf(UiProfile.SIMPLE) }
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Welcome to Physis", color = PhysisGold, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text("Choose how you want to start. You can change this later in Settings.",
            color = PhysisTextDim, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        UiProfile.values().forEach { p ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = if (selected == p) PhysisSurface2 else PhysisSurface),
                border = if (selected == p) BorderStroke(2.dp, PhysisViolet) else BorderStroke(1.dp, PhysisOutline),
                onClick = { selected = p }
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text(p.label, color = PhysisText, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                    Text(p.description, color = PhysisTextDim, fontSize = 13.sp)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = { vm.completeOnboarding(selected); onComplete() },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PhysisViolet)
        ) {
            Text("Continue", fontSize = 16.sp)
        }
    }
}
