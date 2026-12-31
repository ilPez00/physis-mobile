package xyz.physis.mobile.ui.screens;

@kotlin.Metadata(mv = {1, 9, 0}, k = 2, xi = 48, d1 = {"\u00004\n\u0000\n\u0002\u0010\u0002\n\u0000\n\u0002\u0018\u0002\n\u0002\b\u0002\n\u0002\u0018\u0002\n\u0000\n\u0002\u0010\u000e\n\u0002\b\u0003\n\u0002\u0018\u0002\n\u0002\b\u0004\n\u0002\u0010\t\n\u0000\n\u0002\u0010\u000b\n\u0002\b\u0004\u001a\u0010\u0010\u0000\u001a\u00020\u00012\u0006\u0010\u0002\u001a\u00020\u0003H\u0003\u001a \u0010\u0004\u001a\u00020\u00012\u0006\u0010\u0005\u001a\u00020\u00062\u0006\u0010\u0007\u001a\u00020\b2\u0006\u0010\t\u001a\u00020\bH\u0007\u001a\u0010\u0010\n\u001a\u00020\u00012\u0006\u0010\u000b\u001a\u00020\fH\u0007\u001a(\u0010\r\u001a\u00020\u00012\u0006\u0010\u000e\u001a\u00020\b2\u0006\u0010\u000f\u001a\u00020\b2\u0006\u0010\u0010\u001a\u00020\u00112\u0006\u0010\u0012\u001a\u00020\u0013H\u0003\u001a\b\u0010\u0014\u001a\u00020\bH\u0002\u001a\u000e\u0010\u0015\u001a\u00020\b2\u0006\u0010\u0016\u001a\u00020\u0011\u00a8\u0006\u0017"}, d2 = {"ConnectionIndicator", "", "status", "Lxyz/physis/mobile/model/ConnectionStatus;", "EmptyState", "icon", "Landroidx/compose/ui/graphics/vector/ImageVector;", "title", "", "subtitle", "HomeScreen", "vm", "Lxyz/physis/mobile/MainViewModel;", "ObservationCard", "content", "source", "timestamp", "", "synced", "", "currentTimeLabel", "formatTimestamp", "ts", "app_debug"})
public final class HomeScreenKt {
    
    @androidx.compose.runtime.Composable()
    public static final void HomeScreen(@org.jetbrains.annotations.NotNull()
    xyz.physis.mobile.MainViewModel vm) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void ConnectionIndicator(xyz.physis.mobile.model.ConnectionStatus status) {
    }
    
    @androidx.compose.runtime.Composable()
    private static final void ObservationCard(java.lang.String content, java.lang.String source, long timestamp, boolean synced) {
    }
    
    @androidx.compose.runtime.Composable()
    public static final void EmptyState(@org.jetbrains.annotations.NotNull()
    androidx.compose.ui.graphics.vector.ImageVector icon, @org.jetbrains.annotations.NotNull()
    java.lang.String title, @org.jetbrains.annotations.NotNull()
    java.lang.String subtitle) {
    }
    
    private static final java.lang.String currentTimeLabel() {
        return null;
    }
    
    @org.jetbrains.annotations.NotNull()
    public static final java.lang.String formatTimestamp(long ts) {
        return null;
    }
}