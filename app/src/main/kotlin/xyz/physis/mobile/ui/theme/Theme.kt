package xyz.physis.mobile.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── Physis palette ────────────────────────────────────────────────────────────
val PhysisViolet      = Color(0xFF7B61FF)
val PhysisVioletDim   = Color(0xFF5A47C4)
val PhysisGold        = Color(0xFFC4A45A)
val PhysisGoldLight   = Color(0xFFE8C87A)
val PhysisNearBlack   = Color(0xFF0D0D12)
val PhysisSurface     = Color(0xFF14141E)
val PhysisSurface2    = Color(0xFF1C1C2A)
val PhysisOutline     = Color(0xFF2E2E42)
val PhysisText        = Color(0xFFE8E9F0)
val PhysisTextDim     = Color(0xFF8B8FA8)
val PhysisError       = Color(0xFFCF6679)
val PhysisSuccess     = Color(0xFF4CCCAA)

private val DarkColorScheme = darkColorScheme(
    primary           = PhysisViolet,
    onPrimary         = Color.White,
    primaryContainer  = PhysisVioletDim,
    secondary         = PhysisGold,
    onSecondary       = PhysisNearBlack,
    secondaryContainer = Color(0xFF3A2E10),
    tertiary          = PhysisSuccess,
    background        = PhysisNearBlack,
    onBackground      = PhysisText,
    surface           = PhysisSurface,
    onSurface         = PhysisText,
    surfaceVariant    = PhysisSurface2,
    onSurfaceVariant  = PhysisTextDim,
    outline           = PhysisOutline,
    error             = PhysisError,
    onError           = Color.White,
)

@Composable
fun PhysisMobileTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography  = Typography(),
        content     = content
    )
}
