package xyz.physis.mobile.ui.screens;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u00008\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0010 \n\u0000\n\u0002\u0018\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0005\u001a \u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u00032\u000e\b\u0002\u0010\u0004\u001a\b\u0012\u0004\u0012\u00020\u00010\u0005H\u0003\u001a*\u0010\u0006\u001a\u00020\u00012\f\u0010\u0007\u001a\b\u0012\u0004\u0012\u00020\u00030\b2\u0006\u0010\t\u001a\u00020\n2\n\b\u0002\u0010\u000b\u001a\u0004\u0018\u00010\fH\u0003\u001a\u001c\u0010\r\u001a\u00020\u00012\u0006\u0010\t\u001a\u00020\n2\n\b\u0002\u0010\u000b\u001a\u0004\u0018\u00010\fH\u0003\u001a&\u0010\u000e\u001a\u00020\u00012\u0006\u0010\u000f\u001a\u00020\u00102\u0006\u0010\u0011\u001a\u00020\u00122\f\u0010\u0013\u001a\b\u0012\u0004\u0012\u00020\u00010\u0005H\u0003\u001a\u001e\u0010\u0014\u001a\u00020\u00012\f\u0010\u0015\u001a\b\u0012\u0004\u0012\u00020\u00100\b2\u0006\u0010\t\u001a\u00020\nH\u0003\u001a\u001c\u0010\u0016\u001a\u00020\u00012\u0006\u0010\t\u001a\u00020\n2\n\b\u0002\u0010\u000b\u001a\u0004\u0018\u00010\fH\u0007\u00a8\u0006\u0017"}, d2 = {"CoherenceNodeCard", "", "node", "Lxyz/physis/mobile/model/CoherenceNode;", "onClick", "Lkotlin/Function0;", "CoherenceTab", "nodes", "", "vm", "Lxyz/physis/mobile/MainViewModel;", "navController", "Landroidx/navigation/NavController;", "EntitiesTab", "MachineCard", "machine", "Lxyz/physis/mobile/model/MachineEntry;", "isRunning", "", "onRun", "MachinesTab", "machines", "WorldScreen", "app_debug"})
public final class WorldScreenKt {
    
    @androidx.compose.runtime.Composable()
    public static final void WorldScreen(@org.jetbrains.annotations.NotNull()
    xyz.physis.mobile.MainViewModel vm, @org.jetbrains.annotations.Nullable()
    androidx.navigation.NavController navController) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void MachinesTab(java.util.List<xyz.physis.mobile.model.MachineEntry> machines, xyz.physis.mobile.MainViewModel vm) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void MachineCard(xyz.physis.mobile.model.MachineEntry machine, boolean isRunning, kotlin.jvm.functions.Function0<kotlin.Unit> onRun) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void CoherenceTab(java.util.List<xyz.physis.mobile.model.CoherenceNode> nodes, xyz.physis.mobile.MainViewModel vm, androidx.navigation.NavController navController) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void CoherenceNodeCard(xyz.physis.mobile.model.CoherenceNode node, kotlin.jvm.functions.Function0<kotlin.Unit> onClick) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void EntitiesTab(xyz.physis.mobile.MainViewModel vm, androidx.navigation.NavController navController) {
    }
}